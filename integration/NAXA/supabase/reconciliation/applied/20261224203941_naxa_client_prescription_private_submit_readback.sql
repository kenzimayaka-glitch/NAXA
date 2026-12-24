-- Targeted patient flow from 20261116001000 and 20261116020000. No role or accreditation replacement.
set local lock_timeout='2s';
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values ('naxa-client-prescriptions','naxa-client-prescriptions',false,10485760,array['application/pdf','image/jpeg','image/png']);
create policy naxa_client_prescription_insert_own
  on storage.objects for insert to authenticated
  with check (
    bucket_id='naxa-client-prescriptions'
    and name ~ '^[0-9a-f-]{36}/[0-9a-f-]{36}/[0-9a-f-]{36}[.](pdf|jpeg|jpg|png)$'
    and array_length(storage.foldername(name),1)=2
    and (storage.foldername(name))[1]=(select auth.uid())::text
    and exists (
      select 1
      from public.profiles p
      join public.pharmacies ph on ph.id::text=(storage.foldername(name))[2]
      where p.id=(select auth.uid())
        and p.actif=true
        and private.naxa_business_function(p.id)='client'
        and ph.actif=true
        and ph.visible_recherche=true
        and ph.archivee_le is null
    )
    and coalesce(metadata->>'mimetype','') in ('application/pdf','image/jpeg','image/png')
  );


create policy naxa_client_prescription_read_linked
  on storage.objects for select to authenticated
  using (
    bucket_id='naxa-client-prescriptions'
    and exists (
      select 1 from public.prescriptions r
      where r.document_ref=objects.name and r.source='client'
        and r.client_id::text=split_part(objects.name,'/',1)
        and r.pharmacie_id::text=split_part(objects.name,'/',2)
        and (
          (r.client_id=(select auth.uid()) and private.naxa_business_function((select auth.uid()))='client')
          or (
            private.naxa_business_function((select auth.uid()))='pharmacien'
            and public.naxa_active_role_pharmacy((select auth.uid()))=r.pharmacie_id
          )
          or (select public.is_admin())
        )
    )
  );

create or replace function public.naxa_client_soumettre_ordonnance(
  p_pharmacie uuid,
  p_document_path text,
  p_note text default null
)
returns uuid
language plpgsql
security definer
set search_path=''
as $function$
declare
  v_client uuid:=auth.uid();
  v_prescription uuid;
begin
  if v_client is null then raise exception 'Connexion requise' using errcode='42501'; end if;
  if private.naxa_business_function(v_client) is distinct from 'client' then
    raise exception 'Repassez sur votre espace Client pour transmettre une ordonnance' using errcode='42501';
  end if;
  if not exists(
    select 1 from public.profiles p
    where p.id=v_client and p.actif=true
  ) then raise exception 'Compte Client inactif' using errcode='42501'; end if;
  if p_pharmacie is null or not exists(
    select 1 from public.pharmacies ph
    where ph.id=p_pharmacie and ph.actif=true
      and ph.visible_recherche=true and ph.archivee_le is null
  ) then raise exception 'Pharmacie indisponible pour les ordonnances Client' using errcode='P0002'; end if;
  if p_document_path is null
     or split_part(p_document_path,'/',1)<>v_client::text
     or split_part(p_document_path,'/',2)<>p_pharmacie::text
     or not exists(
       select 1 from storage.objects o
       where o.bucket_id='naxa-client-prescriptions'
         and o.name=p_document_path
         and coalesce(o.metadata->>'mimetype','') in ('application/pdf','image/jpeg','image/png')
     ) then
    raise exception 'Document d’ordonnance absent ou hors périmètre' using errcode='23514';
  end if;
  if length(trim(coalesce(p_note,'')))>2000 then
    raise exception 'La note dépasse 2 000 caractères' using errcode='22023';
  end if;

  perform pg_catalog.pg_advisory_xact_lock(pg_catalog.hashtextextended(p_document_path,0));
  select id into v_prescription from public.prescriptions where client_id=v_client and pharmacie_id=p_pharmacie and document_ref=p_document_path and source='client' limit 1;
  if found then return v_prescription; end if;
  insert into public.prescriptions(
    pharmacie_id,client_id,source,document_ref,statut,validateur_id,validee_at
  ) values(
    p_pharmacie,v_client,'client',p_document_path,'en_attente',null,null
  ) returning id into v_prescription;

  insert into public.prescription_items(
    prescription_id,designation_prescrite,quantite_prescrite,instructions
  ) values(
    v_prescription,'Document original joint — vérification par le Pharmacien',1,
    nullif(trim(coalesce(p_note,'')),'')
  );
  return v_prescription;
end
$function$;

revoke all on function public.naxa_client_soumettre_ordonnance(uuid,text,text) from public,anon;
grant execute on function public.naxa_client_soumettre_ordonnance(uuid,text,text) to authenticated;

create or replace function public.naxa_client_mes_ordonnances()
returns table(
  id uuid,
  pharmacie_id uuid,
  pharmacie_nom text,
  document_ref text,
  statut text,
  motif_rejet text,
  created_at timestamptz,
  preparation_statut text,
  motif_complement text
)
language plpgsql
stable
security definer
set search_path=''
as $function$
declare
  v_client uuid:=auth.uid();
begin
  if v_client is null then raise exception 'Connexion requise' using errcode='42501'; end if;
  if private.naxa_business_function(v_client) is distinct from 'client' then
    raise exception 'Repassez sur votre espace Client pour consulter vos ordonnances' using errcode='42501';
  end if;
  if not exists(select 1 from public.profiles where profiles.id=v_client and actif) then raise insufficient_privilege; end if;
  return query
  select r.id,r.pharmacie_id,ph.nom::text,r.document_ref,r.statut::text,r.motif_rejet,
    r.created_at,prep.statut,prep.motif_complement
  from public.prescriptions r
  join public.pharmacies ph on ph.id=r.pharmacie_id
  left join public.prescription_preparations prep on prep.prescription_id=r.id
  where r.client_id=v_client and r.source='client'
  order by r.created_at desc
  limit 100;
end
$function$;

revoke all on function public.naxa_client_mes_ordonnances() from public,anon;
grant execute on function public.naxa_client_mes_ordonnances() to authenticated;

create policy prescriptions_client_read_own on public.prescriptions for select to authenticated
using(client_id=(select auth.uid()) and source='client' and private.naxa_business_function((select auth.uid()))='client' and exists(select 1 from public.profiles p where p.id=(select auth.uid()) and p.actif));
grant select on public.prescriptions to authenticated;
-- Only the controlled RPC may create client records. All other flows retain their existing rules.
create policy prescriptions_document_guard on public.prescriptions as restrictive for insert to authenticated with check (source is distinct from 'client');
