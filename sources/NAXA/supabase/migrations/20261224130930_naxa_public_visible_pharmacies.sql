-- The anon policy never calls private.is_admin. Existing restrictive pilot policies stay in force.
set local lock_timeout = '3s';
do $guard$
begin
  if not exists (
    select 1 from pg_policies where schemaname='public' and tablename='pharmacies'
      and policyname='pharmacies_read' and cmd='SELECT' and permissive='PERMISSIVE'
      and roles='{public}' and qual='(actif OR private.is_admin())'
  ) then raise exception 'Unexpected pharmacies_read policy, review before changing it'; end if;
end $guard$;
alter policy pharmacies_read on public.pharmacies to authenticated;
create policy naxa_public_visible_pharmacies on public.pharmacies for select to anon
using (actif is true and visible_recherche is true and est_demo is false and archivee_le is null);
