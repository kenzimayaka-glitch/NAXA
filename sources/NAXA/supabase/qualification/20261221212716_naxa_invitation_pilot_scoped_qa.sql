-- Archive de la migration QA hébergée 20261221212716. Ne pas rejouer sur une autre base.
-- Arrêt du pilote : révoquer EXECUTE des deux fonctions pour authenticated et service_role.
do $migration$
declare site uuid; mgr uuid; holder uuid; def text; guard text;
begin
select id into strict site from public.pharmacies where nom='Pilote interne NAXA+ | Invitations' and actif and not visible_recherche;
select id into strict mgr from public.profiles where actif and role='admin';
holder:=private.naxa_invitation_owner('pharmacy',site);
if holder is null then raise exception 'missing pilot owner';end if;
select pg_get_functiondef(oid) into strict def from pg_proc where oid='public.naxa_invitation_command(text,jsonb)'::regprocedure and md5(prosrc)='14f94d52f73a31cd1f2f5466f34295e0';
guard:=format($guard$
 if current_date>date '2027-01-20' or actor is null
    or actor not in (%1$L::uuid,%2$L::uuid)
    or private.naxa_invitation_owner('pharmacy',%3$L::uuid) is distinct from %2$L::uuid
    or not exists(select 1 from public.pharmacies where id=%3$L::uuid and actif and not visible_recherche)
 then raise exception 'not_allowed' using errcode='42501'; end if;
 if p_action='accept' then
   if actor<>%2$L::uuid or not exists(select 1 from public.naxa_access_invitations x
     where x.establishment_id=%3$L::uuid and x.workspace='pharmacy' and x.kind='holder'
       and x.invited_by=%1$L::uuid and x.target_user_id=actor
       and x.email_digest=sha256(convert_to(p_payload->>'token','UTF8')))
   then raise exception 'not_allowed' using errcode='42501'; end if;
 elsif actor<>%1$L::uuid then raise exception 'not_allowed' using errcode='42501';
 elsif p_action in ('list','create') then
   if p_payload->>'workspace' is distinct from 'pharmacy' or p_payload->>'establishmentId' is distinct from %3$L
   then raise exception 'not_allowed' using errcode='42501';end if;
 elsif p_action in ('revoke','resend') then
   if not exists(select 1 from public.naxa_access_invitations x where x.id::text=p_payload->>'id'
     and x.establishment_id=%3$L::uuid and x.workspace='pharmacy' and x.kind='holder'
     and x.invited_by=actor and x.target_user_id=%2$L::uuid)
   then raise exception 'not_allowed' using errcode='42501';end if;
 else raise exception 'not_allowed' using errcode='42501'; end if;
$guard$,mgr,holder,site);
if strpos(def,'if actor is null then')=0 then raise exception 'guard anchor';end if;
execute replace(def,'if actor is null then',guard||'if actor is null then');
select pg_get_functiondef(oid) into strict def from pg_proc where oid='public.naxa_invitation_sent(uuid,uuid)'::regprocedure and md5(prosrc)='8e386081fb5f598917adc8870780092e';
if strpos(def,'where id=p_id and email_generation')=0 then raise exception 'marker anchor';end if;
execute replace(def,'where id=p_id and email_generation',format('where current_date<=date ''2027-01-20'' and establishment_id=%L::uuid and invited_by=%L::uuid and target_user_id=%L::uuid and workspace=''pharmacy'' and kind=''holder'' and id=p_id and email_generation',site,mgr,holder));
end $migration$;
grant execute on function public.naxa_invitation_command(text,jsonb) to authenticated;
grant execute on function public.naxa_invitation_sent(uuid,uuid) to service_role;