begin;
alter table public.reservations
  add column if not exists preparation_statut text default 'non_commencee',
  add column if not exists preparation_demarre_le timestamptz,
  add column if not exists prete_au_retrait_le timestamptz;
do $$
begin
  if not exists (
    select 1 from pg_constraint
    where conrelid='public.reservations'::regclass
      and conname='reservations_preparation_statut_check'
  ) then
    alter table public.reservations
      add constraint reservations_preparation_statut_check
      check (preparation_statut in ('non_commencee','en_preparation','prete_au_retrait','annulee'));
  end if;
end $$;
commit;