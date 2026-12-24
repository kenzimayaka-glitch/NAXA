-- Décrément unitaire de Ticket Express. Migration additive, validation isolée avant application.
-- Un brouillon moderne réserve les quantités sans débit physique. Les anciens
-- brouillons déjà débités continuent d'utiliser le retrait ou l'abandon contrôlé.
set local lock_timeout='4s';

-- Extend only the existing, authenticated-owner trigger; preserve all other guards.
-- Direct UPDATE on vente_lignes remains revoked (including for a forged local GUC).
do $guard$
declare
  v_definition text;
  v_anchor text := $anchor$  if tg_op<>'INSERT' then
    raise exception 'Modification directe des lignes POS interdite';
  end if;$anchor$;
  v_extension text := $extension$  if tg_op='UPDATE' and coalesce(current_setting('naxa.pos_internal_mutation',true),'')='decrement_line'
    and old.quantite>1 and new.quantite=old.quantite-1
    and (to_jsonb(new)-'quantite'-'total_ligne')=(to_jsonb(old)-'quantite'-'total_ligne') then
    return new;
  end if;
  if tg_op<>'INSERT' then
    raise exception 'Modification directe des lignes POS interdite';
  end if;$extension$;
begin
  if has_any_column_privilege('authenticated','public.vente_lignes','UPDATE')
    or has_any_column_privilege('anon','public.vente_lignes','UPDATE') then
    raise exception 'Décrément refusé : droits directs de modification des lignes POS inattendus';
  end if;
  v_definition := pg_get_functiondef('public.naxa_guard_pos_line_write()'::regprocedure);
  if position(v_extension in v_definition)>0 then return; end if;
  if position(v_anchor in v_definition)=0
     or position('cs.ouvert_par' in v_definition)=0
     or position('remove_line' in v_definition)=0 then
    raise exception 'Garde POS inattendue, migration annulée';
  end if;
  execute replace(v_definition,v_anchor,v_extension);
end;
$guard$;

create or replace function public.vente_produit_decrementer(
  p_vente uuid,p_produit uuid,p_quantite_attendue integer
)
returns integer
language plpgsql
security definer
set search_path=''
as $decrement$
declare
  v_vente public.ventes%rowtype;
  v_session public.caisses_sessions%rowtype;
  v_ligne public.vente_lignes%rowtype;
  v_qte integer;
  v_after integer;
begin
  if auth.uid() is null then raise exception 'Connexion requise'; end if;
  if p_vente is null or p_produit is null or p_quantite_attendue is null or p_quantite_attendue<=0 then
    raise exception 'Vente, produit et quantité attendue positive requis';
  end if;
  select * into v_vente from public.ventes where id=p_vente for update;
  if not found or v_vente.statut<>'brouillon' then raise exception 'Vente introuvable ou déjà finalisée'; end if;
  if v_vente.stock_decremented_at_draft or v_vente.reservation_id is not null then
    raise exception 'Panier ancien ou de réservation : utilisez le parcours de retrait contrôlé';
  end if;
  if v_vente.created_by is distinct from auth.uid() and not public.is_admin() then
    raise exception 'Seul le créateur du panier peut le modifier';
  end if;
  if not (public.is_admin() or public.naxa_caisse_actor_for_pharmacy(v_vente.pharmacie_id)) then
    raise exception 'Vente hors périmètre Caisse';
  end if;
  select cs.* into v_session from public.caisses_sessions cs
    join public.caisses c on c.id=cs.caisse_id
    where cs.id=v_vente.caisse_session_id and c.pharmacie_id=v_vente.pharmacie_id
    for update of cs;
  if not found or v_session.statut<>'ouverte'
      or (not public.is_admin() and v_session.ouvert_par is distinct from auth.uid()) then
    raise exception 'Session de caisse fermée ou hors périmètre';
  end if;
  select coalesce(sum(quantite),0)::integer into v_qte
    from public.vente_lignes where vente_id=p_vente and produit_id=p_produit;
  if v_qte<>p_quantite_attendue then
    raise exception 'Quantité modifiée : actualisez le panier';
  end if;
  -- Each scan creates a line. Prefer consuming one such line; when a line has
  -- several units, update only quantity and preserve frozen price/cost/id.
  select * into v_ligne from public.vente_lignes
    where vente_id=p_vente and produit_id=p_produit
    order by (quantite=1) desc,id desc limit 1 for update;
  if not found or v_ligne.lot_id is not null then
    raise exception 'Ligne non modifiable : utilisez le parcours de retrait contrôlé';
  end if;
  if v_ligne.quantite=1 then
    perform set_config('naxa.pos_internal_mutation','remove_line',true);
    delete from public.vente_lignes where id=v_ligne.id;
  else
    perform set_config('naxa.pos_internal_mutation','decrement_line',true);
    update public.vente_lignes set quantite=quantite-1 where id=v_ligne.id;
  end if;
  if not found then raise exception 'Ligne non modifiée'; end if;
  perform set_config('naxa.pos_internal_mutation','',true);
  perform public.vente_recalculer_totaux(p_vente);
  select coalesce(sum(quantite),0)::integer into v_after
    from public.vente_lignes where vente_id=p_vente and produit_id=p_produit;
  if v_after<>p_quantite_attendue-1 then raise exception 'Décrément incohérent'; end if;
  return v_after;
end;
$decrement$;

revoke all on function public.vente_produit_decrementer(uuid,uuid,integer) from public,anon,authenticated;
grant execute on function public.vente_produit_decrementer(uuid,uuid,integer) to authenticated;
comment on function public.vente_produit_decrementer(uuid,uuid,integer) is
  'Décrémente exactement une unité du brouillon POS moderne, sous verrou et avec quantité attendue ; le stock physique reste intact jusqu’à l’encaissement.';
