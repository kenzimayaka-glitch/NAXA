set local lock_timeout='2s'; set local statement_timeout='25s';
-- Candidate B2, disposable qualification only. No policy is approved by this draft.

create table naxa_control_private.kyc_policies(
 id uuid primary key default gen_random_uuid(),
 app_id uuid not null references famille_core.applications(id),
 category text not null check(category ~ '^[a-z0-9_]{1,64}$'),
 version integer not null check(version>0),
 label text not null check(length(label) between 1 and 120),
 required_docs text[] not null check(cardinality(required_docs) between 1 and 30 and array_position(required_docs,null) is null),
 approved_at timestamptz,
 retired_at timestamptz,
 unique(app_id,category,version),unique(id,app_id)
);
create unique index kyc_one_current_policy on naxa_control_private.kyc_policies(app_id,category) where approved_at is not null and retired_at is null;
create table naxa_control_private.kyc_cases(
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null unique,
 app_id uuid not null references famille_core.applications(id),
 policy_id uuid not null,
 owner_id uuid not null references naxa_control_private.operators(user_id),
 origin text not null check(origin in ('commercial','support_agence','administration_directe')),
 region_code text not null check(region_code in ('AD','CE','ES','EN','LT','NO','NW','OU','SU','SW')),
 territory text not null check(length(territory) between 1 and 100),
 customer_name text not null check(length(customer_name) between 2 and 160),
 contact_phone text not null check(contact_phone ~ '^\+[1-9][0-9]{7,14}$'),
 status text not null default 'draft' check(status in ('draft','submitted','review','complement','rejected','validated')),
 revision integer not null default 1 check(revision>0),
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 foreign key(policy_id,app_id) references naxa_control_private.kyc_policies(id,app_id)
);
-- Only a future qualified private storage adapter may register actual evidence.
-- No authenticated INSERT, no client supplied attestation or arbitrary URL.
create table naxa_control_private.kyc_evidence(
 id uuid primary key default gen_random_uuid(),
 case_id uuid not null references naxa_control_private.kyc_cases(id),
 doc_code text not null check(doc_code ~ '^[a-z0-9_]{1,64}$'),
 revision integer not null check(revision>0),
 object_key text not null unique,
 sha256 text not null check(sha256 ~ '^[a-f0-9]{64}$'),
 checked_at timestamptz,
 checked_by uuid references naxa_control_private.operators(user_id),
 check((checked_at is null)=(checked_by is null)),
 unique(case_id,doc_code,revision)
);
create table naxa_control_private.kyc_history(
 id bigint generated always as identity primary key,
 case_id uuid not null references naxa_control_private.kyc_cases(id),
 actor uuid not null references naxa_control_private.operators(user_id),
 from_status text,
 to_status text not null,
 reason text not null,
 created_at timestamptz not null default now()
);
alter table naxa_control_private.kyc_policies enable row level security;
alter table naxa_control_private.kyc_cases enable row level security;
alter table naxa_control_private.kyc_evidence enable row level security;
alter table naxa_control_private.kyc_history enable row level security;
revoke all on naxa_control_private.kyc_policies,naxa_control_private.kyc_cases,naxa_control_private.kyc_evidence,naxa_control_private.kyc_history from public,anon,authenticated,service_role;
create function naxa_control_private.kyc_scope(p_app uuid,p_region text,p_territory text) returns boolean
language sql stable security definer set search_path=pg_catalog as $$
 select coalesce(naxa_control_private.operator_role()='administrator' or
 (naxa_control_private.operator_role() in ('commercial','support') and exists(
 select 1 from naxa_control_private.operator_app_scopes s
 join naxa_control_private.operator_territories t on t.user_id=s.user_id
 where s.user_id=auth.uid() and s.app_id=p_app and s.revoked_at is null
 and (t.region_code='ALL' or t.region_code=p_region)
 and (t.territory is null or t.territory=p_territory))),false)
 and exists(select 1 from famille_core.applications a where a.id=p_app and a.status='active')
$$;
create function naxa_control_private.kyc_catalog() returns jsonb
language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text:=naxa_control_private.operator_role();
begin
 if r is null or r not in ('administrator','commercial','support') then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 return coalesce((select jsonb_agg(to_jsonb(x) order by x.product,x.category) from (
 select p.id,p.app_id,a.display_name as product,p.category,p.version,p.label,p.required_docs
 from naxa_control_private.kyc_policies p join famille_core.applications a on a.id=p.app_id and a.status='active'
 where p.approved_at<=now() and p.retired_at is null and
 (r='administrator' or exists(select 1 from naxa_control_private.operator_app_scopes s join naxa_control_private.operator_territories t on t.user_id=s.user_id where s.user_id=auth.uid() and s.app_id=p.app_id and s.revoked_at is null))
 )x),'[]'::jsonb);
end $$;
create function naxa_control_private.kyc_create(p_request uuid,p_policy uuid,p_name text,p_phone text,p_region text,p_territory text) returns uuid
language plpgsql security definer set search_path=pg_catalog as $$
declare r text:=naxa_control_private.operator_role(); p naxa_control_private.kyc_policies%rowtype; c naxa_control_private.kyc_cases%rowtype; v uuid;
begin
 if r is null or r not in ('administrator','commercial','support') then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if p_request is null or p_name is null or length(btrim(p_name)) not between 2 and 160 or p_phone is null or p_phone !~ '^\+[1-9][0-9]{7,14}$' or p_region is null or p_region not in ('AD','CE','ES','EN','LT','NO','NW','OU','SU','SW') or p_territory is null or length(btrim(p_territory)) not between 1 and 100 then raise exception 'CONTROL_INVALID_KYC' using errcode='22023';end if;
 select * into p from naxa_control_private.kyc_policies where id=p_policy and approved_at<=now() and retired_at is null;
 if not found or not naxa_control_private.kyc_scope(p.app_id,p_region,btrim(p_territory)) then raise exception 'CONTROL_POLICY_OR_SCOPE_DENIED' using errcode='42501';end if;
 insert into naxa_control_private.kyc_cases(request_id,app_id,policy_id,owner_id,origin,region_code,territory,customer_name,contact_phone)
 values(p_request,p.app_id,p.id,auth.uid(),case r when 'administrator' then 'administration_directe' when 'support' then 'support_agence' else 'commercial' end,p_region,btrim(p_territory),btrim(p_name),p_phone)
 on conflict(request_id) do nothing returning id into v;
 if v is null then
 select * into c from naxa_control_private.kyc_cases where request_id=p_request;
 if not found or c.owner_id<>auth.uid() or c.policy_id<>p_policy or c.customer_name<>btrim(p_name) or c.contact_phone<>p_phone or c.region_code<>p_region or c.territory<>btrim(p_territory) then raise exception 'CONTROL_REQUEST_CONFLICT' using errcode='40001';end if;
 return c.id;
 end if;
 insert into naxa_control_private.kyc_history(case_id,actor,to_status,reason) values(v,auth.uid(),'draft','Case created');
 return v;
end $$;
create function naxa_control_private.kyc_list() returns jsonb
language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text:=naxa_control_private.operator_role();
begin
 if r is null or r not in ('administrator','commercial','support') then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 return coalesce((select jsonb_agg(to_jsonb(x) order by x.updated_at desc) from (
 select c.id,c.customer_name,c.contact_phone,c.origin,c.region_code,c.territory,c.status,c.revision,c.updated_at,p.label,p.version,a.display_name as product,
 p.required_docs,
 array(select d from unnest(p.required_docs)d where not exists(select 1 from naxa_control_private.kyc_evidence e where e.case_id=c.id and e.doc_code=d and e.revision=c.revision)) as missing_docs,
 array(select d from unnest(p.required_docs)d where not exists(select 1 from naxa_control_private.kyc_evidence e where e.case_id=c.id and e.doc_code=d and e.revision=c.revision and e.checked_at is not null)) as unchecked_docs
 from naxa_control_private.kyc_cases c join naxa_control_private.kyc_policies p on p.id=c.policy_id join famille_core.applications a on a.id=c.app_id
 where (r='administrator' or c.owner_id=auth.uid()) and naxa_control_private.kyc_scope(c.app_id,c.region_code,c.territory)
 order by c.updated_at desc,c.id limit 200)x),'[]'::jsonb);
end $$;
create function naxa_control_private.kyc_transition(p_case uuid,p_expected text,p_revision integer,p_next text,p_reason text) returns boolean
language plpgsql security definer set search_path=pg_catalog as $$
declare r text:=naxa_control_private.operator_role(); c naxa_control_private.kyc_cases%rowtype; p naxa_control_private.kyc_policies%rowtype;
begin
 if r is null or r not in ('administrator','commercial','support') then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if p_next is null or p_expected is null or p_revision is null or length(coalesce(btrim(p_reason),'')) not between 10 and 300 then raise exception 'CONTROL_INVALID_DECISION' using errcode='22023';end if;
 select * into c from naxa_control_private.kyc_cases where id=p_case for update;
 if not found or not naxa_control_private.kyc_scope(c.app_id,c.region_code,c.territory) or (r<>'administrator' and c.owner_id<>auth.uid()) then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if c.status<>p_expected or c.revision<>p_revision then raise exception 'CONTROL_STALE_CASE' using errcode='40001';end if;
 if not ((c.owner_id=auth.uid() and c.status in ('draft','complement') and p_next='submitted') or
 (r='administrator' and ((c.status='submitted' and p_next='review') or (c.status='review' and p_next in ('complement','rejected','validated'))))) then raise exception 'CONTROL_TRANSITION_DENIED' using errcode='42501';end if;
 select * into p from naxa_control_private.kyc_policies where id=c.policy_id;
 if p_next in ('submitted','validated') and (p.approved_at is null or p.approved_at>now() or p.retired_at is not null or exists(select 1 from unnest(p.required_docs)d where not exists(select 1 from naxa_control_private.kyc_evidence e where e.case_id=c.id and e.doc_code=d and e.revision=c.revision and (p_next<>'validated' or e.checked_at is not null)))) then raise exception 'CONTROL_KYC_EVIDENCE_REQUIRED' using errcode='42501';end if;
 update naxa_control_private.kyc_cases set status=p_next,revision=revision+case when p_next='complement' then 1 else 0 end,updated_at=now() where id=c.id;
 insert into naxa_control_private.kyc_history(case_id,actor,from_status,to_status,reason) values(c.id,auth.uid(),c.status,p_next,btrim(p_reason));
 return true;
end $$;
create function public.naxa_control_kyc_catalog() returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select naxa_control_private.kyc_catalog()$$;
create function public.naxa_control_kyc_create(p_request uuid,p_policy uuid,p_name text,p_phone text,p_region text,p_territory text) returns uuid language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.kyc_create(p_request,p_policy,p_name,p_phone,p_region,p_territory)$$;
create function public.naxa_control_kyc_list() returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select naxa_control_private.kyc_list()$$;
create function public.naxa_control_kyc_transition(p_case uuid,p_expected text,p_revision integer,p_next text,p_reason text) returns boolean language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.kyc_transition(p_case,p_expected,p_revision,p_next,p_reason)$$;
revoke all on function naxa_control_private.kyc_scope(uuid,text,text),naxa_control_private.kyc_catalog(),naxa_control_private.kyc_create(uuid,uuid,text,text,text,text),naxa_control_private.kyc_list(),naxa_control_private.kyc_transition(uuid,text,integer,text,text),public.naxa_control_kyc_catalog(),public.naxa_control_kyc_create(uuid,uuid,text,text,text,text),public.naxa_control_kyc_list(),public.naxa_control_kyc_transition(uuid,text,integer,text,text) from public,anon,authenticated,service_role;
grant execute on function naxa_control_private.kyc_catalog(),naxa_control_private.kyc_create(uuid,uuid,text,text,text,text),naxa_control_private.kyc_list(),naxa_control_private.kyc_transition(uuid,text,integer,text,text),public.naxa_control_kyc_catalog(),public.naxa_control_kyc_create(uuid,uuid,text,text,text,text),public.naxa_control_kyc_list(),public.naxa_control_kyc_transition(uuid,text,integer,text,text) to authenticated;


-- B2 isolated private image staging candidate. No Storage bucket or production migration.

create table naxa_control_private.kyc_image_staging(
 evidence_id uuid primary key references naxa_control_private.kyc_evidence(id) on delete restrict,
 mime text not null check(mime in ('image/jpeg','image/png')),
 content bytea not null check(octet_length(content) between 16 and 2097152),
 uploaded_by uuid not null references naxa_control_private.operators(user_id),
 created_at timestamptz not null default now()
);
alter table naxa_control_private.kyc_image_staging enable row level security;
revoke all on naxa_control_private.kyc_image_staging from public,anon,authenticated,service_role;
create function naxa_control_private.kyc_image_upload(p_case uuid,p_revision integer,p_doc text,p_mime text,p_base64 text) returns uuid
language plpgsql security definer set search_path=pg_catalog as $$
declare r text:=naxa_control_private.operator_role(); c naxa_control_private.kyc_cases%rowtype; pol naxa_control_private.kyc_policies%rowtype; b bytea; h text; e naxa_control_private.kyc_evidence%rowtype; v uuid;
begin
 if r is null or r not in ('administrator','commercial','support') then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if p_revision is null or p_doc is null or p_mime is null or p_mime not in ('image/jpeg','image/png') or p_base64 is null or length(p_base64)>2796204 or p_base64 !~ '^[A-Za-z0-9+/]+={0,2}$' then raise exception 'CONTROL_INVALID_IMAGE' using errcode='22023';end if;
 select * into c from naxa_control_private.kyc_cases where id=p_case for update;
 if not found or c.owner_id<>auth.uid() or not naxa_control_private.kyc_scope(c.app_id,c.region_code,c.territory) then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if c.revision<>p_revision or c.status not in ('draft','complement') then raise exception 'CONTROL_STALE_CASE' using errcode='40001';end if;
 select * into pol from naxa_control_private.kyc_policies where id=c.policy_id;
 if pol.approved_at is null or pol.approved_at>now() or pol.retired_at is not null or not (p_doc=any(pol.required_docs)) then raise exception 'CONTROL_POLICY_DENIED' using errcode='42501';end if;
 b:=decode(p_base64,'base64');
 if octet_length(b) not between 16 and 2097152 or (p_mime='image/png' and substring(b from 1 for 8)<>decode('89504e470d0a1a0a','hex')) or (p_mime='image/jpeg' and (substring(b from 1 for 3)<>decode('ffd8ff','hex') or substring(b from octet_length(b)-1 for 2)<>decode('ffd9','hex'))) then raise exception 'CONTROL_INVALID_IMAGE' using errcode='22023';end if;
 h:=encode(sha256(b),'hex');
 select * into e from naxa_control_private.kyc_evidence where case_id=c.id and doc_code=p_doc and revision=c.revision;
 if found then
  if e.sha256=h and exists(select 1 from naxa_control_private.kyc_image_staging i where i.evidence_id=e.id and i.mime=p_mime) then return e.id;end if;
  raise exception 'CONTROL_EVIDENCE_IMMUTABLE' using errcode='40001';
 end if;
 v:=gen_random_uuid();
 insert into naxa_control_private.kyc_evidence(id,case_id,doc_code,revision,object_key,sha256) values(v,c.id,p_doc,c.revision,'staging/'||v::text,h);
 insert into naxa_control_private.kyc_image_staging(evidence_id,mime,content,uploaded_by) values(v,p_mime,b,auth.uid());
 insert into naxa_control_private.action_log(actor,action_code,target,reason) values(auth.uid(),'kyc.image.upload',v,'Private image registered');
 return v;
end $$;
-- Only administration reviewing the current revision can read image bytes.
create function naxa_control_private.kyc_image_read(p_case uuid,p_revision integer,p_doc text) returns jsonb
language plpgsql security definer set search_path=pg_catalog as $$
declare c naxa_control_private.kyc_cases%rowtype; e naxa_control_private.kyc_evidence%rowtype; i naxa_control_private.kyc_image_staging%rowtype;
begin
 if naxa_control_private.operator_role() is distinct from 'administrator' then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 select * into c from naxa_control_private.kyc_cases where id=p_case;
 if not found or c.status<>'review' or c.revision is distinct from p_revision or not naxa_control_private.kyc_scope(c.app_id,c.region_code,c.territory) then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 select * into e from naxa_control_private.kyc_evidence where case_id=c.id and revision=c.revision and doc_code=p_doc;
 if not found then raise exception 'CONTROL_EVIDENCE_MISSING' using errcode='42501';end if;
 select * into i from naxa_control_private.kyc_image_staging where evidence_id=e.id;
 if not found or encode(sha256(i.content),'hex')<>e.sha256 then raise exception 'CONTROL_EVIDENCE_UNAVAILABLE' using errcode='42501';end if;
 insert into naxa_control_private.action_log(actor,action_code,target,reason) values(auth.uid(),'kyc.image.read',e.id,'Review image opened');
 return jsonb_build_object('id',e.id,'mime',i.mime,'base64',replace(encode(i.content,'base64'),chr(10),''),'sha256',e.sha256);
end $$;
create function naxa_control_private.kyc_image_check(p_case uuid,p_revision integer,p_evidence uuid,p_reason text) returns boolean
language plpgsql security definer set search_path=pg_catalog as $$
declare c naxa_control_private.kyc_cases%rowtype; e naxa_control_private.kyc_evidence%rowtype;
begin
 if naxa_control_private.operator_role() is distinct from 'administrator' then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if length(coalesce(btrim(p_reason),'')) not between 10 and 300 then raise exception 'CONTROL_INVALID_REASON' using errcode='22023';end if;
 select * into c from naxa_control_private.kyc_cases where id=p_case for update;
 if not found or c.status<>'review' or c.revision is distinct from p_revision or not naxa_control_private.kyc_scope(c.app_id,c.region_code,c.territory) then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 select * into e from naxa_control_private.kyc_evidence where id=p_evidence and case_id=c.id and revision=c.revision;
 if not found or not exists(select 1 from naxa_control_private.kyc_image_staging i where i.evidence_id=e.id and encode(sha256(i.content),'hex')=e.sha256) or not exists(select 1 from naxa_control_private.action_log l where l.actor=auth.uid() and l.target=e.id and l.action_code='kyc.image.read') then raise exception 'CONTROL_REVIEW_REQUIRED' using errcode='42501';end if;
 if e.checked_at is not null then return true;end if;
 update naxa_control_private.kyc_evidence set checked_at=now(),checked_by=auth.uid() where id=e.id;
 insert into naxa_control_private.action_log(actor,action_code,target,reason) values(auth.uid(),'kyc.image.check',e.id,btrim(p_reason));
 return true;
end $$;
create function public.naxa_control_kyc_image_upload(p_case uuid,p_revision integer,p_doc text,p_mime text,p_base64 text) returns uuid language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.kyc_image_upload(p_case,p_revision,p_doc,p_mime,p_base64)$$;
create function public.naxa_control_kyc_image_read(p_case uuid,p_revision integer,p_doc text) returns jsonb language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.kyc_image_read(p_case,p_revision,p_doc)$$;
create function public.naxa_control_kyc_image_check(p_case uuid,p_revision integer,p_evidence uuid,p_reason text) returns boolean language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.kyc_image_check(p_case,p_revision,p_evidence,p_reason)$$;
revoke all on function naxa_control_private.kyc_image_upload(uuid,integer,text,text,text),naxa_control_private.kyc_image_read(uuid,integer,text),naxa_control_private.kyc_image_check(uuid,integer,uuid,text),public.naxa_control_kyc_image_upload(uuid,integer,text,text,text),public.naxa_control_kyc_image_read(uuid,integer,text),public.naxa_control_kyc_image_check(uuid,integer,uuid,text) from public,anon,authenticated,service_role;
grant execute on function naxa_control_private.kyc_image_upload(uuid,integer,text,text,text),naxa_control_private.kyc_image_read(uuid,integer,text),naxa_control_private.kyc_image_check(uuid,integer,uuid,text),public.naxa_control_kyc_image_upload(uuid,integer,text,text,text),public.naxa_control_kyc_image_read(uuid,integer,text),public.naxa_control_kyc_image_check(uuid,integer,uuid,text) to authenticated;


-- B3 candidate: daily field reporting. No payment, account or entitlement mutations.

create table naxa_control_private.crm_reports(
 id uuid primary key default gen_random_uuid(),
 author_id uuid not null references naxa_control_private.operators(user_id),
 business_date date not null,
 status text not null default 'draft' check(status in ('draft','submitted')),
 submitted_at timestamptz,
 created_at timestamptz not null default now(),
 unique(author_id,business_date),
 check((status='submitted')=(submitted_at is not null))
);
create table naxa_control_private.crm_activities(
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null unique,
 report_id uuid not null references naxa_control_private.crm_reports(id),
 app_id uuid not null references famille_core.applications(id),
 region_code text not null check(region_code in ('AD','CE','ES','EN','LT','NO','NW','OU','SU','SW')),
 territory text not null check(length(territory) between 1 and 100),
 kind text not null check(kind in ('prospection','recrutement','activation','visite','vente')),
 customer_name text not null check(length(customer_name) between 2 and 160),
 contact_name text not null check(length(contact_name) between 2 and 160),
 contact_function text not null check(length(contact_function) between 1 and 100),
 phone text not null check(phone ~ '^\+[1-9][0-9]{7,14}$'),
 location_text text check(length(location_text) between 1 and 300),
 note text not null check(length(note) between 1 and 1000),
 followup_at timestamptz,
 lead_id uuid references naxa_control_private.crm_activities(id),
 kyc_case_id uuid references naxa_control_private.kyc_cases(id),
 latitude numeric(9,6) check(latitude between -90 and 90),
 longitude numeric(9,6) check(longitude between -180 and 180),
 created_at timestamptz not null default now(),
 check((latitude is null)=(longitude is null)),
 check(kind not in ('prospection','recrutement') or location_text is not null),
 check(kind<>'recrutement' or lead_id is null)
);
-- Dedicated reporting proof purpose; never reuse identity KYC scans.
-- No writer granted until a separate camera/storage adapter is qualified.
create table naxa_control_private.crm_field_proofs(
 activity_id uuid primary key references naxa_control_private.crm_activities(id),
 object_key text not null unique,
 sha256 text not null check(sha256 ~ '^[a-f0-9]{64}$'),
 registered_at timestamptz not null default now()
);
alter table naxa_control_private.crm_reports enable row level security;
alter table naxa_control_private.crm_activities enable row level security;
alter table naxa_control_private.crm_field_proofs enable row level security;
revoke all on naxa_control_private.crm_reports,naxa_control_private.crm_activities,naxa_control_private.crm_field_proofs from public,anon,authenticated,service_role;
create index crm_activity_report_idx on naxa_control_private.crm_activities(report_id);
create index crm_activity_lead_idx on naxa_control_private.crm_activities(lead_id);
create function naxa_control_private.crm_add(p_request uuid,p_app uuid,p_region text,p_territory text,p_kind text,p_name text,p_contact text,p_function text,p_phone text,p_location text,p_note text,p_followup timestamptz,p_lead uuid,p_kyc uuid,p_lat numeric,p_lon numeric) returns uuid
language plpgsql security definer set search_path=pg_catalog as $$
declare rid uuid; v uuid; d date:=(now() at time zone 'Africa/Douala')::date; old naxa_control_private.crm_activities%rowtype; owner uuid; state text;
begin
 if naxa_control_private.operator_role() is distinct from 'commercial' then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if p_request is null or p_kind is null or p_kind not in ('prospection','recrutement','activation','visite','vente') or p_region is null or p_region not in ('AD','CE','ES','EN','LT','NO','NW','OU','SU','SW') or p_territory is null or length(btrim(p_territory)) not between 1 and 100 or p_name is null or length(btrim(p_name)) not between 2 and 160 or p_contact is null or length(btrim(p_contact)) not between 2 and 160 or p_function is null or length(btrim(p_function)) not between 1 and 100 or p_phone is null or p_phone !~ '^\+[1-9][0-9]{7,14}$' or p_note is null or length(btrim(p_note)) not between 1 and 1000 or (p_location is not null and length(btrim(p_location))>300) or (p_kind in ('prospection','recrutement') and nullif(btrim(p_location),'') is null) or (p_lat is null)<>(p_lon is null) or (p_lat is not null and (p_lat not between -90 and 90 or p_lon not between -180 and 180)) or (p_kind='recrutement' and p_lead is not null) then raise exception 'CONTROL_INVALID_ACTIVITY' using errcode='22023';end if;
 if not naxa_control_private.territory_allowed(p_app,p_region,btrim(p_territory)) then raise exception 'CONTROL_SCOPE_DENIED' using errcode='42501';end if;
 -- Serialize idempotency token so concurrent retries cannot change payload.
 perform pg_advisory_xact_lock(hashtextextended(p_request::text,31942));
 select * into old from naxa_control_private.crm_activities where request_id=p_request;
 if found then
  select author_id into owner from naxa_control_private.crm_reports where id=old.report_id;
  if owner<>auth.uid() or row(old.app_id,old.region_code,old.territory,old.kind,old.customer_name,old.contact_name,old.contact_function,old.phone,old.location_text,old.note,old.followup_at,old.lead_id,old.kyc_case_id,old.latitude,old.longitude) is distinct from row(p_app,p_region,btrim(p_territory),p_kind,btrim(p_name),btrim(p_contact),btrim(p_function),p_phone,nullif(btrim(p_location),''),btrim(p_note),p_followup,p_lead,p_kyc,round(p_lat,6),round(p_lon,6)) then raise exception 'CONTROL_REQUEST_CONFLICT' using errcode='40001';end if;
  return old.id;
 end if;
 if p_lead is not null and not exists(select 1 from naxa_control_private.crm_activities l join naxa_control_private.crm_reports r on r.id=l.report_id where l.id=p_lead and l.kind='recrutement' and r.author_id=auth.uid() and l.app_id=p_app and l.region_code=p_region and l.territory=btrim(p_territory)) then raise exception 'CONTROL_LEAD_DENIED' using errcode='42501';end if;
 if p_kyc is not null and not exists(select 1 from naxa_control_private.kyc_cases c where c.id=p_kyc and c.owner_id=auth.uid() and c.app_id=p_app and c.region_code=p_region and c.territory=btrim(p_territory) and c.origin='commercial') then raise exception 'CONTROL_KYC_LINK_DENIED' using errcode='42501';end if;
 insert into naxa_control_private.crm_reports(author_id,business_date) values(auth.uid(),d) on conflict(author_id,business_date) do nothing;
 select id,status into rid,state from naxa_control_private.crm_reports where author_id=auth.uid() and business_date=d for update;
 if state<>'draft' then raise exception 'CONTROL_REPORT_SUBMITTED' using errcode='40001';end if;
 if (select count(*) from naxa_control_private.crm_activities where report_id=rid)>=100 then raise exception 'CONTROL_REPORT_LIMIT' using errcode='22023';end if;
 insert into naxa_control_private.crm_activities(request_id,report_id,app_id,region_code,territory,kind,customer_name,contact_name,contact_function,phone,location_text,note,followup_at,lead_id,kyc_case_id,latitude,longitude)
 values(p_request,rid,p_app,p_region,btrim(p_territory),p_kind,btrim(p_name),btrim(p_contact),btrim(p_function),p_phone,nullif(btrim(p_location),''),btrim(p_note),p_followup,p_lead,p_kyc,p_lat,p_lon) returning id into v;
 return v;
end $$;
create function naxa_control_private.crm_submit(p_report uuid) returns boolean
language plpgsql security definer set search_path=pg_catalog as $$
declare r naxa_control_private.crm_reports%rowtype;
begin
 if naxa_control_private.operator_role() is distinct from 'commercial' then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 select * into r from naxa_control_private.crm_reports where id=p_report and author_id=auth.uid() for update;
 if not found then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if r.status='submitted' then return true;end if;
 if not exists(select 1 from naxa_control_private.crm_activities where report_id=r.id) or exists(select 1 from naxa_control_private.crm_activities a where a.report_id=r.id and (not naxa_control_private.territory_allowed(a.app_id,a.region_code,a.territory) or (a.kind in ('activation','visite','vente') and (a.latitude is null or not exists(select 1 from naxa_control_private.crm_field_proofs f where f.activity_id=a.id))))) then raise exception 'CONTROL_REPORT_INCOMPLETE' using errcode='42501';end if;
 update naxa_control_private.crm_reports set status='submitted',submitted_at=now() where id=r.id;
 insert into naxa_control_private.action_log(actor,action_code,target,reason) values(auth.uid(),'crm.report.submit',r.id,'Daily field report submitted');
 return true;
end $$;
create function naxa_control_private.crm_list() returns jsonb
language plpgsql stable security definer set search_path=pg_catalog as $$
declare role_name text:=naxa_control_private.operator_role();
begin
 if role_name is null or role_name not in ('administrator','commercial') then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 return coalesce((select jsonb_agg(to_jsonb(x) order by x.business_date desc,x.created_at desc) from (
 select a.id,a.report_id,r.business_date,r.status as report_status,r.author_id,a.app_id,p.display_name as product,a.region_code,a.territory,a.kind,a.customer_name,a.contact_name,a.contact_function,a.phone,a.location_text,a.note,a.followup_at,a.lead_id,a.kyc_case_id,k.status as kyc_status,a.created_at,
 (a.kind in ('activation','visite','vente') and (a.latitude is null or not exists(select 1 from naxa_control_private.crm_field_proofs f where f.activity_id=a.id))) as proof_missing
 from naxa_control_private.crm_activities a join naxa_control_private.crm_reports r on r.id=a.report_id join famille_core.applications p on p.id=a.app_id left join naxa_control_private.kyc_cases k on k.id=a.kyc_case_id
 where (role_name='administrator' or (r.author_id=auth.uid() and naxa_control_private.territory_allowed(a.app_id,a.region_code,a.territory)))
 order by r.business_date desc,a.created_at desc,a.id limit 200)x),'[]'::jsonb);
end $$;
create function public.naxa_control_crm_add(p_request uuid,p_app uuid,p_region text,p_territory text,p_kind text,p_name text,p_contact text,p_function text,p_phone text,p_location text,p_note text,p_followup timestamptz,p_lead uuid,p_kyc uuid,p_lat numeric,p_lon numeric) returns uuid language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.crm_add(p_request,p_app,p_region,p_territory,p_kind,p_name,p_contact,p_function,p_phone,p_location,p_note,p_followup,p_lead,p_kyc,p_lat,p_lon)$$;
create function public.naxa_control_crm_submit(p_report uuid) returns boolean language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.crm_submit(p_report)$$;
create function public.naxa_control_crm_list() returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select naxa_control_private.crm_list()$$;
revoke all on function naxa_control_private.crm_add(uuid,uuid,text,text,text,text,text,text,text,text,text,timestamptz,uuid,uuid,numeric,numeric),naxa_control_private.crm_submit(uuid),naxa_control_private.crm_list(),public.naxa_control_crm_add(uuid,uuid,text,text,text,text,text,text,text,text,text,timestamptz,uuid,uuid,numeric,numeric),public.naxa_control_crm_submit(uuid),public.naxa_control_crm_list() from public,anon,authenticated,service_role;
grant execute on function naxa_control_private.crm_add(uuid,uuid,text,text,text,text,text,text,text,text,text,timestamptz,uuid,uuid,numeric,numeric),naxa_control_private.crm_submit(uuid),naxa_control_private.crm_list(),public.naxa_control_crm_add(uuid,uuid,text,text,text,text,text,text,text,text,text,timestamptz,uuid,uuid,numeric,numeric),public.naxa_control_crm_submit(uuid),public.naxa_control_crm_list() to authenticated;


-- Candidate B3-B/C only. No product writes, no production migration.

create table naxa_control_private.crm_photo_staging(
 activity_id uuid primary key references naxa_control_private.crm_field_proofs(activity_id),
 mime text not null check(mime in ('image/jpeg','image/png')),
 content bytea not null check(octet_length(content) between 16 and 2097152),
 created_at timestamptz not null default now()
);
alter table naxa_control_private.crm_photo_staging enable row level security;
revoke all on naxa_control_private.crm_photo_staging from public,anon,authenticated,service_role;
create function naxa_control_private.crm_photo_upload(p_activity uuid,p_mime text,p_base64 text,p_lat numeric,p_lon numeric) returns boolean
language plpgsql security definer set search_path=pg_catalog as $$
declare a naxa_control_private.crm_activities%rowtype; r naxa_control_private.crm_reports%rowtype; b bytea; h text; prior text;
begin
 if naxa_control_private.operator_role() is distinct from 'commercial' then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if p_mime is null or p_mime not in ('image/jpeg','image/png') or p_base64 is null or length(p_base64)>2796204 or p_base64 !~ '^[A-Za-z0-9+/]+={0,2}$' or (p_lat is null)<>(p_lon is null) or (p_lat is not null and (p_lat not between -90 and 90 or p_lon not between -180 and 180)) then raise exception 'CONTROL_INVALID_PHOTO' using errcode='22023';end if;
 select * into a from naxa_control_private.crm_activities where id=p_activity;
 if not found then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 -- Same report lock as submission: a proof may not be inserted after finalization.
 select * into r from naxa_control_private.crm_reports where id=a.report_id for update;
 if not found or r.author_id<>auth.uid() or not naxa_control_private.territory_allowed(a.app_id,a.region_code,a.territory) or a.kind not in ('activation','visite','vente') then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 select * into a from naxa_control_private.crm_activities where id=p_activity for update;
 if r.status<>'draft' then raise exception 'CONTROL_REPORT_SUBMITTED' using errcode='40001';end if;
 if a.latitude is null and p_lat is null then raise exception 'CONTROL_GPS_REQUIRED' using errcode='22023';end if;
 if a.latitude is not null and p_lat is not null and (a.latitude<>round(p_lat,6) or a.longitude<>round(p_lon,6)) then raise exception 'CONTROL_GPS_IMMUTABLE' using errcode='40001';end if;
 b:=decode(p_base64,'base64');
 if octet_length(b) not between 16 and 2097152 or (p_mime='image/png' and substring(b from 1 for 8)<>decode('89504e470d0a1a0a','hex')) or (p_mime='image/jpeg' and (substring(b from 1 for 3)<>decode('ffd8ff','hex') or substring(b from octet_length(b)-1 for 2)<>decode('ffd9','hex'))) then raise exception 'CONTROL_INVALID_PHOTO' using errcode='22023';end if;
 h:=encode(sha256(b),'hex');
 select sha256 into prior from naxa_control_private.crm_field_proofs where activity_id=a.id;
 if found then
  if prior=h and exists(select 1 from naxa_control_private.crm_photo_staging s where s.activity_id=a.id and s.mime=p_mime) then return true;end if;
  raise exception 'CONTROL_PROOF_IMMUTABLE' using errcode='40001';
 end if;
 if (select count(*) from naxa_control_private.crm_activities x join naxa_control_private.crm_photo_staging s on s.activity_id=x.id where x.report_id=r.id)>=30 then raise exception 'CONTROL_PHOTO_LIMIT' using errcode='22023';end if;
 if a.latitude is null then update naxa_control_private.crm_activities set latitude=p_lat,longitude=p_lon where id=a.id;end if;
 insert into naxa_control_private.crm_field_proofs(activity_id,object_key,sha256) values(a.id,'crm-staging/'||a.id::text,h);
 insert into naxa_control_private.crm_photo_staging(activity_id,mime,content) values(a.id,p_mime,b);
 insert into naxa_control_private.action_log(actor,action_code,target,reason) values(auth.uid(),'crm.photo.upload',a.id,'Field proof registered');
 return true;
end $$;
create function naxa_control_private.crm_photo_read(p_activity uuid) returns jsonb
language plpgsql security definer set search_path=pg_catalog as $$
declare s naxa_control_private.crm_photo_staging%rowtype; h text;
begin
 if naxa_control_private.operator_role() is distinct from 'administrator' then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 select i.* into s from naxa_control_private.crm_photo_staging i join naxa_control_private.crm_activities a on a.id=i.activity_id join naxa_control_private.crm_reports r on r.id=a.report_id where i.activity_id=p_activity and r.status='submitted';
 if not found then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 select sha256 into h from naxa_control_private.crm_field_proofs where activity_id=p_activity;
 if h is distinct from encode(sha256(s.content),'hex') then raise exception 'CONTROL_PROOF_INTEGRITY' using errcode='42501';end if;
 insert into naxa_control_private.action_log(actor,action_code,target,reason) values(auth.uid(),'crm.photo.read',p_activity,'Submitted field proof opened');
 return jsonb_build_object('mime',s.mime,'base64',replace(encode(s.content,'base64'),chr(10),''),'sha256',h);
end $$;
-- Projection filled only by future verified product adapters; never by staff declarations.
create table naxa_control_private.crm_portfolio_projection(
 app_id uuid not null references famille_core.applications(id),
 canonical_account_id text not null check(length(canonical_account_id) between 1 and 160),
 owner_id uuid not null references naxa_control_private.operators(user_id),
 region_code text not null check(region_code in ('AD','CE','ES','EN','LT','NO','NW','OU','SU','SW')),
 territory text not null check(length(territory) between 1 and 100),
 customer_name text not null check(length(customer_name) between 2 and 160),
 phone text check(phone is null or phone ~ '^\+[1-9][0-9]{7,14}$'),
 trial_started_at timestamptz,
 first_paid_activation_at timestamptz,
 paid_until timestamptz,
 held boolean not null default false,
 source_as_of timestamptz not null,
 primary key(app_id,canonical_account_id),
 check(paid_until is null or first_paid_activation_at is not null),
 check(first_paid_activation_at is null or first_paid_activation_at<=source_as_of),
 check(trial_started_at is null or trial_started_at<=source_as_of)
);
alter table naxa_control_private.crm_portfolio_projection enable row level security;
revoke all on naxa_control_private.crm_portfolio_projection from public,anon,authenticated,service_role;
create index crm_portfolio_owner_idx on naxa_control_private.crm_portfolio_projection(owner_id,app_id);
-- Months measured in business timezone; never infer dormancy from a login.
-- 24h stale threshold is a candidate operational parameter, not a contractual tariff rule.
create function naxa_control_private.crm_lifecycle(p_trial timestamptz,p_first timestamptz,p_until timestamptz,p_held boolean,p_source timestamptz,p_now timestamptz) returns text
language sql stable set search_path=pg_catalog as $$
 select case
 when p_held then 'held'
 when p_source is null or p_source>p_now or p_source<p_now-interval '24 hours' then 'unknown'
 when p_first is null then case when p_trial is null then 'awaiting_access' when p_trial>p_now then 'unknown' when p_now<p_trial+interval '72 hours' then 'trial' else 'first_payment_due' end
 when p_first>p_now or p_until is null or p_until<p_first then 'unknown'
 when p_now<p_until then 'active'
 when p_now>=((p_until at time zone 'Africa/Douala')+interval '5 months') at time zone 'Africa/Douala' then 'inactive'
 when p_now>=((p_until at time zone 'Africa/Douala')+interval '3 months') at time zone 'Africa/Douala' then 'dormant'
 else 'expired' end
$$;
revoke all on function naxa_control_private.crm_lifecycle(timestamptz,timestamptz,timestamptz,boolean,timestamptz,timestamptz) from public,anon,authenticated,service_role;
create function naxa_control_private.crm_portfolio() returns jsonb
language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text:=naxa_control_private.operator_role();
begin
 if r is null or r not in ('administrator','commercial') then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 return coalesce((select jsonb_agg(to_jsonb(x) order by x.customer_name,x.canonical_account_id) from (
 select p.app_id,p.canonical_account_id,a.display_name as product,p.customer_name,p.phone,p.region_code,p.territory,p.trial_started_at,p.first_paid_activation_at,p.paid_until,p.source_as_of,
 naxa_control_private.crm_lifecycle(p.trial_started_at,p.first_paid_activation_at,p.paid_until,p.held,p.source_as_of,now()) as lifecycle
 from naxa_control_private.crm_portfolio_projection p join famille_core.applications a on a.id=p.app_id and a.status='active'
 where r='administrator' or (p.owner_id=auth.uid() and naxa_control_private.territory_allowed(p.app_id,p.region_code,p.territory))
 order by p.customer_name,p.canonical_account_id limit 200)x),'[]'::jsonb);
end $$;
create function public.naxa_control_crm_photo_upload(p_activity uuid,p_mime text,p_base64 text,p_lat numeric,p_lon numeric) returns boolean language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.crm_photo_upload(p_activity,p_mime,p_base64,p_lat,p_lon)$$;
create function public.naxa_control_crm_photo_read(p_activity uuid) returns jsonb language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.crm_photo_read(p_activity)$$;
create function public.naxa_control_crm_portfolio() returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select naxa_control_private.crm_portfolio()$$;
revoke all on function naxa_control_private.crm_photo_upload(uuid,text,text,numeric,numeric),naxa_control_private.crm_photo_read(uuid),naxa_control_private.crm_portfolio(),public.naxa_control_crm_photo_upload(uuid,text,text,numeric,numeric),public.naxa_control_crm_photo_read(uuid),public.naxa_control_crm_portfolio() from public,anon,authenticated,service_role;
grant execute on function naxa_control_private.crm_photo_upload(uuid,text,text,numeric,numeric),naxa_control_private.crm_photo_read(uuid),naxa_control_private.crm_portfolio(),public.naxa_control_crm_photo_upload(uuid,text,text,numeric,numeric),public.naxa_control_crm_photo_read(uuid),public.naxa_control_crm_portfolio() to authenticated;


-- B3-D/B7 candidate: persistent in-app inbox, no external delivery or product writes.

create table naxa_control_private.staff_notifications(
 id uuid primary key default gen_random_uuid(),
 recipient_id uuid not null references naxa_control_private.operators(user_id),
 recipient_role text not null check(recipient_role in ('administrator','commercial','support','finance','technical','brand_ambassador')),
 event_key text not null check(length(event_key) between 1 and 300),
 kind text not null check(kind in ('kyc_submitted','kyc_complement','kyc_validated','kyc_rejected','crm_followup')),
 subject_id uuid not null,
 occurred_at timestamptz not null,
 read_at timestamptz,
 unique(recipient_id,event_key)
);
alter table naxa_control_private.staff_notifications enable row level security;
revoke all on naxa_control_private.staff_notifications from public,anon,authenticated,service_role;
create index staff_notifications_recipient_idx on naxa_control_private.staff_notifications(recipient_id,occurred_at desc);
-- Transactional internal producer, invoked only on a KYC history INSERT.
create function naxa_control_private.kyc_notify() returns trigger
language plpgsql security definer set search_path=pg_catalog as $$
declare c naxa_control_private.kyc_cases%rowtype; k text;
begin
 k:=case new.to_status when 'submitted' then 'kyc_submitted' when 'complement' then 'kyc_complement' when 'validated' then 'kyc_validated' when 'rejected' then 'kyc_rejected' end;
 if k is null then return new;end if;
 select * into c from naxa_control_private.kyc_cases where id=new.case_id;
 if not found then return new;end if;
 insert into naxa_control_private.staff_notifications(recipient_id,recipient_role,event_key,kind,subject_id,occurred_at)
 select o.user_id,o.role_code,'kyc:'||new.id::text,k,c.id,new.created_at
 from naxa_control_private.operators o
 where naxa_control_private.operator_eligible(o.user_id)
 and ((k='kyc_submitted' and o.role_code='administrator') or
 (k<>'kyc_submitted' and o.user_id=c.owner_id and o.role_code in ('administrator','commercial','support')))
 on conflict(recipient_id,event_key) do nothing;
 return new;
end $$;
revoke all on function naxa_control_private.kyc_notify() from public,anon,authenticated,service_role;
create trigger control_kyc_notifications after insert on naxa_control_private.kyc_history for each row execute function naxa_control_private.kyc_notify();
-- Current permission and relevance rechecked when opening and reading. No PII in inbox payload.
create function naxa_control_private.notification_visible(n naxa_control_private.staff_notifications) returns boolean
language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text:=naxa_control_private.operator_role();
begin
 if r is null or n.recipient_id is distinct from auth.uid() or n.recipient_role<>r then return false;end if;
 if n.kind='crm_followup' then
 return r='commercial' and exists(select 1 from naxa_control_private.crm_activities a join naxa_control_private.crm_reports q on q.id=a.report_id
 where a.id=n.subject_id and q.author_id=auth.uid() and q.status='submitted' and a.followup_at<=now()
 and naxa_control_private.territory_allowed(a.app_id,a.region_code,a.territory));
 end if;
 return exists(select 1 from naxa_control_private.kyc_cases c
 where c.id=n.subject_id and naxa_control_private.kyc_scope(c.app_id,c.region_code,c.territory)
 and ((n.kind='kyc_submitted' and r='administrator' and c.status='submitted')
 or (n.kind='kyc_complement' and c.owner_id=auth.uid() and c.status='complement')
 or (n.kind='kyc_validated' and c.owner_id=auth.uid() and c.status='validated')
 or (n.kind='kyc_rejected' and c.owner_id=auth.uid() and c.status='rejected'))
 and n.event_key=(select 'kyc:'||h.id::text from naxa_control_private.kyc_history h where h.case_id=c.id and h.to_status=c.status order by h.id desc limit 1));
end $$;
revoke all on function naxa_control_private.notification_visible(naxa_control_private.staff_notifications) from public,anon,authenticated,service_role;
create function naxa_control_private.notifications_refresh() returns integer
language plpgsql security definer set search_path=pg_catalog as $$
declare r text:=naxa_control_private.operator_role(); n integer;
begin
 if r is null then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if r<>'commercial' or not coalesce((select p.optional_reminders from naxa_control_private.operator_preferences p where p.user_id=auth.uid()),true) then return 0;end if;
 insert into naxa_control_private.staff_notifications(recipient_id,recipient_role,event_key,kind,subject_id,occurred_at)
 select auth.uid(),r,'crm-followup:'||a.id::text,'crm_followup',a.id,a.followup_at
 from naxa_control_private.crm_activities a join naxa_control_private.crm_reports q on q.id=a.report_id
 where q.author_id=auth.uid() and q.status='submitted' and a.followup_at<=now()
 and naxa_control_private.territory_allowed(a.app_id,a.region_code,a.territory)
 and not exists(select 1 from naxa_control_private.staff_notifications z where z.recipient_id=auth.uid() and z.event_key='crm-followup:'||a.id::text)
 order by a.followup_at,a.id limit 200
 on conflict(recipient_id,event_key) do nothing;
 get diagnostics n=row_count;return n;
end $$;
create function naxa_control_private.notifications_list() returns jsonb
language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text:=naxa_control_private.operator_role(); result jsonb; unread bigint;
begin
 if r is null then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 select count(*) into unread from naxa_control_private.staff_notifications n where n.recipient_id=auth.uid() and n.read_at is null and naxa_control_private.notification_visible(n);
 select coalesce(jsonb_agg(to_jsonb(x) order by x.occurred_at desc,x.id),'[]'::jsonb) into result from (
 select n.id,n.kind,n.occurred_at,n.read_at from naxa_control_private.staff_notifications n
 where n.recipient_id=auth.uid() and naxa_control_private.notification_visible(n) order by n.occurred_at desc,n.id limit 200)x;
 return jsonb_build_object('unread',unread,'items',result);
end $$;
create function naxa_control_private.notification_read(p_id uuid) returns boolean
language plpgsql security definer set search_path=pg_catalog as $$
begin
 if naxa_control_private.operator_role() is null then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 update naxa_control_private.staff_notifications n set read_at=coalesce(n.read_at,now())
 where n.id=p_id and n.recipient_id=auth.uid() and naxa_control_private.notification_visible(n);
 if not found then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 return true;
end $$;
-- Exact submitted activity counts, never client/lead uniqueness or revenue.
create function naxa_control_private.crm_summary(p_from date,p_to date) returns jsonb
language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text:=naxa_control_private.operator_role(); d date:=(now() at time zone 'Africa/Douala')::date;
begin
 if r is null or r not in ('administrator','commercial') then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if p_from is null or p_to is null or p_from>p_to or p_to>d or p_to-p_from>92 then raise exception 'CONTROL_INVALID_PERIOD' using errcode='22023';end if;
 return coalesce((select jsonb_agg(to_jsonb(x) order by x.kind) from (
 select a.kind,count(*) as activity_count,count(distinct q.id) as report_count
 from naxa_control_private.crm_reports q join naxa_control_private.crm_activities a on a.report_id=q.id
 where q.status='submitted' and q.business_date between p_from and p_to
 and (r='administrator' or (q.author_id=auth.uid() and naxa_control_private.territory_allowed(a.app_id,a.region_code,a.territory)))
 group by a.kind)x),'[]'::jsonb);
end $$;
create function public.naxa_control_notifications_refresh() returns integer language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.notifications_refresh()$$;
create function public.naxa_control_notifications_list() returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select naxa_control_private.notifications_list()$$;
create function public.naxa_control_notification_read(p_id uuid) returns boolean language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.notification_read(p_id)$$;
create function public.naxa_control_crm_summary(p_from date,p_to date) returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select naxa_control_private.crm_summary(p_from,p_to)$$;
revoke all on function naxa_control_private.notifications_refresh(),naxa_control_private.notifications_list(),naxa_control_private.notification_read(uuid),naxa_control_private.crm_summary(date,date),public.naxa_control_notifications_refresh(),public.naxa_control_notifications_list(),public.naxa_control_notification_read(uuid),public.naxa_control_crm_summary(date,date) from public,anon,authenticated,service_role;
grant execute on function naxa_control_private.notifications_refresh(),naxa_control_private.notifications_list(),naxa_control_private.notification_read(uuid),naxa_control_private.crm_summary(date,date),public.naxa_control_notifications_refresh(),public.naxa_control_notifications_list(),public.naxa_control_notification_read(uuid),public.naxa_control_crm_summary(date,date) to authenticated;


DO $$ BEGIN IF (select count(*) from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='naxa_control_private' and c.relkind='r' and (c.relname like 'kyc_%' or c.relname like 'crm_%' or c.relname='staff_notifications'))<>11 THEN RAISE EXCEPTION 'unexpected table inventory'; END IF; IF EXISTS(select 1 from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='naxa_control_private' and c.relkind='r' and (c.relname like 'kyc_%' or c.relname like 'crm_%' or c.relname='staff_notifications') and (not c.relrowsecurity or has_table_privilege('anon',c.oid,'SELECT,INSERT,UPDATE,DELETE') or has_table_privilege('authenticated',c.oid,'SELECT,INSERT,UPDATE,DELETE'))) THEN RAISE EXCEPTION 'unsafe table privileges'; END IF; IF EXISTS(select 1 from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and (p.proname like 'naxa_control_kyc_%' or p.proname like 'naxa_control_crm_%' or p.proname like 'naxa_control_notification%') and (has_function_privilege('anon',p.oid,'EXECUTE') or p.prosecdef)) THEN RAISE EXCEPTION 'unsafe rpc privileges'; END IF; IF (select count(*) from naxa_control_private.kyc_policies)<>0 THEN RAISE EXCEPTION 'unexpected policies'; END IF; END $$;