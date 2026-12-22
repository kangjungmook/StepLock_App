-- 친구 · 주간 랭킹 · 응원.
--
-- 원칙
-- 1. 친구에게 보이는 걸음은 개인 기록(daily_stats)과 섞지 않습니다. 공유를 켠 사람만
--    shared_steps 에 따로 올리고, 끄면 그 자리에서 지웁니다. Google Play 의 Health Connect
--    정책은 읽은 데이터를 남에게 넘기는 것을 매우 좁게 허용하므로, 앱은 이 표에
--    Health Connect 값이 아니라 기기 걸음 센서로 센 값만 올려야 합니다.
-- 2. 아래 표는 앱이 직접 읽거나 쓸 수 없습니다(권한 회수 + RLS, 정책 없음).
--    security definer 함수로만 다루고, 함수는 상대의 계정 ID 나 이메일을 돌려주지 않습니다.
-- 3. 날짜와 한 주의 시작(일요일)은 한국 시간 기준입니다.

create table public.profiles (
  user_id uuid primary key references auth.users (id) on delete cascade,
  nickname text not null check (char_length(nickname) between 2 and 12),
  friend_code text not null unique check (friend_code ~ '^[2-9A-HJKMNP-Z]{8}$'),
  color text not null default 'orange'
    check (color in ('orange', 'blue', 'green', 'pink', 'yellow', 'purple')),
  item text not null default 'none' check (item ~ '^[a-z_]{1,20}$'),
  share_steps boolean not null default false,
  share_consented_at timestamptz,
  created_at timestamptz not null default now()
);

create table public.friendships (
  id uuid primary key default gen_random_uuid(),
  user_a uuid not null references public.profiles (user_id) on delete cascade,
  user_b uuid not null references public.profiles (user_id) on delete cascade,
  requested_by uuid not null,
  accepted_at timestamptz,
  created_at timestamptz not null default now(),
  -- 두 사람 사이에는 방향과 상관없이 한 줄만 둡니다.
  check (user_a < user_b),
  check (requested_by in (user_a, user_b)),
  unique (user_a, user_b)
);
create index friendships_user_b_idx on public.friendships (user_b);

create table public.user_blocks (
  blocker uuid not null references auth.users (id) on delete cascade,
  blocked uuid not null references auth.users (id) on delete cascade,
  reason text check (char_length(reason) <= 200),
  created_at timestamptz not null default now(),
  primary key (blocker, blocked)
);
create index user_blocks_blocked_idx on public.user_blocks (blocked);

create table public.shared_steps (
  user_id uuid not null references public.profiles (user_id) on delete cascade,
  stat_date date not null,
  steps integer not null check (steps between 0 and 100000),
  primary key (user_id, stat_date)
);
create index shared_steps_date_idx on public.shared_steps (stat_date);

create table public.cheers (
  friendship_id uuid not null references public.friendships (id) on delete cascade,
  from_user uuid not null references public.profiles (user_id) on delete cascade,
  cheer_date date not null,
  primary key (friendship_id, from_user, cheer_date)
);
create index cheers_from_user_idx on public.cheers (from_user);

alter table public.profiles enable row level security;
alter table public.friendships enable row level security;
alter table public.user_blocks enable row level security;
alter table public.shared_steps enable row level security;
alter table public.cheers enable row level security;
revoke all on public.profiles, public.friendships, public.user_blocks,
  public.shared_steps, public.cheers from public, anon, authenticated;

-- 내 프로필. 만들지 않았으면 빈 결과입니다.
create function public.my_profile()
returns table (nickname text, friend_code text, color text, item text, share_steps boolean)
language sql stable security definer set search_path = ''
as $$
  select p.nickname, p.friend_code, p.color, p.item, p.share_steps
  from public.profiles p where p.user_id = (select auth.uid());
$$;

-- 프로필을 만들거나 고칩니다. 친구 코드는 처음 한 번만 만듭니다.
-- 공유를 끄면 올려 둔 걸음을 바로 지웁니다.
create function public.save_profile(
  p_nickname text, p_color text, p_item text, p_share_steps boolean
) returns void
language plpgsql security definer set search_path = ''
as $$
declare
  me uuid := auth.uid();
  alphabet constant text := '23456789ABCDEFGHJKMNPQRSTUVWXYZ';
  name text := btrim(regexp_replace(p_nickname, '[[:cntrl:][:space:]]+', ' ', 'g'));
  code text;
  bytes bytea;
begin
  if me is null then raise exception 'not authenticated'; end if;

  update public.profiles p set
    nickname = name, color = p_color, item = p_item, share_steps = p_share_steps,
    share_consented_at = case
      when not p_share_steps then null
      when p.share_steps then p.share_consented_at
      else now() end
  where p.user_id = me;

  if not found then
    for attempt in 1..5 loop
      bytes := extensions.gen_random_bytes(8);
      select string_agg(substr(alphabet, get_byte(bytes, i) % 31 + 1, 1), '')
        into code from generate_series(0, 7) i;
      insert into public.profiles
        (user_id, nickname, friend_code, color, item, share_steps, share_consented_at)
      values (me, name, code, p_color, p_item, p_share_steps,
        case when p_share_steps then now() end)
      on conflict do nothing;
      exit when exists (select 1 from public.profiles p where p.user_id = me);
    end loop;
  end if;

  if not p_share_steps then
    delete from public.shared_steps s where s.user_id = me;
  end if;
end;
$$;

-- 친구 기능을 그만둡니다. 친구 관계 · 공유한 걸음 · 응원이 함께 지워집니다.
create function public.delete_profile() returns void
language sql security definer set search_path = ''
as $$
  delete from public.profiles where user_id = (select auth.uid());
$$;

-- 공유를 켠 사람의 하루 걸음을 올립니다. 저장했으면 true.
create function public.share_steps(p_date date, p_steps integer) returns boolean
language plpgsql security definer set search_path = ''
as $$
declare
  me uuid := auth.uid();
  today date := (now() at time zone 'Asia/Seoul')::date;
begin
  if p_date is null or p_steps is null or p_date not between today - 6 and today + 1 then
    return false;
  end if;
  -- 공유를 끄는 요청과 겹쳐도, 꺼진 뒤에 걸음이 남지 않게 프로필 행을 잡아 둡니다.
  perform 1 from public.profiles p where p.user_id = me and p.share_steps for share;
  if not found then return false; end if;

  insert into public.shared_steps (user_id, stat_date, steps)
  values (me, p_date, least(greatest(p_steps, 0), 100000))
  on conflict (user_id, stat_date) do update set steps = excluded.steps;
  return true;
end;
$$;

-- 친구 코드로 요청합니다. 상대가 나를 차단했으면 없는 코드와 똑같이 답합니다.
create function public.send_friend_request(p_code text) returns text
language plpgsql security definer set search_path = ''
as $$
declare
  me uuid := auth.uid();
  other uuid;
  link public.friendships;
begin
  if not exists (select 1 from public.profiles p where p.user_id = me) then
    return 'no_profile';
  end if;

  select p.user_id into other from public.profiles p
  where p.friend_code = upper(regexp_replace(p_code, '[^0-9A-Za-z]', '', 'g'));
  if other is null then return 'not_found'; end if;
  if other = me then return 'self'; end if;

  -- 두 사람이 동시에 서로 요청해도 하나씩 처리되게 잠급니다.
  -- 순서를 고정하지 않으면 서로를 기다리다 한쪽이 오류로 끝납니다.
  perform 1 from public.profiles p where p.user_id in (me, other)
  order by p.user_id for no key update;

  if exists (select 1 from public.user_blocks b where b.blocker = other and b.blocked = me) then
    return 'not_found';
  end if;

  select * into link from public.friendships f
  where f.user_a = least(me, other) and f.user_b = greatest(me, other);
  if link.accepted_at is not null then return 'already_friends'; end if;
  if link.requested_by = me then return 'already_sent'; end if;

  if (select count(*) from public.friendships f
      where me in (f.user_a, f.user_b)
        and (f.accepted_at is not null or f.requested_by = me)) >= 50 then
    return 'limit';
  end if;

  -- 내가 차단했던 사람에게 다시 요청하면 차단을 풉니다.
  delete from public.user_blocks b where b.blocker = me and b.blocked = other;

  -- 상대가 먼저 보낸 요청이 있으면 바로 친구가 됩니다.
  if link.id is not null then
    update public.friendships f set accepted_at = now() where f.id = link.id;
    return 'accepted';
  end if;

  insert into public.friendships (user_a, user_b, requested_by)
  values (least(me, other), greatest(me, other), me)
  on conflict (user_a, user_b) do nothing;
  return 'sent';
end;
$$;

-- 받은 요청에 답합니다. 거절하면 요청이 지워집니다.
create function public.answer_friend_request(p_friendship uuid, p_accept boolean) returns boolean
language plpgsql security definer set search_path = ''
as $$
declare
  me uuid := auth.uid();
begin
  if p_accept then
    update public.friendships f set accepted_at = now()
    where f.id = p_friendship and me in (f.user_a, f.user_b)
      and f.requested_by <> me and f.accepted_at is null;
  else
    delete from public.friendships f
    where f.id = p_friendship and me in (f.user_a, f.user_b)
      and f.requested_by <> me and f.accepted_at is null;
  end if;
  return found;
end;
$$;

-- 친구를 끊거나, 내가 보낸 요청을 취소합니다.
create function public.remove_friend(p_friendship uuid) returns boolean
language plpgsql security definer set search_path = ''
as $$
begin
  delete from public.friendships f
  where f.id = p_friendship and (select auth.uid()) in (f.user_a, f.user_b);
  return found;
end;
$$;

-- 차단하고 관계를 지웁니다. 이유를 적으면 신고로 남습니다.
create function public.block_friend(p_friendship uuid, p_reason text default null) returns boolean
language plpgsql security definer set search_path = ''
as $$
declare
  me uuid := auth.uid();
  other uuid;
begin
  delete from public.friendships f
  where f.id = p_friendship and me in (f.user_a, f.user_b)
  returning case when f.user_a = me then f.user_b else f.user_a end into other;
  if other is null then return false; end if;

  insert into public.user_blocks (blocker, blocked, reason)
  values (me, other, left(p_reason, 200))
  on conflict (blocker, blocked) do update set reason = excluded.reason;
  return true;
end;
$$;

-- 친구와 주고받은 요청. state: friend · incoming · outgoing
create function public.my_friends()
returns table (
  friendship_id uuid, state text, nickname text, color text, item text,
  i_cheered_today boolean, cheered_me_today boolean
)
language sql stable security definer set search_path = ''
as $$
  select f.id,
    case when f.accepted_at is not null then 'friend'
         when f.requested_by = (select auth.uid()) then 'outgoing'
         else 'incoming' end,
    p.nickname, p.color, p.item,
    exists (select 1 from public.cheers c where c.friendship_id = f.id
      and c.from_user = (select auth.uid())
      and c.cheer_date = (now() at time zone 'Asia/Seoul')::date),
    exists (select 1 from public.cheers c where c.friendship_id = f.id
      and c.from_user = p.user_id
      and c.cheer_date = (now() at time zone 'Asia/Seoul')::date)
  from public.friendships f
  join public.profiles p
    on p.user_id = case when f.user_a = (select auth.uid()) then f.user_b else f.user_a end
  where (select auth.uid()) in (f.user_a, f.user_b)
  order by f.accepted_at is not null, p.nickname;
$$;

-- 이번 주(일요일부터) 나와 친구의 하루 걸음.
-- 나는 friendship_id 가 null 입니다. 둘 다 공유를 켠 친구만 나옵니다.
create function public.friends_week()
returns table (
  friendship_id uuid, nickname text, color text, item text, stat_date date, steps integer
)
language sql stable security definer set search_path = ''
as $$
  with me as (
    select p.user_id from public.profiles p
    where p.user_id = (select auth.uid()) and p.share_steps
  ), today as (
    select (now() at time zone 'Asia/Seoul')::date as d
  ), people as (
    select null::uuid as friendship_id, me.user_id from me
    union all
    select f.id, case when f.user_a = me.user_id then f.user_b else f.user_a end
    from public.friendships f join me on me.user_id in (f.user_a, f.user_b)
    where f.accepted_at is not null
  )
  select people.friendship_id, p.nickname, p.color, p.item, day.d::date, coalesce(s.steps, 0)
  from people
  join public.profiles p on p.user_id = people.user_id and p.share_steps
  cross join today
  cross join lateral generate_series(
    today.d - extract(dow from today.d)::int, today.d, interval '1 day') as day (d)
  left join public.shared_steps s on s.user_id = people.user_id and s.stat_date = day.d::date
  order by people.friendship_id nulls first, day.d;
$$;

-- 이번 주 전체 참여자 중 상위 몇 %인지. 참여자가 30명보다 적거나
-- 내가 참여하지 않으면 null 입니다(적은 인원의 순위는 뜻이 없고, 남을 짐작하게 합니다).
create function public.my_week_percentile() returns integer
language sql stable security definer set search_path = ''
as $$
  with today as (
    select (now() at time zone 'Asia/Seoul')::date as d
  ), totals as (
    select s.user_id, sum(s.steps) as total
    from public.shared_steps s cross join today
    where s.stat_date between today.d - extract(dow from today.d)::int and today.d
    group by s.user_id having sum(s.steps) > 0
  ), ranked as (
    select user_id, rank() over (order by total desc) as place, count(*) over () as people
    from totals
  )
  select ceil(100.0 * place / people)::int from ranked
  where user_id = (select auth.uid()) and people >= 30;
$$;

-- 친구에게 하루 한 번 응원을 보냅니다. 이미 보냈으면 false.
create function public.send_cheer(p_friendship uuid) returns boolean
language plpgsql security definer set search_path = ''
as $$
begin
  insert into public.cheers (friendship_id, from_user, cheer_date)
  select f.id, auth.uid(), (now() at time zone 'Asia/Seoul')::date
  from public.friendships f
  where f.id = p_friendship and auth.uid() in (f.user_a, f.user_b) and f.accepted_at is not null
  on conflict do nothing;
  return found;
end;
$$;

-- 로그인한 사용자만 부를 수 있게 합니다.
do $$
declare fn text;
begin
  foreach fn in array array[
    'my_profile()', 'save_profile(text, text, text, boolean)', 'delete_profile()',
    'share_steps(date, integer)', 'send_friend_request(text)',
    'answer_friend_request(uuid, boolean)', 'remove_friend(uuid)', 'block_friend(uuid, text)',
    'my_friends()', 'friends_week()', 'my_week_percentile()', 'send_cheer(uuid)'
  ] loop
    execute format('revoke all on function public.%s from public, anon', fn);
    execute format('grant execute on function public.%s to authenticated', fn);
  end loop;
end;
$$;

-- 공유한 걸음과 응원은 14일만 둡니다. 매일 03:27(UTC) = 한국 12:27.
create extension if not exists pg_cron with schema pg_catalog;
select cron.unschedule(jobid) from cron.job where jobname = 'friends_retention_14d';
select cron.schedule('friends_retention_14d', '27 3 * * *', $$
  delete from public.shared_steps where stat_date < (now() at time zone 'Asia/Seoul')::date - 13;
  delete from public.cheers where cheer_date < (now() at time zone 'Asia/Seoul')::date - 13;
$$);
