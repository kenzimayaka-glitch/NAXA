begin;
do $$
declare
 o uuid:=gen_random_uuid(); s uuid:=gen_random_uuid(); p uuid:=gen_random_uuid();
 h uuid:=gen_random_uuid(); a uuid:=gen_random_uuid(); src uuid:=gen_random_uuid();
 r uuid:=gen_random_uuid(); v record;
begin
 insert into card_qa.credit values(o,s,p,h,'sale',src,1100,now(),a,now());
 begin
  insert into card_qa.credit values(o,s,p,gen_random_uuid(),'sale',src,1100,now(),a,now());
  raise exception 'second card';
 exception when unique_violation then null; end;
 select * into v from card_qa.balance(o,s,p,h,'points',1000,1,0,0);
 assert v.cumulative=1 and v.available=1;
 assert card_qa.reverse_credit(o,s,p,'sale',src,r,'refund',101,a);
 assert not card_qa.reverse_credit(o,s,p,'sale',src,r,'refund',101,a);
 begin
  perform card_qa.reverse_credit(o,s,p,'sale',src,r,'refund',102,a);
  raise exception 'mutated replay';
 exception when invalid_parameter_value then null; end;
 select * into v from card_qa.balance(o,s,p,h,'points',1000,1,0,1);
 assert v.cumulative=0 and v.review=1 and v.available=0;
 select * into v from card_qa.balance(o,s,p,h,'spend',1,100,0,0);
 assert v.cumulative=999 and v.available=9;
 select * into v from card_qa.balance(o,s,p,h,'visits',1,1,45,0);
 assert v.cumulative=1;
 begin
  perform card_qa.reverse_credit(o,s,p,'sale',src,gen_random_uuid(),'return',1000,a);
  raise exception 'over-refund';
 exception when invalid_parameter_value then null; end;
 begin
  perform card_qa.reverse_credit(o,gen_random_uuid(),p,'sale',src,r,'refund',101,a);
  raise exception 'scope';
 exception when no_data_found then null; end;
 begin
  perform card_qa.reverse_credit(o,s,p,'sale',src,gen_random_uuid(),'void',999,a);
  raise exception 'synthetic rollback';
 exception when raise_exception then
  if SQLERRM<>'synthetic rollback' then raise; end if;
 end;
 assert (select count(*) from card_qa.correction)=1;
 assert card_qa.reverse_credit(o,s,p,'sale',src,gen_random_uuid(),'return',999,a);
 select * into v from card_qa.balance(o,s,p,h,'visits',1,1,45,0);
 assert v.cumulative=0;
 insert into card_qa.credit values(o,s,p,h,'order',src,600,now()-interval '46 days',a,now());
 select * into v from card_qa.balance(o,s,p,h,'visits',1,1,45,0);
 assert v.cumulative=0;
 assert card_qa.reverse_credit(o,s,p,'order',src,gen_random_uuid(),'void',600,a);
 assert (select count(*) from card_qa.correction)=3;
end$$;
rollback;
select 'PASS CARD REVERSALS';
