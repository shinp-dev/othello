-- The legacy consent RPC keeps its signature for withdrawals. Never modify
-- participation periods as part of this migration or allow enrollment via NULL.
set local lock_timeout = '4s';

revoke execute on function public.get_research_position(text, text)
  from public, anon, authenticated;

create or replace function public.set_research_participation(
  p_enabled boolean,
  p_accepted_consent_version integer default null
)
returns table (
  participation_on boolean,
  current_consent_version integer,
  agreed_consent_version integer,
  reconsent_required boolean,
  research_subject_linked boolean,
  current_period_exists boolean,
  current_participation_id uuid,
  current_period_started_at timestamptz,
  eligible boolean,
  can_view_research_data boolean,
  qualifying_game_count integer,
  required_game_count integer,
  window_days integer,
  collection_enabled boolean,
  collection_allowed boolean
)
language plpgsql
security definer
set search_path = ''
as $$
declare
  caller_id uuid := auth.uid();
  subject_id uuid;
begin
  if caller_id is null then raise exception 'authentication required'; end if;
  if p_enabled is distinct from false then
    raise exception 'research enrollment closed' using errcode = '42501';
  end if;

  -- Serialize withdrawals with account deletion. A repeated withdrawal is harmless.
  select s.research_subject_id into subject_id
    from research_private.research_subjects s
   where s.account_user_id = caller_id
   for update;

  if found then
    update research_private.participation_periods pp
       set ended_at = now()
     where pp.research_subject_id = subject_id
       and pp.ended_at is null;
  end if;
  return query select * from research_private.get_participation_status_for(caller_id);
end;
$$;

revoke execute on function public.set_research_participation(boolean, integer) from public, anon;
grant execute on function public.set_research_participation(boolean, integer) to authenticated;
