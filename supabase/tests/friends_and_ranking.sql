-- 친구 · 랭킹 검증. 마지막에 되돌리므로 아무것도 남지 않습니다.
-- 실패하면 어느 항목인지 예외로 알리고, 모두 통과하면 'PASS n' 한 줄을 돌려줍니다.
begin;
create temp table t_result (n int);
do $test$
declare
  a uuid := gen_random_uuid(); b uuid := gen_random_uuid(); c uuid := gen_random_uuid();
  x uuid; code_a text; code_b text; f uuid; r text; n int; ok int := 0; i int;
  today date := (now() at time zone 'Asia/Seoul')::date; wk int;
begin
  wk := extract(dow from today)::int + 1;
  insert into auth.users (id, email) values (a, a || '@example.com'), (b, b || '@example.com'), (c, c || '@example.com');

  -- 로그인하지 않으면 거절
  perform set_config('request.jwt.claims', '{}', true);
  set local role anon;
  begin perform public.my_friends(); raise exception 'FAIL anon rpc'; exception when insufficient_privilege then ok := ok + 1; end;
  begin perform 1 from public.profiles; raise exception 'FAIL anon table'; exception when insufficient_privilege then ok := ok + 1; end;
  reset role;

  set local role authenticated;
  perform set_config('request.jwt.claims', json_build_object('sub', a)::text, true);
  begin perform 1 from public.profiles; raise exception 'FAIL direct read'; exception when insufficient_privilege then ok := ok + 1; end;
  begin insert into public.shared_steps values (a, today, 1); raise exception 'FAIL direct write'; exception when insufficient_privilege then ok := ok + 1; end;

  -- 프로필
  if public.send_friend_request('AAAAAAAA') <> 'no_profile' then raise exception 'FAIL no_profile'; end if; ok := ok + 1;
  perform public.save_profile(E'  지\n우 ', 'orange', 'cap', true);
  select nickname, friend_code into r, code_a from public.my_profile();
  if r <> '지 우' or code_a !~ '^[2-9A-HJKMNP-Z]{8}$' then raise exception 'FAIL profile % %', r, code_a; end if; ok := ok + 1;
  perform public.save_profile('지우', 'blue', 'crown', true);
  select friend_code into r from public.my_profile();
  if r <> code_a then raise exception 'FAIL code changed'; end if; ok := ok + 1;
  begin perform public.save_profile('열세글자가넘어가는긴닉네임이에요', 'blue', 'none', true); raise exception 'FAIL long name'; exception when check_violation then ok := ok + 1; end;
  begin perform public.save_profile('   ', 'blue', 'none', true); raise exception 'FAIL blank name'; exception when check_violation then ok := ok + 1; end;
  begin perform public.save_profile('지우', '#fff', 'none', true); raise exception 'FAIL color'; exception when check_violation then ok := ok + 1; end;
  if public.send_friend_request(code_a) <> 'self' then raise exception 'FAIL self'; end if; ok := ok + 1;
  if public.send_friend_request('ZZZZ9999') <> 'not_found' then raise exception 'FAIL not_found'; end if; ok := ok + 1;

  perform set_config('request.jwt.claims', json_build_object('sub', b)::text, true);
  perform public.save_profile('하람', 'green', 'none', true);
  select friend_code into code_b from public.my_profile();
  perform set_config('request.jwt.claims', json_build_object('sub', c)::text, true);
  perform public.save_profile('서연', 'pink', 'none', true);

  -- 요청 → 수락 (소문자와 하이픈도 받기)
  perform set_config('request.jwt.claims', json_build_object('sub', a)::text, true);
  if public.send_friend_request(lower(left(code_b, 4)) || '-' || right(code_b, 4)) <> 'sent' then raise exception 'FAIL sent'; end if; ok := ok + 1;
  if public.send_friend_request(code_b) <> 'already_sent' then raise exception 'FAIL already_sent'; end if; ok := ok + 1;
  select friendship_id, state into f, r from public.my_friends();
  if r <> 'outgoing' then raise exception 'FAIL outgoing'; end if; ok := ok + 1;
  if public.answer_friend_request(f, true) then raise exception 'FAIL self accept'; end if; ok := ok + 1;
  if public.send_cheer(f) then raise exception 'FAIL cheer before accept'; end if; ok := ok + 1;

  -- 수락 전에는 걸음이 보이지 않기
  perform set_config('request.jwt.claims', json_build_object('sub', b)::text, true);
  if not public.share_steps(today, 9000) then raise exception 'FAIL share'; end if; ok := ok + 1;
  perform set_config('request.jwt.claims', json_build_object('sub', a)::text, true);
  if exists (select 1 from public.friends_week() where friendship_id is not null) then raise exception 'FAIL pending leak'; end if; ok := ok + 1;

  -- 남의 관계에는 손대지 못하기
  perform set_config('request.jwt.claims', json_build_object('sub', c)::text, true);
  if public.answer_friend_request(f, true) or public.remove_friend(f) or public.block_friend(f) or public.send_cheer(f)
    then raise exception 'FAIL outsider'; end if; ok := ok + 1;

  perform set_config('request.jwt.claims', json_build_object('sub', b)::text, true);
  if not public.answer_friend_request(f, true) then raise exception 'FAIL accept'; end if; ok := ok + 1;
  if public.send_friend_request(code_a) <> 'already_friends' then raise exception 'FAIL already_friends'; end if; ok := ok + 1;

  -- 랭킹
  perform set_config('request.jwt.claims', json_build_object('sub', a)::text, true);
  perform public.share_steps(today, 100); perform public.share_steps(today, 5240);
  select count(*) into n from public.friends_week();
  if n <> wk * 2 then raise exception 'FAIL week rows %', n; end if; ok := ok + 1;
  if (select sum(steps) from public.friends_week() where friendship_id is null) <> 5240
    or (select sum(steps) from public.friends_week() where friendship_id = f) <> 9000 then raise exception 'FAIL week sum'; end if; ok := ok + 1;
  if public.share_steps(today - 7, 1) or public.share_steps(today + 2, 1) or public.share_steps(null, 1) then raise exception 'FAIL date window'; end if; ok := ok + 1;
  perform public.share_steps(today, 9999999);
  if (select steps from public.friends_week() where friendship_id is null and stat_date = today) <> 100000 then raise exception 'FAIL cap'; end if; ok := ok + 1;

  -- 응원은 하루 한 번
  if not public.send_cheer(f) or public.send_cheer(f) then raise exception 'FAIL cheer once'; end if; ok := ok + 1;
  perform set_config('request.jwt.claims', json_build_object('sub', b)::text, true);
  if not (select cheered_me_today and not i_cheered_today from public.my_friends()) then raise exception 'FAIL cheer flag'; end if; ok := ok + 1;

  -- 공유를 끄면 서로 보이지 않고, 올린 걸음도 사라지기
  perform public.save_profile('하람', 'green', 'none', false);
  if exists (select 1 from public.friends_week()) or public.share_steps(today, 1) then raise exception 'FAIL off self'; end if; ok := ok + 1;
  reset role;
  if exists (select 1 from public.shared_steps where user_id = b) then raise exception 'FAIL off rows'; end if; ok := ok + 1;
  set local role authenticated;
  perform set_config('request.jwt.claims', json_build_object('sub', a)::text, true);
  if exists (select 1 from public.friends_week() where friendship_id is not null) then raise exception 'FAIL off friend'; end if; ok := ok + 1;

  -- 차단하면 상대에게는 없는 코드로 보이기
  if not public.block_friend(f, '부적절한 닉네임') then raise exception 'FAIL block'; end if; ok := ok + 1;
  perform set_config('request.jwt.claims', json_build_object('sub', b)::text, true);
  if public.send_friend_request(code_a) <> 'not_found' then raise exception 'FAIL blocked request'; end if; ok := ok + 1;
  -- 차단한 쪽이 다시 요청하면 풀리고, 서로 요청하면 바로 친구
  perform set_config('request.jwt.claims', json_build_object('sub', a)::text, true);
  if public.send_friend_request(code_b) <> 'sent' then raise exception 'FAIL unblock'; end if; ok := ok + 1;
  perform set_config('request.jwt.claims', json_build_object('sub', b)::text, true);
  if public.send_friend_request(code_a) <> 'accepted' then raise exception 'FAIL mutual'; end if; ok := ok + 1;

  -- 상위 %는 30명부터
  perform set_config('request.jwt.claims', json_build_object('sub', a)::text, true);
  if public.my_week_percentile() is not null then
    if (select count(distinct user_id) from public.shared_steps) < 30 then raise exception 'FAIL small percentile'; end if;
  end if; ok := ok + 1;
  perform public.share_steps(today, 5000);
  reset role;
  for i in 1..99 loop
    x := gen_random_uuid();
    insert into auth.users (id, email) values (x, x || '@example.com');
    insert into public.profiles (user_id, nickname, friend_code, share_steps)
      values (x, '테스트', translate(lpad(i::text, 8, '0'), '01', 'XY'), true);
    insert into public.shared_steps values (x, today, case when i <= 33 then 6000 else 4000 end);
  end loop;
  set local role authenticated;
  n := public.my_week_percentile();
  if n <> 34 then raise exception 'FAIL percentile %', n; end if; ok := ok + 1;

  -- 친구 한도
  reset role;
  insert into public.friendships (user_a, user_b, requested_by)
    select least(a, p.user_id), greatest(a, p.user_id), a from public.profiles p where p.nickname = '테스트' limit 49;
  set local role authenticated;
  select friend_code into r from public.my_profile();
  perform set_config('request.jwt.claims', json_build_object('sub', c)::text, true);
  select friend_code into r from public.my_profile();
  perform set_config('request.jwt.claims', json_build_object('sub', a)::text, true);
  if public.send_friend_request(r) <> 'limit' then raise exception 'FAIL limit'; end if; ok := ok + 1;

  -- 계정을 지우면 모두 함께 사라지기
  perform public.delete_own_account();
  reset role;
  if exists (select 1 from public.profiles where user_id = a) or exists (select 1 from public.friendships where a in (user_a, user_b))
    or exists (select 1 from public.shared_steps where user_id = a) or exists (select 1 from public.cheers where from_user = a)
    or exists (select 1 from public.user_blocks where a in (blocker, blocked)) then raise exception 'FAIL account cascade'; end if; ok := ok + 1;
  insert into t_result values (ok);
end;
$test$;
select 'PASS ' || n as result from t_result;
rollback;
