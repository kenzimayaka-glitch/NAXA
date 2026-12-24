create table if not exists public.medicaments_images (
  cis text not null,
  cip_code text not null,
  libelle_presentation text not null,
  image_path text,
  image_url text,
  source_nom text not null,
  source_url text,
  licence text,
  statut text not null default 'a_traiter'
    check (statut in ('a_traiter','image_stockee','sans_image_source','correspondance_a_verifier','erreur')),
  methode_correspondance text,
  updated_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  primary key (cis, cip_code),
  check (image_url is null or image_url like 'https://%')
);
create index if not exists medicaments_images_statut_idx on public.medicaments_images(statut);
create index if not exists medicaments_images_cis_idx on public.medicaments_images(cis);
alter table public.medicaments_images enable row level security;
drop policy if exists "Images médicament lisibles publiquement" on public.medicaments_images;
create policy "Images médicament lisibles publiquement" on public.medicaments_images
  for select to anon, authenticated using (statut = 'image_stockee');
grant select on public.medicaments_images to anon, authenticated;
grant all on public.medicaments_images to service_role;