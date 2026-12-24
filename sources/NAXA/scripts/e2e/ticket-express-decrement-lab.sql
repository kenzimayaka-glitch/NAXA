-- Disposable PG-only QA; no Supabase credentials and no production access.
-- Exercise actual migrated guard and decrement RPC against an isolated schema.
\set ON_ERROR_STOP on
create role anon;
create role authenticated;
create role service_role;
create schema private;
create function private.naxa_date_cameroun() returns date language sql stable as $$ select current_date $$;
create schema auth;
grant usage on schema auth to authenticated;
create function auth.uid() returns uuid language sql stable as $$
 select nullif(current_setting('request.jwt.claim.sub',true),'')::uuid
$$;
create table public.profiles(id uuid primary key, role text, pharmacie_id uuid, fonction_interne text, actif boolean);
create table public.pharmacies(id uuid primary key, actif boolean, visible_recherche boolean, archivee_le timestamptz);
create table public.produits(id uuid primary key);
create table public.caisses(id uuid primary key, pharmacie_id uuid not null);
create table public.caisses_sessions(id uuid primary key, caisse_id uuid not null references public.caisses, ouvert_par uuid, statut text);
create table public.ventes(id uuid primary key, pharmacie_id uuid not null, caisse_session_id uuid references public.caisses_sessions, created_by uuid, statut text, stock_decremented_at_draft boolean not null default false, reservation_id uuid, total_brut integer default 0, remise integer default 0, total_net integer default 0);
create table public.vente_lignes(id uuid primary key default gen_random_uuid(), vente_id uuid references public.ventes, produit_id uuid references public.produits, quantite integer not null check(quantite>0), prix_unitaire integer not null, cout_unitaire_fige integer not null default 0, total_ligne integer generated always as(quantite*prix_unitaire) stored);
create table public.stocks_lots(id uuid primary key, pharmacie_id uuid, produit_id uuid, quantite integer, date_peremption date, bloque boolean, created_at timestamptz);
create table public.stocks(pharmacie_id uuid, produit_id uuid, quantite integer, prix integer, updated_at timestamptz, date_peremption date);
create table public.reservations(id uuid primary key, pharmacie_id uuid, mode text, statut text, expires_at timestamptz, consumed_at timestamptz, stock_restored boolean, stock_decremented boolean);
create table public.reservation_items(reservation_id uuid, produit_id uuid, quantite integer);
create function public.is_admin() returns boolean language sql stable as $$ select exists(select 1 from public.profiles where id=auth.uid() and role='admin' and actif) $$;
create function public.naxa_caisse_actor_for_pharmacy(p_pharmacie uuid) returns boolean language sql stable as $$ select exists(select 1 from public.profiles where id=auth.uid() and role='caisse' and actif and pharmacie_id=p_pharmacie) $$;
create function public.can_operate_pharmacy(p_pharmacie uuid) returns boolean language sql stable as $$ select public.naxa_caisse_actor_for_pharmacy(p_pharmacie) $$;
\ir ../../supabase/migration_057_pos_lignes_fefo.sql
\ir ../../supabase/migration_158_caisse_basket_product_removal.sql
-- Canonical 215 add function with its 20261115 internal-stock substitution; no alternate add engine.
create or replace function private.naxa_pos_stock_vendable(
  p_pharmacie uuid,
  p_produit uuid
)
returns table(prix integer, quantite integer)
language plpgsql
stable
security definer
set search_path = ''
as $function$
declare
  v_stock public.stocks%rowtype;
  v_has_lots boolean;
  v_sellable integer;
  v_reserved integer;
  v_today date := private.naxa_date_cameroun();
begin
  if p_pharmacie is null or p_produit is null then
    return;
  end if;

  select s.* into v_stock
  from public.stocks s
  join public.pharmacies ph on ph.id = s.pharmacie_id
  where s.pharmacie_id = p_pharmacie
    and s.produit_id = p_produit
    and ph.actif is true
    and ph.archivee_le is null;

  if not found then
    return;
  end if;

  select exists (
    select 1 from public.stocks_lots l
    where l.pharmacie_id = p_pharmacie
      and l.produit_id = p_produit
  ) into v_has_lots;

  if v_has_lots then
    select coalesce(sum(l.quantite), 0)::integer
      into v_sellable
    from public.stocks_lots l
    where l.pharmacie_id = p_pharmacie
      and l.produit_id = p_produit
      and l.quantite > 0
      and coalesce(l.bloque, false) = false
      and (l.date_peremption is null or l.date_peremption >= v_today);
  else
    v_sellable := case
      when v_stock.date_peremption is null or v_stock.date_peremption >= v_today
        then greatest(coalesce(v_stock.quantite, 0), 0)
      else 0
    end;
  end if;

  select coalesce(sum(ri.quantite), 0)::integer
    into v_reserved
  from public.reservation_items ri
  join public.reservations r on r.id = ri.reservation_id
  where r.pharmacie_id = p_pharmacie
    and ri.produit_id = p_produit
    and r.mode in ('reservation', 'commande')
    and r.statut in ('en_attente', 'confirmee')
    and r.expires_at > now()
    and r.consumed_at is null
    and coalesce(r.stock_restored, false) = false
    and coalesce(r.stock_decremented, false) = false;

  return query
  select v_stock.prix,
         greatest(coalesce(v_sellable, 0) - coalesce(v_reserved, 0), 0);
end;
$function$;

revoke all on function private.naxa_pos_stock_vendable(uuid, uuid)
  from public, anon, authenticated, service_role;

comment on function private.naxa_pos_stock_vendable(uuid, uuid) is
  'Disponibilité interne Caisse : pharmacie active non archivée, lots FEFO non bloqués et non périmés, réservations déduites; indépendante de la visibilité Marketplace, du statut démo et du rafraîchissement public des stocks.';


create or replace function public.vente_ajouter_produit(
  p_vente uuid,p_produit uuid,p_quantite integer
)
returns integer
language plpgsql
security definer
set search_path = ''
as $function$
declare
  v_vente public.ventes%rowtype;
  v_prix integer;
  v_sellable integer;
  v_current integer;
  v_other_drafts integer;
begin
  if auth.uid() is null then raise exception 'Connexion requise'; end if;
  if p_vente is null or p_produit is null or p_quantite is null or p_quantite<=0 then
    raise exception 'Vente, produit et quantité positive requis';
  end if;
  select * into v_vente from public.ventes where id=p_vente for update;
  if not found or v_vente.statut<>'brouillon' then raise exception 'Vente introuvable ou déjà finalisée'; end if;
  if v_vente.stock_decremented_at_draft then
    raise exception 'Ancien panier déjà débité : abandonnez-le puis créez une nouvelle vente avant de poursuivre';
  end if;
  if v_vente.created_by is distinct from auth.uid() and not public.is_admin() then
    raise exception 'Seul le créateur du panier peut le modifier';
  end if;
  if not (public.is_admin() or public.naxa_caisse_actor_for_pharmacy(v_vente.pharmacie_id)) then
    raise exception 'Vente hors périmètre Caisse';
  end if;
  if not exists (
    select 1 from public.caisses_sessions cs
    where cs.id=v_vente.caisse_session_id and cs.statut='ouverte'
      and (public.is_admin() or cs.ouvert_par=auth.uid())
  ) then raise exception 'Session de caisse fermée ou hors périmètre'; end if;

  select s.prix into v_prix
  from public.stocks s
  where s.pharmacie_id=v_vente.pharmacie_id and s.produit_id=p_produit
  for update;
  if not found then raise exception 'Produit absent du stock de la pharmacie'; end if;

  select coalesce(max(a.quantite),0)::integer into v_sellable
  from private.naxa_pos_stock_vendable(v_vente.pharmacie_id,p_produit) a;
  select coalesce(sum(vl.quantite),0)::integer into v_current
  from public.vente_lignes vl where vl.vente_id=p_vente and vl.produit_id=p_produit;
  select coalesce(sum(vl.quantite),0)::integer into v_other_drafts
  from public.vente_lignes vl join public.ventes other on other.id=vl.vente_id
  where other.pharmacie_id=v_vente.pharmacie_id and other.statut='brouillon'
    and other.id<>p_vente and other.stock_decremented_at_draft=false
    and vl.produit_id=p_produit;
  if greatest(coalesce(v_sellable,0)-coalesce(v_other_drafts,0),0)<v_current+p_quantite then
    raise exception 'Quantité vendable insuffisante après réservations Marketplace et autres paniers';
  end if;

  insert into public.vente_lignes(vente_id,produit_id,quantite,prix_unitaire)
  values(p_vente,p_produit,p_quantite,v_prix);
  perform public.vente_recalculer_totaux(p_vente);
  return p_quantite;
end;
$function$;
revoke all on function public.vente_ajouter_produit(uuid,uuid,integer) from public,anon,authenticated;
grant execute on function public.vente_ajouter_produit(uuid,uuid,integer) to authenticated;


create trigger trg_naxa_guard_pos_line_write before insert or update or delete on public.vente_lignes for each row execute function public.naxa_guard_pos_line_write();
\ir ../../supabase/migrations/20261224173217_ticket_express_unit_decrement.sql
-- Reapply to check idempotent additive definition.
\ir ../../supabase/migrations/20261224173217_ticket_express_unit_decrement.sql

insert into public.pharmacies(id,actif,visible_recherche) values ('10000000-0000-0000-0000-000000000001',true,true),('10000000-0000-0000-0000-000000000002',true,true);
insert into public.profiles values ('20000000-0000-0000-0000-000000000001','caisse','10000000-0000-0000-0000-000000000001','caisse',true),('20000000-0000-0000-0000-000000000002','caisse','10000000-0000-0000-0000-000000000002','caisse',true);
insert into public.produits values ('30000000-0000-0000-0000-000000000001'),('30000000-0000-0000-0000-000000000002');
insert into public.caisses values ('40000000-0000-0000-0000-000000000001','10000000-0000-0000-0000-000000000001');
insert into public.caisses_sessions values ('50000000-0000-0000-0000-000000000001','40000000-0000-0000-0000-000000000001','20000000-0000-0000-0000-000000000001','ouverte');
insert into public.ventes(id,pharmacie_id,caisse_session_id,created_by,statut) values ('60000000-0000-0000-0000-000000000001','10000000-0000-0000-0000-000000000001','50000000-0000-0000-0000-000000000001','20000000-0000-0000-0000-000000000001','brouillon');
insert into public.vente_lignes(id,vente_id,produit_id,quantite,prix_unitaire,cout_unitaire_fige) values
 ('70000000-0000-0000-0000-000000000001','60000000-0000-0000-0000-000000000001','30000000-0000-0000-0000-000000000001',2,100,40),
 ('70000000-0000-0000-0000-000000000002','60000000-0000-0000-0000-000000000001','30000000-0000-0000-0000-000000000001',1,120,45),
 ('70000000-0000-0000-0000-000000000003','60000000-0000-0000-0000-000000000001','30000000-0000-0000-0000-000000000002',1,200,70);
insert into public.stocks(pharmacie_id,produit_id,quantite,prix,updated_at) values('10000000-0000-0000-0000-000000000001','30000000-0000-0000-0000-000000000001',20,150,now());
insert into public.stocks_lots values('80000000-0000-0000-0000-000000000001','10000000-0000-0000-0000-000000000001','30000000-0000-0000-0000-000000000001',20,current_date+30,false,now());
select public.vente_recalculer_totaux('60000000-0000-0000-0000-000000000001');
grant usage on schema public to authenticated,anon;
grant select on public.vente_lignes,public.ventes,public.stocks,public.stocks_lots to authenticated;
set role authenticated;
select set_config('request.jwt.claim.sub','20000000-0000-0000-0000-000000000002',false);
do $test$
begin
  begin
    perform public.vente_produit_decrementer('60000000-0000-0000-0000-000000000001','30000000-0000-0000-0000-000000000001',3);
    raise exception 'Unexpected acceptance';
  exception when others then if sqlerrm not like '%créateur du panier%' then raise; end if; end;
end;
$test$;
select set_config('request.jwt.claim.sub','20000000-0000-0000-0000-000000000001',false);
do $test$
declare v_sale uuid:='60000000-0000-0000-0000-000000000001'; v_prod uuid:='30000000-0000-0000-0000-000000000001';
begin
  if public.vente_ajouter_produit(v_sale,v_prod,1)<>1 then raise exception 'existing +1 RPC failed'; end if;
  if (select sum(quantite) from public.vente_lignes where vente_id=v_sale and produit_id=v_prod)<>4 or (select total_net from public.ventes where id=v_sale)<>670 then raise exception 'one additional unit or total incorrect'; end if;
  -- Consume the new unit(s) without assuming random UUID allocation order.
  if public.vente_produit_decrementer(v_sale,v_prod,4)<>3 then raise exception 'removing one of the single-unit rows failed'; end if;
  if public.vente_produit_decrementer(v_sale,v_prod,3)<>2 then raise exception 'single line not removed'; end if;
  if exists(select 1 from public.vente_lignes where id='70000000-0000-0000-0000-000000000002') then raise exception 'one-unit scan row not removed'; end if;
  begin
    perform public.vente_produit_decrementer(v_sale,v_prod,3);
    raise exception 'Duplicate accepted';
  exception when others then if sqlerrm not like '%Quantité modifiée%' then raise; end if; end;
  if public.vente_produit_decrementer(v_sale,v_prod,2)<>1 then raise exception 'multiunit row not decremented'; end if;
  if not exists(select 1 from public.vente_lignes where id='70000000-0000-0000-0000-000000000001' and quantite=1 and prix_unitaire=100 and cout_unitaire_fige=40 and total_ligne=100) then raise exception 'frozen line not preserved'; end if;
  if (select total_net from public.ventes where id=v_sale)<>300 then raise exception 'incorrect total'; end if;
  if public.vente_produit_decrementer(v_sale,v_prod,1)<>0 then raise exception 'last unit not removed'; end if;
  if (select total_net from public.ventes where id=v_sale)<>200 then raise exception 'other product removed'; end if;
  if (select quantite from public.stocks where produit_id=v_prod)<>20 or (select quantite from public.stocks_lots where produit_id=v_prod)<>20 then raise exception 'physical stock modified in draft'; end if;
  begin
    perform set_config('naxa.pos_internal_mutation','decrement_line',true);
    update public.vente_lignes set quantite=quantite-1 where vente_id=v_sale;
    raise exception 'Direct write accepted';
  exception when insufficient_privilege then null; end;
  raise notice 'PASS canonical +1 and migrated -1: isolated cashier, repeated stale request rejected, single/multiple/last unit and price/cost/stock invariants';
end;
$test$;
reset role;
update public.ventes set statut='payee' where id='60000000-0000-0000-0000-000000000001';
set role authenticated;
do $test$
begin
  begin
    perform public.vente_produit_decrementer('60000000-0000-0000-0000-000000000001','30000000-0000-0000-0000-000000000002',1);
    raise exception 'Paid sale modified';
  exception when others then if sqlerrm not like '%déjà finalisée%' then raise; end if; end;
end;
$test$;
reset role;
do $test$
begin
 if has_function_privilege('anon','public.vente_produit_decrementer(uuid,uuid,integer)','EXECUTE') or not has_function_privilege('authenticated','public.vente_produit_decrementer(uuid,uuid,integer)','EXECUTE') then raise exception 'incorrect RPC ACL'; end if;
end;
$test$;
