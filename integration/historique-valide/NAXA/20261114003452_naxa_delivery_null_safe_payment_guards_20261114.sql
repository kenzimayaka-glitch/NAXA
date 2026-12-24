
DO $$
BEGIN
  IF EXISTS (SELECT 1 FROM public.reservations WHERE preparation_statut IS NULL) THEN
    RAISE EXCEPTION 'Réconciliation annulée : preparation_statut contient des NULL';
  END IF;
  ALTER TABLE public.reservations ALTER COLUMN preparation_statut SET NOT NULL;
END $$;

CREATE INDEX IF NOT EXISTS naxa_delivery_commission_pharmacie_month_idx
  ON public.naxa_delivery_commission_ledger (pharmacie_id, settlement_month);
CREATE INDEX IF NOT EXISTS naxa_delivery_commission_promoteur_month_idx
  ON public.naxa_delivery_commission_ledger (promoteur_id, settlement_month);
CREATE INDEX IF NOT EXISTS naxa_delivery_commission_zone_idx
  ON public.naxa_delivery_commission_ledger (zone_id);
CREATE INDEX IF NOT EXISTS naxa_delivery_events_actor_id_idx
  ON public.naxa_delivery_events (actor_id);
CREATE INDEX IF NOT EXISTS naxa_delivery_events_pharmacie_time_idx
  ON public.naxa_delivery_events (pharmacie_id, created_at DESC);
CREATE INDEX IF NOT EXISTS naxa_delivery_offers_pharmacie_status_time_idx
  ON public.naxa_delivery_mission_offers (pharmacie_id, offer_status, offered_at DESC);
CREATE INDEX IF NOT EXISTS naxa_delivery_offers_reservation_idx
  ON public.naxa_delivery_mission_offers (reservation_id);
CREATE INDEX IF NOT EXISTS naxa_delivery_missions_ready_by_idx
  ON public.naxa_delivery_missions (ready_by);
CREATE INDEX IF NOT EXISTS naxa_delivery_payment_caisse_session_idx
  ON public.naxa_delivery_payment_records (caisse_session_id);
CREATE INDEX IF NOT EXISTS naxa_delivery_payment_client_time_idx
  ON public.naxa_delivery_payment_records (client_id, created_at DESC);
CREATE INDEX IF NOT EXISTS naxa_delivery_payment_declared_by_idx
  ON public.naxa_delivery_payment_records (declared_by);
CREATE INDEX IF NOT EXISTS naxa_delivery_payment_livreur_time_idx
  ON public.naxa_delivery_payment_records (livreur_id, created_at DESC);
CREATE INDEX IF NOT EXISTS naxa_delivery_payment_validated_by_idx
  ON public.naxa_delivery_payment_records (validated_by);
CREATE INDEX IF NOT EXISTS naxa_delivery_reviews_client_time_idx
  ON public.naxa_delivery_reviews (client_id, created_at DESC);
CREATE INDEX IF NOT EXISTS naxa_livreur_invites_accepted_by_idx
  ON public.naxa_livreur_invites (accepted_by);
CREATE INDEX IF NOT EXISTS naxa_livreur_invites_assignment_idx
  ON public.naxa_livreur_invites (assignment_id);
CREATE INDEX IF NOT EXISTS naxa_livreur_invites_inviteur_time_idx
  ON public.naxa_livreur_invites (inviteur_id, created_at DESC);
CREATE INDEX IF NOT EXISTS naxa_livreur_invites_pharmacie_time_idx
  ON public.naxa_livreur_invites (pharmacie_id, created_at DESC);

CREATE OR REPLACE FUNCTION public.naxa_delivery_make_available(p_reservation uuid)
RETURNS uuid
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path TO ''
AS $function$
DECLARE
  v_r public.reservations%rowtype;
  v_pharmacy uuid;
  v_uid uuid := auth.uid();
BEGIN
  IF v_uid IS NULL THEN
    RAISE EXCEPTION 'Connexion requise';
  END IF;

  SELECT r.pharmacie_id INTO v_pharmacy
  FROM public.reservations r
  WHERE r.id = p_reservation;

  IF NOT FOUND OR NOT public.naxa_scope_allows(v_uid, v_pharmacy, 'PHARMACIE') THEN
    RAISE EXCEPTION 'Commande de livraison introuvable ou hors périmètre pharmacie';
  END IF;

  SELECT * INTO v_r
  FROM public.reservations
  WHERE id = p_reservation
  FOR UPDATE;

  IF NOT FOUND OR v_r.mode IS DISTINCT FROM 'commande' THEN
    RAISE EXCEPTION 'Commande de livraison introuvable';
  END IF;

  IF v_r.livraison_confirmee_stock_at IS NULL
     OR v_r.preparation_statut IS DISTINCT FROM 'prete_au_retrait'
     OR v_r.statut IN ('annulee', 'expiree', 'retiree') THEN
    RAISE EXCEPTION 'La mission ne peut être publiée qu’après préparation physique confirmée par Stock';
  END IF;

  IF v_r.paiement_mode IS NULL
     OR (v_r.paiement_mode IS DISTINCT FROM 'especes_livraison'
         AND v_r.paiement_statut IS DISTINCT FROM 'effectue') THEN
    RAISE EXCEPTION 'Le paiement doit être sélectionné et vérifié avant publication de la mission';
  END IF;

  RETURN public.naxa_delivery_make_available_before_preparation_gate(p_reservation);
END;
$function$;

DO $$
DECLARE
  v_def text;
  v_old text;
BEGIN
  -- Stock : autoriser la préparation uniquement après contrôle du périmètre et du paiement.
  SELECT pg_get_functiondef('public.gestionnaire_stock_commande_preparation(uuid,text)'::regprocedure)
  INTO v_def;

  v_old := 'if not found or v_r.mode<>''commande'' then raise exception ''Commande Marketplace introuvable''; end if;';
  IF strpos(v_def, v_old) = 0 THEN RAISE EXCEPTION 'Patch stock-preparation: bloc de périmètre introuvable'; END IF;
  v_def := replace(v_def, v_old, v_old || E'\n  if not public.naxa_scope_allows(v_uid,v_r.pharmacie_id,''PHARMACIE'') then raise exception ''Commande hors périmètre pharmacie''; end if;');

  v_old := 'if v_r.paiement_mode<>''especes_livraison'' and v_r.paiement_statut<>''effectue'' then';
  IF strpos(v_def, v_old) = 0 THEN RAISE EXCEPTION 'Patch stock-preparation: contrôle paiement introuvable'; END IF;
  v_def := replace(v_def, v_old, 'if v_r.paiement_mode is null or (v_r.paiement_mode is distinct from ''especes_livraison'' and v_r.paiement_statut is distinct from ''effectue'') then');
  EXECUTE v_def;

  -- Acceptation : un mode de paiement absent ne vaut jamais preuve de paiement.
  SELECT pg_get_functiondef('public.naxa_delivery_accept(uuid)'::regprocedure) INTO v_def;
  v_old := 'if not found or v_r.preparation_statut<>''prete_au_retrait''' || E'\n    or (v_r.paiement_mode<>''especes_livraison'' and v_r.paiement_statut<>''effectue'') then';
  IF strpos(v_def, v_old) = 0 THEN RAISE EXCEPTION 'Patch acceptation Livreur introuvable'; END IF;
  v_def := replace(v_def, v_old,
    'if not found or v_r.preparation_statut is distinct from ''prete_au_retrait''' || E'\n    or v_r.paiement_mode is null' || E'\n    or (v_r.paiement_mode is distinct from ''especes_livraison'' and v_r.paiement_statut is distinct from ''effectue'') then');
  EXECUTE v_def;

  -- Helper de dispatch : même garde que le wrapper, y compris en appel service interne.
  SELECT pg_get_functiondef('public.naxa_delivery_make_available_before_preparation_gate(uuid)'::regprocedure)
  INTO v_def;
  v_old := 'if v_r.commande_statut not in (''acceptee'',''preparation'',''livreur_assigne'')' || E'\n    or v_r.livraison_confirmee_stock_at is null' || E'\n    or v_r.statut in (''annulee'',''expiree'',''retiree'')' || E'\n    or v_r.livraison_demande_at is null then';
  IF strpos(v_def, v_old) = 0 THEN RAISE EXCEPTION 'Patch helper dispatch introuvable'; END IF;
  v_def := replace(v_def, v_old,
    'if v_r.commande_statut not in (''acceptee'',''preparation'',''livreur_assigne'')' || E'\n    or v_r.preparation_statut is distinct from ''prete_au_retrait''' || E'\n    or v_r.livraison_confirmee_stock_at is null' || E'\n    or v_r.paiement_mode is null' || E'\n    or (v_r.paiement_mode is distinct from ''especes_livraison'' and v_r.paiement_statut is distinct from ''effectue'')' || E'\n    or v_r.statut in (''annulee'',''expiree'',''retiree'')' || E'\n    or v_r.livraison_demande_at is null then');
  EXECUTE v_def;

  -- Lecture des missions et contrôle d'action : ne pas laisser passer un mode inconnu.
  SELECT pg_get_functiondef('private.naxa_delivery_driver_can_act(uuid,uuid)'::regprocedure) INTO v_def;
  v_old := 'and r.preparation_statut=''prete_au_retrait''' || E'\n      and (r.paiement_mode=''especes_livraison'' or r.paiement_statut=''effectue'')';
  IF strpos(v_def, v_old) = 0 THEN RAISE EXCEPTION 'Patch driver_can_act introuvable'; END IF;
  v_def := replace(v_def, v_old,
    'and r.preparation_statut=''prete_au_retrait''' || E'\n      and r.paiement_mode is not null' || E'\n      and (r.paiement_mode=''especes_livraison'' or r.paiement_statut=''effectue'')');
  EXECUTE v_def;

  SELECT pg_get_functiondef('public.naxa_delivery_my_missions(boolean)'::regprocedure) INTO v_def;
  v_old := 'and r.preparation_statut=''prete_au_retrait''' || E'\n    and (r.paiement_mode=''especes_livraison'' or r.paiement_statut=''effectue'');';
  IF strpos(v_def, v_old) = 0 THEN RAISE EXCEPTION 'Patch liste missions introuvable'; END IF;
  v_def := replace(v_def, v_old,
    'and r.preparation_statut=''prete_au_retrait''' || E'\n    and r.paiement_mode is not null' || E'\n    and (r.paiement_mode=''especes_livraison'' or r.paiement_statut=''effectue'');');
  EXECUTE v_def;

  -- Retrait : défense en profondeur après le contrôle privé.
  SELECT pg_get_functiondef('public.naxa_delivery_pickup(uuid,double precision,double precision,double precision)'::regprocedure)
  INTO v_def;
  v_old := 'if v_r.commande_statut<>''livreur_assigne'' or v_r.preparation_statut<>''prete_au_retrait'' then';
  IF strpos(v_def, v_old) = 0 THEN RAISE EXCEPTION 'Patch pickup commande introuvable'; END IF;
  v_def := replace(v_def, v_old, 'if v_r.commande_statut is distinct from ''livreur_assigne'' or v_r.preparation_statut is distinct from ''prete_au_retrait'' then');
  v_old := 'if v_r.paiement_mode<>''especes_livraison'' and v_r.paiement_statut<>''effectue'' then';
  IF strpos(v_def, v_old) = 0 THEN RAISE EXCEPTION 'Patch pickup paiement introuvable'; END IF;
  v_def := replace(v_def, v_old, 'if v_r.paiement_mode is null or (v_r.paiement_mode is distinct from ''especes_livraison'' and v_r.paiement_statut is distinct from ''effectue'') then');
  EXECUTE v_def;

  -- Déclaration d'espèces : NULL n'est jamais assimilé à espèces.
  SELECT pg_get_functiondef('public.naxa_delivery_courier_declare_cash(uuid,integer)'::regprocedure)
  INTO v_def;
  v_old := 'v_r.paiement_mode<>''especes_livraison''';
  IF strpos(v_def, v_old) = 0 THEN RAISE EXCEPTION 'Patch déclaration espèces introuvable'; END IF;
  v_def := replace(v_def, v_old, 'v_r.paiement_mode is distinct from ''especes_livraison''');
  EXECUTE v_def;

  -- Caisse : les deux branches de paiement rejettent un mode absent ou inattendu.
  SELECT pg_get_functiondef('public.naxa_delivery_pos_encaisser(uuid,uuid,integer,text,text,text)'::regprocedure)
  INTO v_def;
  v_old := 'v_r.paiement_mode<>''especes_livraison''';
  IF strpos(v_def, v_old) = 0 THEN RAISE EXCEPTION 'Patch caisse espèces introuvable'; END IF;
  v_def := replace(v_def, v_old, 'v_r.paiement_mode is distinct from ''especes_livraison''');
  v_old := 'v_r.paiement_mode<>v_expected_channel';
  IF strpos(v_def, v_old) = 0 THEN RAISE EXCEPTION 'Patch caisse mobile introuvable'; END IF;
  v_def := replace(v_def, v_old, 'v_r.paiement_mode is distinct from v_expected_channel');
  EXECUTE v_def;

  -- Finalisation : éviter toute livraison/commission si le mode n'est pas identifié.
  SELECT pg_get_functiondef('private.naxa_delivery_finalize_if_confirmed(uuid)'::regprocedure)
  INTO v_def;
  v_old := 'if v_r.paiement_statut<>''effectue'' then return false; end if;';
  IF strpos(v_def, v_old) = 0 THEN RAISE EXCEPTION 'Patch finalisation paiement introuvable'; END IF;
  v_def := replace(v_def, v_old, 'if v_r.paiement_mode is null or v_r.paiement_statut is distinct from ''effectue'' then return false; end if;');
  v_old := 'v_r.frais_livraison between 1500 and 20000';
  IF strpos(v_def, v_old) = 0 THEN RAISE EXCEPTION 'Patch commission livraison introuvable'; END IF;
  v_def := replace(v_def, v_old, 'v_r.frais_livraison between 1500 and 3500');
  EXECUTE v_def;
END $$;
