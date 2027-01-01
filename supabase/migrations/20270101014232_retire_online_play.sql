-- Android 0.3.0 retires both matchmaking protocols and the social room client.
-- Preserve rows, account deletion, and Research. Reference only retired objects.
set local lock_timeout = '4s';

do $guard$
begin
  if exists (select from public.active_match_participants where expires_at > now())
     or exists (select from public.match_queue where expires_at > now())
     or exists (select from public.matches where play_lease_expires_at > now()
       or (release_status::text in ('MATCHED', 'ACTIVE', 'RECONNECTING', 'RESULT_PENDING')
          and (release_deadline > now() or reconnect_deadline > now()))) then
    raise exception 'Online retirement blocked by active match or waiting player';
  end if;
end
$guard$;

revoke execute on function
  public.enqueue_or_match(), public.claim_waiting_match(), public.cancel_waiting(),
  public.heartbeat_waiting(), public.reconcile_expired_active_match_for_user(),
  public.ack_match_started(uuid), public.get_match_start_state(uuid), public.abandon_match(uuid),
  public.submit_match_result(uuid, text, text, text, text, jsonb),
  public.enqueue_or_match_v2(uuid), public.claim_active_match_v2(), public.cancel_waiting_v2(uuid),
  public.ack_match_started_v2(uuid, integer), public.get_release_match_state_v2(uuid),
  public.resume_match_v2(uuid, integer), public.reconcile_match_v2(uuid), public.abandon_match_v2(uuid),
  public.publish_match_signal_v2(uuid, text, text, integer, integer),
  public.submit_match_result_v2(uuid, uuid, text, text, text, jsonb)
from public, anon, authenticated;

revoke all privileges on table
  public.match_queue, public.matches, public.active_match_participants,
  public.match_notifications, public.match_signaling, public.match_signals_v2,
  public.match_start_acks, public.match_start_acks_v2, public.match_submissions,
  public.match_result_claims_v2, public.match_results_v2,
  public.game_records, public.user_game_records, public.ratings, public.rating_history,
  public.rating_daily_snapshot
from public, anon, authenticated;
revoke all privileges on sequence public.match_signaling_id_seq from public, anon, authenticated;

do $retire$
declare
  topic text;
begin
  -- These two tables were introduced on the hosted project only.
  if to_regclass('public.play_profiles') is not null then
    revoke all privileges on table public.play_profiles from public, anon, authenticated;
  end if;
  if to_regclass('public.play_display_names') is not null then
    revoke all privileges on table public.play_display_names from public, anon, authenticated;
  end if;

  -- Remove the publication membership only, never the tables or the publication.
  for topic in select tablename from pg_catalog.pg_publication_tables
    where pubname = 'supabase_realtime' and schemaname = 'public'
      and tablename in ('match_signaling', 'match_notifications', 'match_signals_v2')
  loop
    execute format('alter publication supabase_realtime drop table public.%I', topic);
  end loop;
end
$retire$;
