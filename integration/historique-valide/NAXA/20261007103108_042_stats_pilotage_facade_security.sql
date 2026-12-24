create or replace function public.stats_pilotage_scope(p_jours integer default 7)
returns jsonb
language sql
stable
security definer
set search_path = ''
as $$
  select private.stats_pilotage_scope($1)
$$;
revoke all on function public.stats_pilotage_scope(integer) from public, anon, authenticated;
grant execute on function public.stats_pilotage_scope(integer) to authenticated;