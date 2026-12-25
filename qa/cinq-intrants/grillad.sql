do $lab$
declare
 org_id uuid:=gen_random_uuid(); point uuid:=gen_random_uuid(); other_site uuid:=gen_random_uuid();
 product uuid:=gen_random_uuid(); receiving uuid:=gen_random_uuid(); loss uuid:=gen_random_uuid();
 input_data jsonb:='{"supplier":"Atelier A","input_name":"Poisson","unit":"kg","quantity":2.500,"amount":3750,"receipt_reference":"LAB-1"}';
 cmd jsonb; a jsonb; b jsonb;
begin
 perform set_config('fixture.staff','manager',true);
 insert into famille_core.locations values(point,org_id),(other_site,org_id);
 -- Three sold and two reserved before accounting for further preparation.
 insert into grillad_private.items(id,org,site,name,family,price,prepared,sold,connect_reserved)
 values(product,org_id,point,'Braisé','Poisson',1900,5,3,2);
 a:=grillad_action(org_id,point,receiving,'record_purchase',input_data);
 b:=grillad_action(org_id,point,receiving,'record_purchase',input_data);
 if a is distinct from b or (a->>'unit_cost_estimate')::numeric is distinct from 1500
    or (select count(*) from grillad_private.purchases)<>1 then raise exception 'repeat receipt';end if;
 begin
  perform grillad_action(org_id,point,gen_random_uuid(),'record_purchase',input_data||'{"quantity":0.0001}');
  raise exception 'over-precision accepted';
 exception when invalid_parameter_value then if sqlerrm<>'GRILLAD_PURCHASE_INPUT' then raise;end if;end;
 cmd:=jsonb_build_object('item',product,'reason','Fiche de production','batch_units',6,
  'components','[{"label":"Poisson","amount":3750},{"label":"Charbon","amount":251}]'::jsonb);
 a:=grillad_action(org_id,point,gen_random_uuid(),'set_cost_composition',cmd);
 if a->>'new_cost' is distinct from '667' or a->>'batch_total' is distinct from '4001'
   or a->>'quality' is distinct from 'estimated' then raise exception 'rounding';end if;
 a:=grillad_action(org_id,point,gen_random_uuid(),'prepare',jsonb_build_object('item',product,'qty',6));
 if a->>'remaining' is distinct from '6' then raise exception 'available';end if;
 cmd:=jsonb_build_object('item',product,'delta',-2,'reason','Portions brûlées');
 a:=grillad_action(org_id,point,loss,'adjust_stock',cmd);
 if a->>'remaining' is distinct from '4' or grillad_action(org_id,point,loss,'adjust_stock',cmd) is distinct from a then raise exception 'loss replay';end if;
 begin
  perform grillad_action(org_id,point,loss,'adjust_stock',cmd||'{"delta":-1}');
  raise exception 'different replay';
 exception when invalid_parameter_value then if sqlerrm<>'GRILLAD_REPLAY_CONFLICT' then raise;end if;end;
 begin
  perform grillad_action(org_id,point,gen_random_uuid(),'adjust_stock',cmd||'{"delta":-5}');
  raise exception 'reserved portions consumed';
 exception when invalid_parameter_value then if sqlerrm<>'GRILLAD_STOCK' then raise;end if;end;
 begin
  perform grillad_action(org_id,other_site,gen_random_uuid(),'adjust_stock',cmd);
  raise exception 'cross site';
 exception when insufficient_privilege then if sqlerrm<>'GRILLAD_ITEM' then raise;end if;end;
 perform set_config('fixture.staff','seller',true);
 begin
  perform grillad_action(org_id,point,gen_random_uuid(),'adjust_stock',cmd);
  raise exception 'seller adjustment';
 exception when insufficient_privilege then if sqlerrm<>'GRILLAD_ROLE' then raise;end if;end;
 perform set_config('fixture.staff','manager',true);
 perform grillad_action(org_id,point,gen_random_uuid(),'cancel_purchase',jsonb_build_object('purchase',receiving,'reason','Doublon fournisseur'));
 if not exists(select 1 from grillad_private.purchases where id=receiving and cancelled_at is not null)
   or exists(select 1 from grillad_private.expenses)
   or (select count(*) from grillad_private.stock_adjustments)<>1
   or not exists(select 1 from grillad_private.items where id=product and adjustment_net=-2 and sold=3 and connect_reserved=2 and prepared=9 and cost=667)
 then raise exception 'balance mismatch';end if;
 raise notice 'GRILLAD_OK purchase 2.5 kg @1500 recorded once then voided, no expense, composition 4001/6 rounded 667, prepared 9 sold 3 reserved 2 free 4 loss 2';
end $lab$;
