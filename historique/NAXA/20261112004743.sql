create or replace function private.cima_dose_signature(p_text text)
returns text
language sql
immutable
parallel safe
set search_path = pg_catalog, extensions
as $$
  select string_agg(
    regexp_replace(replace(lower((m.parts)[1]), ',', '.'), '\\s+', '', 'g'),
    '|' order by m.ord
  )
  from regexp_matches(
    extensions.unaccent(coalesce(p_text, '')),
    '([0-9]+([.,][0-9]+)?[[:space:]]*(microgrammes?|mcg|µg|μg|ug|mg|g|ml|ui|%)([[:space:]]*/[[:space:]]*[0-9]+([.,][0-9]+)?[[:space:]]*(ml|g))?)',
    'gi'
  ) with ordinality as m(parts, ord);
$$;

create or replace function private.run_cima_bdpm_batch()
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, private, public, extensions, net
as $function$
declare
  v_job record;
  v_response record;
  v_payload jsonb;
  v_candidate jsonb;
  v_score numeric;
  v_form_score numeric;
  v_rank numeric;
  v_photo_boite text;
  v_photo_forme text;
  v_active text;
  v_nom text;
  v_forme text;
  v_search_term text;
  v_dose_signature text;
  v_candidate_dose_signature text;
  v_dose_ok boolean;
  v_sent integer := 0;
  v_processed integer := 0;
  v_request_id bigint;
begin
  if not pg_try_advisory_xact_lock(91736211) then
    return jsonb_build_object('status','worker_already_running');
  end if;

  for v_response in
    select j.cis, j.nom, j.forme, j.substances_actives, j.terme_recherche,
           r.status_code, r.content, r.timed_out, r.error_msg
    from private.medicaments_cima_bdpm_jobs j
    join net._http_response r on r.id = j.request_id
    where j.statut = 'en_cours'
  loop
    begin
      if v_response.status_code = 200 and coalesce(v_response.timed_out,false) = false then
        v_payload := v_response.content::jsonb;
        v_active := nullif(btrim(regexp_replace(
          regexp_replace(coalesce(v_response.substances_actives,''),
            '^(SULFATE D''|SULFATE DE |CHLORHYDRATE DE |CHLORHYDRATE D''|BROMHYDRATE DE |FUMARATE DE |MALEATE DE |PHOSPHATE DE |ACETATE DE )','','i'),
          ';.*$','','i')),'');
        v_nom := v_response.nom;
        v_forme := v_response.forme;
        v_dose_signature := private.cima_dose_signature(v_nom);

        if jsonb_array_length(coalesce(v_payload->'resultados','[]'::jsonb)) = 0 then
          if coalesce(v_response.terme_recherche,'') <> coalesce(v_nom,'') then
            update private.medicaments_cima_bdpm_jobs
               set statut='a_reessayer', terme_recherche=v_nom,
                   prochaine_tentative=now(), request_id=null,
                   erreur='Aucun résultat par substance : recherche secondaire par nom',
                   updated_at=now()
             where cis=v_response.cis;
          else
            update private.medicaments_cima_bdpm_jobs
               set statut='sans_correspondance', score=0, dose_concordante=false,
                   donnees_cima=v_payload, erreur=null, traite_le=now(),
                   request_id=null, updated_at=now()
             where cis=v_response.cis;
          end if;
        else
          v_candidate := null;
          v_score := 0;
          v_form_score := 0;
          v_rank := 0;
          v_dose_ok := false;

          select c.candidate, c.substance_score, c.form_score, c.rank_score,
                 c.dose_ok, c.dose_signature
            into v_candidate, v_score, v_form_score, v_rank,
                 v_dose_ok, v_candidate_dose_signature
          from (
            select e as candidate,
                   extensions.similarity(
                     extensions.unaccent(lower(coalesce(e#>>'{vtm,nombre}',e->>'nombre',''))),
                     extensions.unaccent(lower(coalesce(v_active,'')))
                   )::numeric as substance_score,
                   extensions.similarity(
                     extensions.unaccent(lower(coalesce(e#>>'{formaFarmaceutica,nombre}',''))),
                     extensions.unaccent(lower(coalesce(v_forme,'')))
                   )::numeric as form_score,
                   private.cima_dose_signature(coalesce(e->>'dosis','')) as dose_signature,
                   (
                     private.cima_dose_signature(v_nom) <> ''
                     and private.cima_dose_signature(coalesce(e->>'dosis','')) =
                         private.cima_dose_signature(v_nom)
                   ) as dose_ok,
                   (
                     0.68 * extensions.similarity(
                       extensions.unaccent(lower(coalesce(e#>>'{vtm,nombre}',e->>'nombre',''))),
                       extensions.unaccent(lower(coalesce(v_active,'')))
                     )
                     + 0.22 * case when
                       private.cima_dose_signature(v_nom) <> ''
                       and private.cima_dose_signature(coalesce(e->>'dosis','')) =
                           private.cima_dose_signature(v_nom)
                       then 1 else 0 end
                     + 0.10 * extensions.similarity(
                       extensions.unaccent(lower(coalesce(e#>>'{formaFarmaceutica,nombre}',''))),
                       extensions.unaccent(lower(coalesce(v_forme,'')))
                     )
                   )::numeric as rank_score
            from jsonb_array_elements(coalesce(v_payload->'resultados','[]'::jsonb)) e
          ) c
          order by c.rank_score desc, c.substance_score desc, c.form_score desc
          limit 1;

          if v_candidate is null then
            update private.medicaments_cima_bdpm_jobs
               set statut='sans_correspondance', score=0, dose_concordante=false,
                   donnees_cima=v_payload, erreur=null, traite_le=now(),
                   request_id=null, updated_at=now()
             where cis=v_response.cis;
          else
            v_photo_boite := null;
            v_photo_forme := null;
            select f->>'url' into v_photo_boite
              from jsonb_array_elements(coalesce(v_candidate->'fotos','[]'::jsonb)) f
             where f->>'tipo'='materialas' limit 1;
            select f->>'url' into v_photo_forme
              from jsonb_array_elements(coalesce(v_candidate->'fotos','[]'::jsonb)) f
             where f->>'tipo'='formafarmac' limit 1;

            update private.medicaments_cima_bdpm_jobs
               set statut = case
                     when v_score >= 0.72 and coalesce(v_dose_ok,false) and v_rank >= 0.78
                       then 'correspondance_forte'
                     when v_score >= 0.38 then 'a_verifier'
                     else 'sans_correspondance' end,
                   score=round(coalesce(v_rank,0)::numeric,4),
                   dose_concordante=coalesce(v_dose_ok,false),
                   nregistro=v_candidate->>'nregistro',
                   nom_cima=v_candidate->>'nombre',
                   forme_cima=v_candidate#>>'{formaFarmaceutica,nombre}',
                   dosage_cima=v_candidate->>'dosis',
                   substance_cima=v_candidate#>>'{vtm,nombre}',
                   image_boite_url=v_photo_boite,
                   image_forme_url=v_photo_forme,
                   donnees_cima=v_candidate,
                   erreur=null, traite_le=now(), request_id=null, updated_at=now()
             where cis=v_response.cis;
          end if;
        end if;
      else
        update private.medicaments_cima_bdpm_jobs
           set statut=case when tentatives < 3 then 'a_reessayer' else 'echec' end,
               prochaine_tentative=now()+interval '5 minutes',
               erreur=coalesce(v_response.error_msg,'HTTP status '||coalesce(v_response.status_code::text,'unknown')),
               request_id=null, updated_at=now()
         where cis=v_response.cis;
      end if;
      v_processed := v_processed + 1;
    exception when others then
      update private.medicaments_cima_bdpm_jobs
         set statut=case when tentatives < 3 then 'a_reessayer' else 'echec' end,
             prochaine_tentative=now()+interval '5 minutes',
             erreur=sqlerrm, request_id=null, updated_at=now()
       where cis=v_response.cis;
    end;
  end loop;

  for v_job in
    select cis, nom,
      coalesce(nullif(terme_recherche,''), nullif(btrim(regexp_replace(
        regexp_replace(coalesce(substances_actives,''), '^(SULFATE D''|SULFATE DE |CHLORHYDRATE DE |CHLORHYDRATE D''|BROMHYDRATE DE |FUMARATE DE |MALEATE DE |PHOSPHATE DE |ACETATE DE )','','i'),
        ';.*$','','i')),''), nom) as search_term
    from private.medicaments_cima_bdpm_jobs
    where statut in ('a_traiter','a_reessayer')
      and prochaine_tentative <= now()
      and tentatives < 3
    order by cis
    limit 10
  loop
    begin
      v_request_id := net.http_get(
        url := 'https://cima.aemps.es/cima/rest/medicamentos',
        params := jsonb_build_object('nombre',v_job.search_term),
        headers := jsonb_build_object('Accept','application/json','User-Agent','NAXA-medication-catalog/1.0'),
        timeout_milliseconds := 15000
      );
      update private.medicaments_cima_bdpm_jobs
         set statut='en_cours', request_id=v_request_id,
             terme_recherche=v_job.search_term,
             tentatives=tentatives+1, erreur=null, updated_at=now()
       where cis=v_job.cis;
      v_sent := v_sent + 1;
    exception when others then
      update private.medicaments_cima_bdpm_jobs
         set statut=case when tentatives < 2 then 'a_reessayer' else 'echec' end,
             tentatives=tentatives+1, prochaine_tentative=now()+interval '5 minutes',
             erreur=sqlerrm, updated_at=now()
       where cis=v_job.cis;
    end;
  end loop;

  return jsonb_build_object('status','ok','sent',v_sent,'processed',v_processed);
end;
$function$;

revoke all on function private.cima_dose_signature(text) from public, anon, authenticated;
revoke all on function private.run_cima_bdpm_batch() from public, anon, authenticated;

update private.medicaments_cima_bdpm_jobs
   set statut='a_traiter', tentatives=0, request_id=null,
       prochaine_tentative=now(), terme_recherche=null,
       erreur=null, updated_at=now()
 where statut in ('a_verifier','sans_correspondance')
   and tentatives < 3;