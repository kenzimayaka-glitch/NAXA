-- QA only. Quote preparation, not a financial transaction or operator QR.
begin;
create or replace function public.naxa_counter_payment_prepare(p_vente uuid, p_canal text)
returns jsonb language plpgsql security definer set search_path=''
as $fn$
declare
  v public.ventes%rowtype;
  d public.naxa_merchant_payment_destinations%rowtype;
  v_name text;
  v_status text := 'destination_unavailable';
begin
  if auth.uid() is null or p_vente is null or p_canal is null or
     p_canal not in ('mtn_momo','orange_money') then
    raise exception 'Préparation de règlement invalide';
  end if;
  select * into v from public.ventes where id=p_vente for update;
  if not found or v.statut<>'brouillon' or v.created_by is distinct from auth.uid()
    or v.total_net is null or v.total_net<=0 or
    not public.naxa_caisse_actor_for_pharmacy(v.pharmacie_id) then
    raise exception 'Vente non éligible dans cette caisse';
  end if;
  if not exists (
    select 1 from public.caisses_sessions cs join public.caisses c on c.id=cs.caisse_id
    where cs.id=v.caisse_session_id and cs.statut='ouverte'
      and cs.ouvert_par=auth.uid() and c.actif=true and c.pharmacie_id=v.pharmacie_id
  ) or not exists (select 1 from public.vente_lignes where vente_id=v.id)
    or exists (select 1 from public.vente_paiements where vente_id=v.id)
  then
    raise exception 'Panier ou session non éligible';
  end if;
  select * into d from public.naxa_merchant_payment_destinations
    where pharmacie_id=v.pharmacie_id and partner_id is null and canal=p_canal
      and is_active=true and merchant_code ~ '^[0-9]{6}$';
  if found then
    v_name := d.merchant_name;
    v_status := 'provider_confirmation_required';
  end if;
  return jsonb_build_object('sale_id',v.id,'pharmacy_id',v.pharmacie_id,
    'amount',v.total_net,'currency','XAF','channel',p_canal,'status',v_status,
    'merchant_name',v_name,'merchant_code',null,'settlement_available',false);
end;
$fn$;
revoke all on function public.naxa_counter_payment_prepare(uuid,text) from public,anon,authenticated;
grant execute on function public.naxa_counter_payment_prepare(uuid,text) to authenticated;
comment on function public.naxa_counter_payment_prepare(uuid,text) is
  'Prépare les coordonnées de règlement d’une vente POS sans initier ni confirmer de paiement. Garde opérateur fermée jusqu’à qualification du finaliseur.';
commit;
