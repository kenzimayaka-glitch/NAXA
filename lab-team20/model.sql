-- Independent decision model, ephemeral and entirely fictional.
begin;
create temporary table grants_demo (who int, org int, product int, site int, active boolean, starts int, ends int, audited boolean, writable boolean);
insert into grants_demo values (1,10,20,30,true,5,15,true,true);
create function pg_temp.permitted(a int,b int,c int,d int,t int) returns boolean language sql as $$
 select exists(select from grants_demo where (who,org,product,site)=(a,b,c,d)
   and active and audited and writable and starts<=t and ends>t)
$$;
do $$
begin
 if not pg_temp.permitted(1,10,20,30,5) or not pg_temp.permitted(1,10,20,30,14) then raise exception 'interval'; end if;
 if exists(select from (values(2,10,20,30,8),(1,11,20,30,8),(1,10,21,30,8),
 (1,10,20,31,8),(1,10,20,30,4),(1,10,20,30,15),(1,10,20,30,null)) r(a,b,c,d,t)
 where pg_temp.permitted(a,b,c,d,t)) then raise exception 'boundary'; end if;
 update grants_demo set audited=false;
 if pg_temp.permitted(1,10,20,30,9) then raise exception 'no audit'; end if;
 update grants_demo set audited=true,writable=false;
 if pg_temp.permitted(1,10,20,30,9) then raise exception 'read only'; end if;
 update grants_demo set writable=true,active=false;
 if pg_temp.permitted(1,10,20,30,9) then raise exception 'revoked'; end if;
 raise notice '12 synthetic decisions passed';
end $$;
rollback;
