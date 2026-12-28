-- Only the isolated contract fixture. These projections are not the hosted schema.
begin;
do $$begin if current_database()<>'services_card_lab' or to_regclass('public.ns_accounts') is not null then raise exception 'lab only';end if;end$$;
create table card_qa.invite(
 token uuid primary key default gen_random_uuid(),org uuid not null,site uuid not null,
 program uuid not null,brand text not null,location text not null,label text not null,
 metric text not null check(metric in ('points','spend','visits')),
 unit_xaf bigint not null check(unit_xaf>0),target bigint not null check(target>0),days int not null check(days between 0 and 365),
 revision bigint not null,benefit text not null,active boolean not null default true,
 unique(org,site,program)
);
create table card_qa.pass(
 id uuid primary key default gen_random_uuid(), invite uuid not null references card_qa.invite,
 owner_hash text not null, revision bigint not null,joined timestamptz not null default now(),
 revoked timestamptz,unique(invite,owner_hash)
);
create table card_qa.choice(
 seq bigint generated always as identity primary key, holder uuid not null references card_qa.pass,
 revision bigint not null,channel text not null check(channel in ('member','card')),
 granted boolean not null,recorded timestamptz not null default now());
create table card_qa.use_log(
 id uuid primary key,holder uuid not null references card_qa.pass,actor uuid not null,
 cycle bigint not null check(cycle>0),used timestamptz not null default now(),unique(holder,cycle)
);
alter table card_qa.invite enable row level security;
alter table card_qa.pass enable row level security;
alter table card_qa.choice enable row level security;
alter table card_qa.use_log enable row level security;
revoke all on all tables in schema card_qa from public;
commit;
