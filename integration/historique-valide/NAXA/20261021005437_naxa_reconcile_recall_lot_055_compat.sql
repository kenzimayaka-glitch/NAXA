begin;
alter table public.rappels_lots add column if not exists date_rappel timestamptz not null default now();
create unique index if not exists rappels_lots_lot_id_uq on public.rappels_lots(lot_id);
create unique index if not exists rappels_lots_pharmacie_reference_uq on public.rappels_lots(pharmacie_id,reference_rappel) where reference_rappel is not null;
commit;