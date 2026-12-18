-- 일별 기록(daily_stats)을 최근 30일분만 남깁니다 — 개인정보처리방침 "5. 보관 기간".
--
-- 앱도 동기화할 때 자기 기록 중 30일 지난 것을 지우지만, 앱을 더 열지 않는 사용자의
-- 기록은 그 방법으로는 지워지지 않습니다. 그래서 서버가 매일 한 번 직접 지웁니다.
--
-- 날짜 기준은 한국 시간입니다. 오늘을 포함해 30일(오늘과 그 앞 29일)을 남기므로
-- 앱의 retentionCutoff(SyncRepository.kt)와 같은 경계입니다.
--
-- Supabase 대시보드 → SQL Editor에 붙여 한 번 실행하세요. 여러 번 실행해도 같은 작업이
-- 하나만 남습니다. pg_cron은 대시보드 Database → Extensions에서도 켤 수 있습니다.

create extension if not exists pg_cron with schema pg_catalog;

-- 같은 이름의 예전 작업이 있으면 지우고 다시 등록합니다.
select cron.unschedule(jobid) from cron.job where jobname = 'daily_stats_retention_30d';

-- 매일 03:17(UTC) = 한국 12:17에 실행합니다.
select cron.schedule(
  'daily_stats_retention_30d',
  '17 3 * * *',
  $$
    delete from public.daily_stats
    where stat_date < (now() at time zone 'Asia/Seoul')::date - 29
  $$
);

-- 이미 쌓여 있던 오래된 기록도 지금 한 번 지웁니다.
delete from public.daily_stats
where stat_date < (now() at time zone 'Asia/Seoul')::date - 29;
