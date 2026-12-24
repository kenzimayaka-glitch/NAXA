begin;

create or replace function private.naxa_partner_has_confirmed_payment(p_partner_id uuid)
returns boolean
language sql
stable
security definer
set search_path=''
as $function$
 select exists(
   select 1
   from public.admin_partner_dossiers d
   join public.abonnements_promoteurs a on a.promoteur_id=d.promoteur_id
   join public.abonnement_promoteur_paiements paid on paid.abonnement_id=a.id
   where d.partner_id=p_partner_id and paid.montant>0
 );
$function$;
revoke all on function private.naxa_partner_has_confirmed_payment(uuid) from public;
grant execute on function private.naxa_partner_has_confirmed_payment(uuid) to anon,authenticated,service_role;

drop policy if exists home_service_offers_partner_insert_draft on public.home_service_offers;
create policy home_service_offers_partner_insert_draft on public.home_service_offers
for insert to authenticated with check (
 status='draft' and exists(
  select 1 from public.partner_members pm
  join public.partners pa on pa.id=pm.partner_id
  join public.profiles pr on pr.id=pm.user_id
  where pm.partner_id=home_service_offers.partner_id
   and pm.user_id=auth.uid()
   and pm.member_role=any(array['owner','manager','operator'])
   and pa.status='active' and pa.partner_type='professionnel_domicile'
   and pr.actif=true
 )
);

drop policy if exists home_service_offers_partner_read on public.home_service_offers;
create policy home_service_offers_partner_read on public.home_service_offers
for select to authenticated using (
 exists(
  select 1 from public.partner_members pm
  join public.partners pa on pa.id=pm.partner_id
  join public.profiles pr on pr.id=pm.user_id
  where pm.partner_id=home_service_offers.partner_id
   and pm.user_id=auth.uid()
   and pm.member_role=any(array['owner','manager','operator'])
   and pa.status='active' and pa.partner_type='professionnel_domicile'
   and pr.actif=true
 )
);

drop policy if exists home_service_offers_partner_update_unpublished on public.home_service_offers;
create policy home_service_offers_partner_update_unpublished on public.home_service_offers
for update to authenticated using (
 exists(
  select 1 from public.partner_members pm
  join public.partners pa on pa.id=pm.partner_id
  join public.profiles pr on pr.id=pm.user_id
  where pm.partner_id=home_service_offers.partner_id
   and pm.user_id=auth.uid()
   and pm.member_role=any(array['owner','manager','operator'])
   and pa.status='active' and pa.partner_type='professionnel_domicile'
   and pr.actif=true
 )
) with check (
 status=any(array['draft','archived'])
 and exists(
  select 1 from public.partner_members pm
  join public.partners pa on pa.id=pm.partner_id
  join public.profiles pr on pr.id=pm.user_id
  where pm.partner_id=home_service_offers.partner_id
   and pm.user_id=auth.uid()
   and pm.member_role=any(array['owner','manager','operator'])
   and pa.status='active' and pa.partner_type='professionnel_domicile'
   and pr.actif=true
 )
);

drop policy if exists home_service_offers_public_read on public.home_service_offers;
create policy home_service_offers_public_read on public.home_service_offers
for select to anon,authenticated using (
 status='active'
 and private.naxa_partner_has_confirmed_payment(partner_id)
 and exists(
  select 1
  from public.partners pa
  join public.partner_universes pu on pu.partner_id=pa.id
  join public.universes u on u.slug='prestations' and u.enabled=true
  join public.feature_flags ff on ff.flag_key='universe.prestations' and ff.enabled=true
  where pa.id=home_service_offers.partner_id
   and pa.status='active'
   and pa.partner_type='professionnel_domicile'
   and pu.universe_slug='prestations' and pu.enabled=true
 )
);

drop policy if exists home_service_request_addresses_confirmed_partner_read on public.home_service_request_addresses;
create policy home_service_request_addresses_confirmed_partner_read on public.home_service_request_addresses
for select to authenticated using (
 exists(
  select 1
  from public.home_service_requests r
  join public.partner_members pm on pm.partner_id=r.partner_id
  join public.partners pa on pa.id=pm.partner_id
  join public.profiles pr on pr.id=pm.user_id
  where r.id=home_service_request_addresses.request_id
   and r.status in ('confirmed','completed')
   and pm.user_id=auth.uid()
   and pm.member_role=any(array['owner','manager','operator'])
   and pa.status='active'
   and pa.partner_type='professionnel_domicile'
   and pr.actif=true
 )
);

drop policy if exists home_service_requests_partner_read on public.home_service_requests;
create policy home_service_requests_partner_read on public.home_service_requests
for select to authenticated using (
 exists(
  select 1
  from public.partner_members pm
  join public.partners pa on pa.id=pm.partner_id
  join public.profiles pr on pr.id=pm.user_id
  where pm.partner_id=home_service_requests.partner_id
   and pm.user_id=auth.uid()
   and pm.member_role=any(array['owner','manager','operator'])
   and pa.status='active'
   and pa.partner_type='professionnel_domicile'
   and pr.actif=true
 )
);

commit;