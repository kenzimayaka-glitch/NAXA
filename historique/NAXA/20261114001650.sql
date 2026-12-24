begin;

create or replace function private.naxa_delivery_driver_can_act(p_user uuid,p_mission uuid)
returns boolean
language sql
stable
security definer
set search_path=''
as $function$
  select p_user is not null and exists (
    select 1
    from public.naxa_delivery_missions m
    join public.reservations r on r.id=m.reservation_id
    join public.profiles p on p.id=m.livreur_id and p.actif=true
    join public.pharmacies ph on ph.id=m.pharmacie_id
      and ph.actif=true and ph.archivee_le is null
    join public.naxa_professional_assignments a
      on a.profile_id=m.livreur_id
     and a.pharmacie_id=m.pharmacie_id
     and a.role_code='livreur'
     and a.statut='active'
     and a.commence_at<=now()
     and (
       a.expire_at is null
       or a.expire_at>now()
       or m.statut in ('accepted','picked_up','arrived')
     )
    where m.id=p_mission
      and m.livreur_id=p_user
      and public.naxa_business_function(p_user)='livreur'
      and public.naxa_active_role_pharmacy(p_user)=m.pharmacie_id
      and r.preparation_statut='prete_au_retrait'
      and (r.paiement_mode='especes_livraison' or r.paiement_statut='effectue')
  )
$function$;

create or replace function public.naxa_delivery_my_missions(p_include_history boolean default false)
returns jsonb
language plpgsql
stable
security definer
set search_path=''
as $function$
declare
  v_uid uuid:=auth.uid();
  v_pharmacy uuid;
  v_result jsonb;
begin
  if v_uid is null or public.naxa_business_function(v_uid)<>'livreur' then
    raise exception 'Espace Livreur requis';
  end if;
  select public.naxa_active_role_pharmacy(v_uid) into v_pharmacy;
  if v_pharmacy is null
    or not exists(select 1 from public.pharmacies ph where ph.id=v_pharmacy and ph.actif=true and ph.archivee_le is null)
    or (
      not exists(
        select 1 from public.naxa_professional_assignments a
        where a.profile_id=v_uid and a.pharmacie_id=v_pharmacy and a.role_code='livreur'
          and a.statut='active' and a.commence_at<=now()
          and (a.expire_at is null or a.expire_at>now())
      )
      and not exists(
        select 1 from public.naxa_delivery_missions m
        where m.livreur_id=v_uid and m.pharmacie_id=v_pharmacy
          and m.statut in ('accepted','picked_up','arrived')
      )
    ) then
    raise exception 'Affectation Livreur inactive';
  end if;

  select coalesce(jsonb_agg(jsonb_build_object(
    'id',m.id,'reservation_id',m.reservation_id,'statut',m.statut,
    'created_at',m.created_at,'ready_at',m.ready_at,'accepted_at',m.accepted_at,
    'picked_up_at',m.picked_up_at,'arrived_at',m.arrived_at,'delivered_at',m.delivered_at,
    'failure_code',m.failure_code,'failure_note',m.failure_note,
    'commande_statut',r.commande_statut,'total',r.total,'frais_livraison',r.frais_livraison,
    'created_order_at',r.created_at,'ville',r.ville_livraison,'quartier',r.quartier_livraison,
    'adresse',case when m.livreur_id=v_uid then r.adresse_livraison else null end,
    'repere',case when m.livreur_id=v_uid then r.repere_livraison else null end,
    'telephone',case when m.livreur_id=v_uid then r.telephone_livraison else null end,
    'items',case when m.livreur_id=v_uid then (
      select coalesce(jsonb_agg(jsonb_build_object(
        'quantite',ri.quantite,'nom',p.nom,'dosage',p.dosage
      ) order by ri.produit_id),'[]'::jsonb)
      from public.reservation_items ri join public.produits p on p.id=ri.produit_id
      where ri.reservation_id=r.id
    ) else '[]'::jsonb end
  ) order by case when m.statut='available' then 0 else 1 end,m.ready_at),'[]'::jsonb)
  into v_result
  from public.naxa_delivery_missions m
  join public.reservations r on r.id=m.reservation_id
  where m.pharmacie_id=v_pharmacy
    and (m.statut='available' or m.livreur_id=v_uid)
    and (p_include_history or m.statut in ('available','accepted','picked_up','arrived'))
    and r.preparation_statut='prete_au_retrait'
    and (r.paiement_mode='especes_livraison' or r.paiement_statut='effectue');
  return v_result;
end;
$function$;

create or replace function public.naxa_delivery_accept(p_mission uuid)
returns boolean
language plpgsql
security definer
set search_path=''
as $function$
declare
  v_uid uuid:=auth.uid();
  v_m public.naxa_delivery_missions%rowtype;
  v_r public.reservations%rowtype;
  v_pharmacy uuid;
  v_offer uuid;
begin
  if v_uid is null or public.naxa_business_function(v_uid)<>'livreur' then
    raise exception 'Poste Livreur actif requis';
  end if;
  v_pharmacy:=public.naxa_active_role_pharmacy(v_uid);
  if not exists(select 1 from public.pharmacies ph where ph.id=v_pharmacy and ph.actif=true and ph.archivee_le is null) then
    raise exception 'La pharmacie est suspendue ou archivée';
  end if;
  select * into v_m from public.naxa_delivery_missions where id=p_mission for update;
  if not found or v_m.statut<>'available' or v_m.pharmacie_id<>v_pharmacy then
    raise exception 'Mission déjà prise ou indisponible';
  end if;
  select * into v_r from public.reservations where id=v_m.reservation_id for share;
  if not found or v_r.preparation_statut<>'prete_au_retrait'
    or (v_r.paiement_mode<>'especes_livraison' and v_r.paiement_statut<>'effectue') then
    raise exception 'Stock et paiement doivent être confirmés avant l’acceptation du Livreur';
  end if;
  if not exists(select 1 from public.profiles p where p.id=v_uid and p.actif=true)
    or not exists(select 1 from public.naxa_professional_assignments a
      where a.profile_id=v_uid and a.pharmacie_id=v_pharmacy and a.role_code='livreur'
        and a.statut='active' and a.commence_at<=now()
        and (a.expire_at is null or a.expire_at>now())) then
    raise exception 'Affectation Livreur suspendue ou expirée';
  end if;

  insert into public.naxa_delivery_mission_offers(mission_id,reservation_id,pharmacie_id,livreur_id)
  select v_m.id,v_m.reservation_id,v_m.pharmacie_id,v_uid
  where not exists(select 1 from public.naxa_delivery_mission_offers o
    where o.mission_id=v_m.id and o.livreur_id=v_uid and o.offer_status='offered')
  returning id into v_offer;

  update public.naxa_delivery_missions
  set livreur_id=v_uid,statut='accepted',accepted_at=now(),updated_at=now()
  where id=p_mission and statut='available';
  if not found then raise exception 'Cette mission vient d’être prise par un autre livreur'; end if;

  update public.naxa_delivery_mission_offers
  set offer_status=case when livreur_id=v_uid then 'accepted' else 'lost' end,
      accepted_at=case when livreur_id=v_uid then now() else accepted_at end
  where mission_id=v_m.id and offer_status='offered';

  update public.reservations set commande_statut='livreur_assigne' where id=v_m.reservation_id;
  insert into public.naxa_delivery_events(mission_id,reservation_id,pharmacie_id,actor_id,event_type,label)
  values(v_m.id,v_m.reservation_id,v_m.pharmacie_id,v_uid,'accepted','Livraison acceptée par un livreur');
  return true;
end;
$function$;

commit;