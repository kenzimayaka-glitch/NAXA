BEGIN;
SET LOCAL lock_timeout='2s'; SET LOCAL statement_timeout='30s';
DO $guard$ BEGIN IF EXISTS(SELECT 1 FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname='naxa_control_private' AND c.relname LIKE 'collection_%' AND c.relkind='r') THEN RAISE EXCEPTION 'COLLECTION_ALREADY_EXISTS'; END IF; END $guard$;
-- Candidate only: private, versioned configuration ledger, not a payment ledger.
-- No RPC/API grants: native authorization and projection adapters must be qualified first.

create table naxa_control_private.collection_receiver_versions (
 id uuid primary key default gen_random_uuid(),
 purpose text not null check(purpose in ('subscription','rent')),
 receiver_id uuid not null,
 provider text not null check(provider in ('orange_money','mtn_momo')),
 version integer not null check(version>0),
 mode text not null check(mode in ('merchant','wallet')),
 beneficiary text not null check(length(btrim(beneficiary)) between 1 and 150),
 phone text not null check(phone ~ '^6[0-9]{8}$'),
 merchant_code text,
 created_by uuid not null,
 created_at timestamptz not null default now(),
 check((mode='merchant' and merchant_code is not null and merchant_code ~ '^[0-9]{6}$') or (mode='wallet' and merchant_code is null)),
 unique(purpose,receiver_id,provider,version),
 unique(id,purpose,receiver_id,provider)
);
create table naxa_control_private.collection_receiver_events (
 id bigint generated always as identity primary key,
 version_id uuid not null references naxa_control_private.collection_receiver_versions(id) on delete restrict,
 action text not null check(action in ('verified','activated','disabled','rejected')),
 actor_id uuid not null,
 evidence_reference text not null check(length(btrim(evidence_reference)) between 1 and 250),
 occurred_at timestamptz not null default now()
);
create table naxa_control_private.collection_receiver_active (
 purpose text not null,
 receiver_id uuid not null,
 provider text not null,
 version_id uuid not null,
 primary key(purpose,receiver_id,provider),
 foreign key(version_id,purpose,receiver_id,provider) references naxa_control_private.collection_receiver_versions(id,purpose,receiver_id,provider) on delete restrict
);
alter table naxa_control_private.collection_receiver_versions enable row level security;
alter table naxa_control_private.collection_receiver_versions force row level security;
alter table naxa_control_private.collection_receiver_events enable row level security;
alter table naxa_control_private.collection_receiver_events force row level security;
alter table naxa_control_private.collection_receiver_active enable row level security;
alter table naxa_control_private.collection_receiver_active force row level security;
revoke all on naxa_control_private.collection_receiver_versions,naxa_control_private.collection_receiver_events,naxa_control_private.collection_receiver_active from public,anon,authenticated,service_role;
revoke all on sequence naxa_control_private.collection_receiver_events_id_seq from public,anon,authenticated,service_role;
create function naxa_control_private.collection_history_immutable() returns trigger language plpgsql set search_path=pg_catalog as $$
begin raise exception 'COLLECTION_HISTORY_IMMUTABLE'; end $$;
revoke all on function naxa_control_private.collection_history_immutable() from public,anon,authenticated,service_role;
create trigger collection_versions_immutable before update or delete on naxa_control_private.collection_receiver_versions for each row execute function naxa_control_private.collection_history_immutable();
create trigger collection_events_immutable before update or delete on naxa_control_private.collection_receiver_events for each row execute function naxa_control_private.collection_history_immutable();
create function naxa_control_private.collection_active_guard() returns trigger language plpgsql set search_path=pg_catalog as $$
begin
 perform 1 from naxa_control_private.collection_receiver_versions where id=new.version_id for update;
 if not exists(select 1 from naxa_control_private.collection_receiver_events e where e.version_id=new.version_id and e.action='verified')
 or exists(select 1 from naxa_control_private.collection_receiver_events e where e.version_id=new.version_id and e.action in ('disabled','rejected')) then
 raise exception 'COLLECTION_VERSION_NOT_ELIGIBLE';
 end if;
 return new;
end $$;
revoke all on function naxa_control_private.collection_active_guard() from public,anon,authenticated,service_role;
create trigger collection_active_guard before insert or update on naxa_control_private.collection_receiver_active for each row execute function naxa_control_private.collection_active_guard();
create function naxa_control_private.collection_event_guard() returns trigger language plpgsql set search_path=pg_catalog as $$
begin
 perform 1 from naxa_control_private.collection_receiver_versions where id=new.version_id for update;
 if new.action in ('disabled','rejected') and exists(select 1 from naxa_control_private.collection_receiver_active a where a.version_id=new.version_id) then
 raise exception 'COLLECTION_REMOVE_ACTIVE_POINTER_FIRST';
 end if;
 if new.action='activated' and not exists(select 1 from naxa_control_private.collection_receiver_active a where a.version_id=new.version_id) then
 raise exception 'COLLECTION_ACTIVE_POINTER_REQUIRED';
 end if;
 return new;
end $$;
revoke all on function naxa_control_private.collection_event_guard() from public,anon,authenticated,service_role;
create trigger collection_event_guard before insert on naxa_control_private.collection_receiver_events for each row execute function naxa_control_private.collection_event_guard();


-- Private candidate. No API grants and no native payment writes in this migration.
-- Only a separately authenticated independent-credit verifier may eventually write evidence.

create table naxa_control_private.collection_credit_evidence (
 id uuid primary key default gen_random_uuid(),
 provider text not null check(provider in ('orange_money','mtn_momo')),
 reference text not null check(reference ~ '^[A-Z0-9]{6,120}$'),
 destination_version uuid not null references naxa_control_private.collection_receiver_versions(id),
 payer_phone text not null check(payer_phone ~ '^6[0-9]{8}$'),
 amount_fcfa bigint not null check(amount_fcfa>0),
 currency text not null default 'XAF' check(currency='XAF'),
 occurred_at timestamptz not null,
 verified_at timestamptz not null,
 source text not null check(source in ('operator_statement','operator_portal','merchant_ledger')),
 source_reference text not null check(length(btrim(source_reference)) between 8 and 250),
 verified_by uuid not null,
 check(occurred_at<=verified_at),
 unique(provider,reference)
);
create table naxa_control_private.collection_native_intent (
 id uuid primary key default gen_random_uuid(),
 product text not null check(product in ('zipple','loyable','grillad','bootik','naxa-services')),
 purpose text not null check(purpose in ('subscription','rent')),
 native_id uuid not null,
 destination_version uuid not null references naxa_control_private.collection_receiver_versions(id),
 receiver_id uuid not null,
 payer_phone text not null check(payer_phone ~ '^6[0-9]{8}$'),
 reference text not null check(reference ~ '^[A-Z0-9]{6,120}$'),
 amount_fcfa bigint not null check(amount_fcfa>0),
 created_at timestamptz not null,
 expires_at timestamptz not null,
 check(expires_at>created_at),
 check(purpose<>'rent' or product='loyable'),
 unique(product,purpose,native_id)
);
create table naxa_control_private.collection_credit_claim (
 evidence_id uuid primary key references naxa_control_private.collection_credit_evidence(id),
 intent_id uuid not null unique references naxa_control_private.collection_native_intent(id),
 claimed_at timestamptz not null default now()
);
create table naxa_control_private.collection_application_queue (
 evidence_id uuid primary key references naxa_control_private.collection_credit_claim(evidence_id),
 state text not null default 'pending' check(state in ('pending','applied')),
 native_event_id text,
 applied_at timestamptz,
 check((state='pending' and native_event_id is null and applied_at is null) or (state='applied' and length(btrim(native_event_id))>0 and native_event_id is not null and applied_at is not null)),
 unique(native_event_id)
);
alter table naxa_control_private.collection_credit_evidence enable row level security;
alter table naxa_control_private.collection_credit_evidence force row level security;
alter table naxa_control_private.collection_native_intent enable row level security;
alter table naxa_control_private.collection_native_intent force row level security;
alter table naxa_control_private.collection_credit_claim enable row level security;
alter table naxa_control_private.collection_credit_claim force row level security;
alter table naxa_control_private.collection_application_queue enable row level security;
alter table naxa_control_private.collection_application_queue force row level security;
revoke all on naxa_control_private.collection_credit_evidence,naxa_control_private.collection_native_intent,naxa_control_private.collection_credit_claim,naxa_control_private.collection_application_queue from public,anon,authenticated,service_role;
create trigger collection_evidence_immutable before update or delete on naxa_control_private.collection_credit_evidence for each row execute function naxa_control_private.collection_history_immutable();
create trigger collection_intent_immutable before update or delete on naxa_control_private.collection_native_intent for each row execute function naxa_control_private.collection_history_immutable();
create trigger collection_claim_immutable before update or delete on naxa_control_private.collection_credit_claim for each row execute function naxa_control_private.collection_history_immutable();
create function naxa_control_private.collection_claim_credit(p_intent uuid,p_evidence uuid) returns uuid
language plpgsql set search_path=pg_catalog as $$
declare i naxa_control_private.collection_native_intent%rowtype;
 e naxa_control_private.collection_credit_evidence%rowtype;
 d naxa_control_private.collection_receiver_versions%rowtype;
 existing uuid;
begin
 select * into e from naxa_control_private.collection_credit_evidence where id=p_evidence for update;
 if not found then raise exception 'CREDIT_UNAVAILABLE' using errcode='22023';end if;
 select * into i from naxa_control_private.collection_native_intent where id=p_intent for update;
 if not found then raise exception 'INTENT_UNAVAILABLE' using errcode='22023';end if;
 select * into strict d from naxa_control_private.collection_receiver_versions where id=i.destination_version;
 if e.destination_version<>i.destination_version or d.receiver_id<>i.receiver_id or d.purpose<>i.purpose or e.provider<>d.provider or e.reference<>i.reference or e.amount_fcfa<>i.amount_fcfa or e.payer_phone<>i.payer_phone or e.occurred_at<i.created_at or e.occurred_at>i.expires_at or e.verified_at>clock_timestamp() then
 raise exception 'CREDIT_MISMATCH' using errcode='22023';end if;
 -- Evidence and destination must have been verified before transfer.
 if not exists(select 1 from naxa_control_private.collection_receiver_events x where x.version_id=d.id and x.action='verified' and x.occurred_at<=i.created_at) then
 raise exception 'DESTINATION_NOT_VERIFIED' using errcode='22023';end if;
 select intent_id into existing from naxa_control_private.collection_credit_claim where evidence_id=e.id;
 if existing is not null then
 if existing<>i.id then raise exception 'CREDIT_ALREADY_CLAIMED' using errcode='23505';end if;
 return e.id;
 end if;
 if exists(select 1 from naxa_control_private.collection_native_intent other where other.id<>i.id and other.destination_version=e.destination_version and other.receiver_id=i.receiver_id and other.purpose=i.purpose and other.reference=e.reference and other.payer_phone=e.payer_phone and other.amount_fcfa=e.amount_fcfa and e.occurred_at between other.created_at and other.expires_at) then
 raise exception 'CREDIT_AMBIGUOUS' using errcode='22023';end if;
 insert into naxa_control_private.collection_credit_claim(evidence_id,intent_id) values(e.id,i.id);
 insert into naxa_control_private.collection_application_queue(evidence_id) values(e.id);
 return e.id;
end $$;
revoke all on function naxa_control_private.collection_claim_credit(uuid,uuid) from public,anon,authenticated,service_role;


DO $verify$ BEGIN
IF (SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname='naxa_control_private' AND c.relkind='r' AND c.relname LIKE 'collection_%')<>7 THEN RAISE EXCEPTION 'COLLECTION_TABLE_COUNT';END IF;
IF EXISTS(SELECT 1 FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace CROSS JOIN (VALUES('anon'),('authenticated'),('service_role')) v(role_name) WHERE n.nspname='naxa_control_private' AND c.relkind='r' AND c.relname LIKE 'collection_%' AND (NOT c.relrowsecurity OR NOT c.relforcerowsecurity OR has_table_privilege(v.role_name,c.oid,'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER'))) THEN RAISE EXCEPTION 'COLLECTION_UNSAFE_GRANTS';END IF;
IF EXISTS(SELECT 1 FROM pg_proc p JOIN pg_namespace n ON n.oid=p.pronamespace CROSS JOIN (VALUES('anon'),('authenticated'),('service_role')) v(role_name) WHERE n.nspname='naxa_control_private' AND p.proname LIKE 'collection_%' AND has_function_privilege(v.role_name,p.oid,'EXECUTE')) THEN RAISE EXCEPTION 'COLLECTION_UNSAFE_FUNCTION';END IF;
END $verify$;
COMMIT;