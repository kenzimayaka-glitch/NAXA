-- Ephemeral schema with fictitious records only. No production migrations or roles.
create table registry (v int primary key, app text not null check(app='org.example.isolation'),
 label text not null, issuer text not null, artifact text unique not null, receipt text unique not null, dead bool not null default false);
create table checks (id int primary key check(id=1), gate_a text, gate_b text, trust bool, minimum int not null);
insert into checks values(1,null,null,true,1);
create table grants_lab (sid int primary key, last_v int not null references registry, active bool not null, remembered bool not null);
create table used_versions(sid int references grants_lab, v int references registry, primary key(sid,v));
create table pending(ticket int primary key, sid int, v int, operation text, consumed bool not null default false);
create function allowed(ver int,pkg text,lab text,cert text,digest text,mode text) returns bool language sql as $$
 select exists(select 1 from registry r cross join checks c where c.id=1 and c.trust is true
 and r.v=ver and not r.dead and ver>=c.minimum and r.app=pkg and r.label=lab
 and r.issuer=cert and r.artifact=digest and mode in ('enrol','known','resume','action')
 and (ver in (10,11,12,13,14) or (ver=19 and c.gate_a=r.receipt and c.gate_b=r.receipt)))
$$;
create function finish_once(t int, target int, presented int, operation_name text, auth bool, proof bool)
returns bool language plpgsql as $$
declare item registry; context pending; session_row grants_lab;
begin
 -- The same row lock serializes final use and withdrawal in this isolated model.
 perform 1 from checks where id=1 for update;
 update pending set consumed=true where ticket=t and not consumed returning * into context;
 if not found or context.sid is distinct from target or context.v is distinct from presented
    or context.operation is distinct from operation_name or auth is not true or proof is not true then return false; end if;
 select * into item from registry where v=presented;
 if not found or not allowed(item.v,item.app,item.label,item.issuer,item.artifact,operation_name) then return false; end if;
 select * into session_row from grants_lab where sid=target;
 if operation_name='resume' then
    if not found or not session_row.active or not session_row.remembered or exists(
      select from used_versions link join registry r using(v) where link.sid=target and r.dead)
    then return false; end if;
    update grants_lab set last_v=presented where sid=target;
 elsif operation_name in ('enrol','known') and not found then
    insert into grants_lab values(target,presented,true,true);
 else return false; end if;
 insert into used_versions values(target,presented) on conflict do nothing;
 return true;
end $$;
create function can_read(who int) returns bool language sql as $$
 select exists(select 1 from grants_lab s join registry r on r.v=s.last_v where s.sid=who
 and s.active and allowed(r.v,r.app,r.label,r.issuer,r.artifact,'action')
 and not exists(select from used_versions l join registry v on l.v=v.v where l.sid=who and v.dead))
$$;
create function withdraw(key_digest text,cert text,approval text) returns bool language plpgsql as $$
begin
 perform 1 from checks where id=1 for update;
 update registry set dead=true where v=19 and artifact=key_digest and issuer=cert and receipt=approval and not dead;
 if not found then return false; end if;
 update grants_lab set active=false,remembered=false where sid in (select sid from used_versions where v=19);
 update pending set consumed=true where v=19 or sid in (select sid from used_versions where v=19);
 update checks set gate_a=null,gate_b=null where id=1;
 return true;
end $$;
