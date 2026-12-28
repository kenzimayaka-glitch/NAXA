-- Services candidate. Isolated database only. No client-facing write privileges.
begin;
do $$begin
 if current_database() <> 'services_card_lab' or to_regclass('public.ns_accounts') is not null
 then raise exception 'disposable lab required'; end if;
end$$;
create schema card_qa;
revoke all on schema card_qa from public;
create table card_qa.credit (
 org uuid not null, site uuid not null, program uuid not null, holder uuid not null,
 kind text not null check(kind in ('sale','order')), source_id uuid not null,
 amount bigint not null check(amount>0), issued timestamptz not null default now(),
 actor uuid not null, consent_at timestamptz not null,
 primary key(org,site,program,kind,source_id)
);
create table card_qa.correction (
 org uuid not null, site uuid not null, program uuid not null, kind text not null, source_id uuid not null,
 reversal uuid not null, reason text not null check(reason in ('refund','return','void')),
 amount bigint not null check(amount>0), actor uuid not null, recorded timestamptz not null default now(),
 primary key(org,site,program,reversal),
 foreign key(org,site,program,kind,source_id) references card_qa.credit
);
-- Internal hook only. Inputs must be taken from the authoritative reversal, not a handset.
create function card_qa.reverse_credit(o uuid,s uuid,p uuid,k text,src uuid,r uuid,why text,x bigint,a uuid)
returns boolean language plpgsql security invoker set search_path=pg_catalog as $$
declare c card_qa.credit; prior card_qa.correction; remaining bigint;
begin
 select * into strict c from card_qa.credit where (org,site,program,kind,source_id)=(o,s,p,k,src) for update;
 select * into prior from card_qa.correction where (org,site,program,reversal)=(o,s,p,r);
 if found then
   if (prior.kind,prior.source_id,prior.actor,prior.amount,prior.reason) is distinct from (k,src,a,x,why)
   then raise exception 'replay mismatch' using errcode='22023'; end if;
   return false;
 end if;
 select c.amount-coalesce(sum(amount),0) into remaining from card_qa.correction
 where (org,site,program,kind,source_id)=(o,s,p,k,src);
 if x>remaining or x<=0 or (why='void' and x<>remaining)
 then raise exception 'amount' using errcode='22023'; end if;
 insert into card_qa.correction(org,site,program,kind,source_id,reversal,reason,amount,actor)
 values(o,s,p,k,src,r,why,x,a);
 return true;
end$$;
revoke all on function card_qa.reverse_credit(uuid,uuid,uuid,text,uuid,uuid,text,bigint,uuid) from public;
-- Resolve the program settings and redeemed count on the server at the same snapshot.
create function card_qa.balance(o uuid,s uuid,p uuid,h uuid,metric text,unit_xaf bigint,target bigint,days int,used bigint)
returns table(cumulative bigint, available bigint, review bigint)
language plpgsql stable security invoker set search_path=pg_catalog as $$
declare v bigint;
begin
 if metric not in ('points','spend','visits') or unit_xaf<=0 or target<=0 or days not between 0 and 365 or used<0
 then raise exception 'invalid policy'; end if;
 select case metric when 'points' then floor(coalesce(sum(net),0)/unit_xaf)
 when 'spend' then coalesce(sum(net),0) else count(*) filter(where net>0) end into v
 from (
   select c.amount-coalesce((select sum(t.amount)::bigint from card_qa.correction t
    where (t.org,t.site,t.program,t.kind,t.source_id)=(c.org,c.site,c.program,c.kind,c.source_id)),0) net
   from card_qa.credit c where (c.org,c.site,c.program,c.holder)=(o,s,p,h)
   and (days=0 or c.issued>=now()-days*interval '24 hours')
 ) ledger;
 return query select v,greatest(0,v/target-used),greatest(0,used-v/target);
end$$;
revoke all on function card_qa.balance(uuid,uuid,uuid,uuid,text,bigint,bigint,int,bigint) from public;
commit;
