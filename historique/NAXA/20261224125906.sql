set local lock_timeout = '3s';
-- Bring existing installations up to the duty contract of migration 070.
alter table public.pharmacies
  add column if not exists photo_verifiee_le timestamptz,
  add column if not exists garde_debut timestamptz,
  add column if not exists garde_fin timestamptz,
  add column if not exists garde_source_url text,
  add column if not exists garde_verifiee_le timestamptz;

-- One event per explicit selection. Never record a query, a patient or a device.
create or replace function public.naxa_selection_medicament(p_id uuid)
returns void language sql security invoker set search_path='' as $$
  insert into public.recherche_events(produit_id)
  select id from public.produits where id=p_id
$$;
create or replace function public.naxa_top_medicaments()
returns table(produit_id uuid) language sql stable security invoker set search_path='' as $$
  select e.produit_id from public.recherche_events e
  where e.created_at > now()-interval '7 days' and e.produit_id is not null
  group by e.produit_id order by count(*) desc, e.produit_id limit 10
$$;
revoke all on function public.naxa_selection_medicament(uuid), public.naxa_top_medicaments() from public,anon,authenticated;
grant execute on function public.naxa_selection_medicament(uuid), public.naxa_top_medicaments() to service_role;
