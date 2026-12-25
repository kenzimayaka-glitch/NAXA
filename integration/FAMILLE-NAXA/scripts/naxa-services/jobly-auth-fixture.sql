-- Ephemeral CI only. Seed accounts already created by the local Auth API.
do $lab$
declare
  acc uuid; org uuid; member uuid; site uuid; actor uuid; account_email text;
begin
  for i in 1..2 loop
    account_email := 'ns'||i||'@example.test';
    select id into strict actor from auth.users where email=account_email;
    site := ('00000000-0000-4000-8000-00000000000'||i)::uuid;
    insert into public.ns_accounts(auth_user_id,login_id,auth_alias,password_change_required)
      values(actor,'NS-TEST'||i,account_email,false) returning id into acc;
    insert into public.ns_organizations(display_name,business_mode) values('Test '||i,'solo') returning id into org;
    insert into public.ns_sites(id,org_id,code,name) values(site,org,'T0'||i,'Site '||i);
    insert into public.ns_workstations(org_id,site_id,code,name,kind) values(org,site,'RECEP','Accueil','reception');
    insert into public.ns_members(org_id,account_id,display_name,role_code,preferred_locale,discovery_completed_at,tour_completed_at)
      values(org,acc,'Test '||i,'promoter',case when i=1 then 'fr' else 'en' end,now(),now()) returning id into member;
    insert into public.ns_member_scopes(org_id,member_id,scope_type,scope_id,can_read,can_manage,can_operate)
      values(org,member,'organization',org,true,true,true);
    update public.ns_organizations set activity_profile='pressing',activity_profile_selected_at=now(),activity_profile_selected_by=member where id=org;
    insert into public.ns_legal_acceptances(org_id,member_id,document_type,document_version,locale)
      values(org,member,'terms','2026-11-v1','fr'),(org,member,'privacy','2026-11-v1','fr');
  end loop;
end $lab$;
notify pgrst, 'reload schema';
