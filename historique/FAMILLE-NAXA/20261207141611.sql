BEGIN;
-- Administrative review of merchant account ownership; not a credit confirmation.
-- Do not enable native destinations globally or accept payments merely on this review.

set local lock_timeout='2s';
set local statement_timeout='30s';
create function naxa_control_private.collection_admin_review_receiver(p_version uuid,p_source text,p_evidence text,p_activate boolean) returns text
language plpgsql security definer set search_path=pg_catalog as $$
declare r uuid:=naxa_control_private.collection_admin_receiver(); d naxa_control_private.collection_receiver_versions%rowtype; last_action text; ev text;
begin
 if p_version is null or p_source is null or p_source not in ('operator_portal','operator_statement','merchant_contract') or length(coalesce(btrim(p_evidence),'')) not between 12 and 200 or p_activate is null then raise exception 'COLLECTION_INVALID_REVIEW' using errcode='22023';end if;
 ev:=p_source||':'||btrim(p_evidence);
 perform pg_advisory_xact_lock(hashtextextended('naxa-collection:'||r::text,0));
 select * into d from naxa_control_private.collection_receiver_versions where id=p_version and purpose='subscription' and receiver_id=r for update;
 if not found then raise exception 'COLLECTION_ACCESS_DENIED' using errcode='42501';end if;
 select action into last_action from naxa_control_private.collection_receiver_events where version_id=d.id order by id desc limit 1;
 if last_action in ('disabled','rejected') then raise exception 'COLLECTION_REVIEW_CLOSED' using errcode='55000';end if;
 if last_action='activated' then
 if exists(select 1 from naxa_control_private.collection_receiver_active where version_id=d.id) then return 'active';end if;
 raise exception 'COLLECTION_REVIEW_INCONSISTENT' using errcode='55000';
 end if;
 if last_action is null then
 insert into naxa_control_private.collection_receiver_events(version_id,action,actor_id,evidence_reference) values(d.id,'verified',auth.uid(),ev);
 elsif last_action<>'verified' then raise exception 'COLLECTION_REVIEW_INCONSISTENT' using errcode='55000';end if;
 if not p_activate then return 'verified_inactive';end if;
 if exists(select 1 from naxa_control_private.collection_receiver_active where purpose='subscription' and receiver_id=r and provider=d.provider) then raise exception 'COLLECTION_REPLACE_REQUIRES_COORDINATION' using errcode='55000';end if;
 insert into naxa_control_private.collection_receiver_active(purpose,receiver_id,provider,version_id) values('subscription',r,d.provider,d.id);
 insert into naxa_control_private.collection_receiver_events(version_id,action,actor_id,evidence_reference) values(d.id,'activated',auth.uid(),ev);
 return 'active';
end $$;
create function naxa_control_private.collection_admin_suspend_receiver(p_version uuid,p_reason text) returns boolean
language plpgsql security definer set search_path=pg_catalog as $$
declare r uuid:=naxa_control_private.collection_admin_receiver(); d naxa_control_private.collection_receiver_versions%rowtype;
begin
 if p_version is null or length(coalesce(btrim(p_reason),'')) not between 8 and 250 then raise exception 'COLLECTION_INVALID_REASON' using errcode='22023';end if;
 perform pg_advisory_xact_lock(hashtextextended('naxa-collection:'||r::text,0));
 select * into d from naxa_control_private.collection_receiver_versions where id=p_version and purpose='subscription' and receiver_id=r for update;
 if not found then raise exception 'COLLECTION_ACCESS_DENIED' using errcode='42501';end if;
 -- Never silently leave an enabled legacy path after central suspension.
 if exists(select 1 from bootik.bk_payment_destinations where channel=d.provider and active)
 or exists(select 1 from grillad_private.subscription_destinations where channel=d.provider and enabled)
 or exists(select 1 from public.ns_subscription_destinations where channel=d.provider and active) then raise exception 'COLLECTION_NATIVE_SUSPENSION_REQUIRED' using errcode='55000';end if;
 delete from naxa_control_private.collection_receiver_active where version_id=d.id;
 if not found then return false;end if;
 insert into naxa_control_private.collection_receiver_events(version_id,action,actor_id,evidence_reference) values(d.id,'disabled',auth.uid(),btrim(p_reason));
 return true;
end $$;
create function public.naxa_control_collection_admin_review_receiver(p_version uuid,p_source text,p_evidence text,p_activate boolean) returns text
language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.collection_admin_review_receiver(p_version,p_source,p_evidence,p_activate)$$;
create function public.naxa_control_collection_admin_suspend_receiver(p_version uuid,p_reason text) returns boolean
language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.collection_admin_suspend_receiver(p_version,p_reason)$$;
revoke all on function naxa_control_private.collection_admin_review_receiver(uuid,text,text,boolean),naxa_control_private.collection_admin_suspend_receiver(uuid,text),public.naxa_control_collection_admin_review_receiver(uuid,text,text,boolean),public.naxa_control_collection_admin_suspend_receiver(uuid,text) from public,anon,authenticated,service_role;
grant execute on function naxa_control_private.collection_admin_review_receiver(uuid,text,text,boolean),naxa_control_private.collection_admin_suspend_receiver(uuid,text),public.naxa_control_collection_admin_review_receiver(uuid,text,text,boolean),public.naxa_control_collection_admin_suspend_receiver(uuid,text) to authenticated;


-- Authorized administrator selection of existing native client accounts.

set local lock_timeout='2s';
set local statement_timeout='30s';
create function naxa_control_private.collection_admin_pilot_candidates(p_product text) returns jsonb
language plpgsql stable security definer set search_path=pg_catalog as $$
begin
 perform naxa_control_private.collection_admin_receiver();
 if p_product is null or p_product not in ('loyable','bootik','naxa-services','grillad','zipple') then raise exception 'PILOT_PRODUCT_INVALID' using errcode='22023';end if;
 return coalesce((select jsonb_agg(to_jsonb(x) order by x.organization_name,x.account_name,x.actor_id) from (
 select c.actor_id,c.org_id,c.organization_name,c.account_name,p.expires_at,p.revoked_at
 from (
 select a.auth_user_id actor_id,a.org_id,o.name organization_name,a.display_name account_name
 from public.ly_auth_accounts a join public.ly_auth_orgs o on o.id=a.org_id where p_product='loyable' and o.active and a.role_code in ('owner','landlord')
 union all
 select m.user_id,m.organization_id,o.display_name,u.email::text from bootik.bk_members m join famille_core.applications a on a.id=m.app_id and a.code='bootik' join bootik.bk_organizations o on o.organization_id=m.organization_id and o.app_id=m.app_id join auth.users u on u.id=m.user_id where p_product='bootik'
 union all
 select m.auth_user_id,m.org_id,o.name,m.login_id from public.zp_members m join public.zp_organizations o on o.id=m.org_id where p_product='zipple' and o.active
 union all
 select a.auth_user_id,m.org_id,o.display_name,m.display_name from public.ns_accounts a join public.ns_members m on m.account_id=a.id join public.ns_organizations o on o.id=m.org_id where p_product='naxa-services' and o.status='active'
 union all
 select m.user_id,m.organization_id,o.legal_name,u.email::text from famille_core.memberships m join famille_core.applications a on a.id=m.app_id and a.code='grillad' join famille_core.organizations o on o.id=m.organization_id join auth.users u on u.id=m.user_id where p_product='grillad' and o.status='active' and o.deleted_at is null
 ) c left join naxa_control_private.collection_pilot_accounts p on p.product=p_product and p.actor_id=c.actor_id and p.org_id=c.org_id
 where c.actor_id is not null and naxa_control_private.collection_pilot_native_member(p_product,c.actor_id,c.org_id)
 order by c.organization_name,c.account_name,c.actor_id limit 100
 ) x),'[]'::jsonb);
end $$;
create function public.naxa_control_collection_pilot_candidates(p_product text) returns jsonb
language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.collection_admin_pilot_candidates(p_product)$$;
revoke all on function naxa_control_private.collection_admin_pilot_candidates(text),public.naxa_control_collection_pilot_candidates(text) from public,anon,authenticated,service_role;
grant execute on function naxa_control_private.collection_admin_pilot_candidates(text),public.naxa_control_collection_pilot_candidates(text) to authenticated;


DO $audit$ BEGIN
 IF has_function_privilege('anon','public.naxa_control_collection_admin_review_receiver(uuid,text,text,boolean)','EXECUTE') OR has_function_privilege('anon','public.naxa_control_collection_pilot_candidates(text)','EXECUTE') OR has_function_privilege('service_role','naxa_control_private.collection_admin_review_receiver(uuid,text,text,boolean)','EXECUTE') THEN RAISE EXCEPTION 'UNSAFE_REVIEW_GRANT';END IF;
END $audit$;
COMMIT;