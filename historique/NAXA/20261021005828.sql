create or replace function public.can_operate_pharmacy(p_pharmacie uuid)
returns boolean
language sql stable security definer
set search_path = ''
as $fn$
  select public.can_access_pharmacy(p_pharmacie)
    and exists (select 1 from public.pharmacies ph where ph.id=p_pharmacie and ph.actif=true)
    and exists (
      select 1 from public.profiles p
      where p.id=(select auth.uid()) and p.actif=true
        and p.role::text in ('promoteur','responsable','caisse','pharmacie','admin')
    );
$fn$;
revoke all on function public.can_operate_pharmacy(uuid) from public,anon,authenticated;
grant execute on function public.can_operate_pharmacy(uuid) to authenticated;