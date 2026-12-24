create policy naxa_invitation_pilot_anon_read on public.pharmacies as restrictive for select to anon
using (slug is distinct from 'pilote-prive-invitations-naxa');
create policy naxa_invitation_pilot_member_read on public.pharmacies as restrictive for select to authenticated
using (
  slug is distinct from 'pilote-prive-invitations-naxa'
  or (select private.is_admin())
  or public.naxa_scope_allows((select auth.uid()), id, 'PHARMACIE')
);