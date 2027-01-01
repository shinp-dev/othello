-- Fresh Supabase databases may have granted the client roles EXECUTE directly
-- on legacy helpers created before the default privileges were tightened.
-- Removing PUBLIC alone does not clear those grants. Keep service jobs and
-- trigger owners intact, and do not invoke any cleanup function.
revoke execute on function
  public.initial_rating(), public.finalize_match_v2(uuid),
  public.release_active_match_reservations(), public.set_match_retention(),
  public.cleanup_expired_match_submissions(), public.cleanup_terminal_matches(),
  public.cleanup_expired_started_matches(), public.cleanup_stale_created_matches()
from public, anon, authenticated;
