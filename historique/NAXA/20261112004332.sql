
alter table private.medicaments_cima_bdpm_jobs add column if not exists dose_concordante boolean;
create or replace function private.run_cima_bdpm_batch()
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, private, public, extensions, net
as $$
declare
  v_job record;
  v_response record;
  v_payload jsonb;
  v_candidate jsonb;
  v_score numeric;
  v_photo_boite text;
  v_photo_forme text;
  v_active text;
  v_dose_digits text;
  v_candidate_dose_digits text;
  v_dose_ok boolean;
  v_sent integer := 0;
  v_processed integer := 0;
  v_request_id bigint;
begin
  if not pg_try_advisory_xact_lock(91736211) then
    return jsonb_build_object('status','worker_already_running');
  end if;

  for v_response in
    select j.cis, r.status_code, r.content, r.timed_out, r.error_msg
    from private.medicaments_cima_bdpm_jobs j
    join net._http_response r on r.id = j.request_id
    where j.statut = 'en_cours'
  loop
    begin
      if v_response.status_code = 200 and coalesce(v_response.timed_out,false) = false then
        v_payload := v_response.content::jsonb;
        select nullif(btrim(regexp_replace(
          regexp_replace(coalesce(substances_actives,''), '^(SULFATE D''|SULFATE DE |CHLORHYDRATE DE |CHLORHYDRATE D''|BROMHYDRATE DE |FUMARATE DE |MALEATE DE |PHOSPHATE DE |ACETATE DE )','','i'),
          ';.*$','','i')),''),
          regexp_replace(coalesce(nom,''),'[^0-9]','','g')
          into v_active,v_dose_digits
        from private.medicaments_cima_bdpm_jobs where cis=v_response.cis;

        v_candidate := null;
        v_score := 0;
        select e,
               extensions.similarity(
                 extensions.unaccent(lower(coalesce(e#>>'{vtm,nombre}',e->>'nombre',''))),
                 extensions.unaccent(lower(coalesce(v_active,'')))
               ),
               regexp_replace(coalesce(e->>'dosis',''),'[^0-9]','','g') = v_dose_digits
          into v_candidate, v_score, v_dose_ok
        from jsonb_array_elements(coalesce(v_payload->'resultados','[]'::jsonb)) e
        order by 2 + case when regexp_replace(coalesce(e->>'dosis',''),'[^0-9]','','g') = v_dose_digits and v_dose_digits<>'' then 0.35 else 0 end desc
        limit 1;

        if v_candidate is null then
          update private.medicaments_cima_bdpm_jobs
             set statut='sans_correspondance', score=0, dose_concordante=false,
                 donnees_cima=v_payload, erreur=null, traite_le=now(), updated_at=now()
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
             set statut = case when v_score >= 0.72 and coalesce(v_dose_ok,false) then 'correspondance_forte'
                               when v_score >= 0.38 then 'a_verifier'
                               else 'sans_correspondance' end,
                 score=round(coalesce(v_score,0)::numeric,4),
                 dose_concordante=coalesce(v_dose_ok,false),
                 nregistro=v_candidate->>'nregistro',
                 nom_cima=v_candidate->>'nombre',
                 forme_cima=v_candidate#>>'{formaFarmaceutica,nombre}',
                 dosage_cima=v_candidate->>'dosis',
                 substance_cima=v_candidate#>>'{vtm,nombre}',
                 image_boite_url=v_photo_boite,
                 image_forme_url=v_photo_forme,
                 donnees_cima=v_candidate,
                 erreur=null, traite_le=now(), updated_at=now()
           where cis=v_response.cis;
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
      nullif(btrim(regexp_replace(
        regexp_replace(coalesce(substances_actives,''), '^(SULFATE D''|SULFATE DE |CHLORHYDRATE DE |CHLORHYDRATE D''|BROMHYDRATE DE |FUMARATE DE |MALEATE DE |PHOSPHATE DE |ACETATE DE )','','i'),
        ';.*$','','i')),'') as active_query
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
        params := jsonb_build_object('nombre',coalesce(v_job.active_query,v_job.nom)),
        headers := jsonb_build_object('Accept','application/json','User-Agent','NAXA-medication-catalog/1.0'),
        timeout_milliseconds := 15000
      );
      update private.medicaments_cima_bdpm_jobs
         set statut='en_cours', request_id=v_request_id,
             terme_recherche=coalesce(v_job.active_query,v_job.nom),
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
$$;
revoke all on function private.run_cima_bdpm_batch() from public, anon, authenticated;
update private.medicaments_cima_bdpm_jobs
set statut='a_verifier',dose_concordante=false,updated_at=now()
where statut='correspondance_forte' and cis='60004487';
