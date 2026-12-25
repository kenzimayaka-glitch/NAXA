do $lab$
declare
 o uuid:=(select org_id from zp_members); s uuid:=gen_random_uuid(); other_site uuid:=gen_random_uuid();
 ingredient uuid:=gen_random_uuid(); product uuid:=gen_random_uuid(); l uuid; counted uuid; batch uuid; written_off uuid;
 delivery_event uuid:=gen_random_uuid(); audit_event uuid:=gen_random_uuid(); work_event uuid:=gen_random_uuid(); loss_event uuid:=gen_random_uuid();
 receipt jsonb; valid_until date:=current_date+7; cost_sum bigint;
begin
 insert into zp_site_modes values(o,s),(o,other_site);
 insert into zp_ingredients values(ingredient,o,s,'Poisson');
 insert into zp_menu_items values(product,o,s,true,0,null);
 insert into zp_recipe_versions values(gen_random_uuid(),o,s,product,1);
 insert into zp_recipe_components values(o,s,product,ingredient,500);
 l:=zp_receive_lot('owner-local',s,ingredient,delivery_event,'A-1','Fournisseur A',2500,1001,valid_until);
 if l is null or zp_receive_lot('owner-local',s,ingredient,delivery_event,'A-1','Fournisseur A',2500,1001,valid_until) is distinct from l then raise exception 'receipt replay';end if;
 begin
  perform zp_count_lot('owner-local',other_site,l,gen_random_uuid(),2500,2250,'Autre point');
  raise exception 'cross-site count';
 exception when raise_exception then if sqlerrm<>'DENIED' then raise;end if;end;
 counted:=zp_count_lot('owner-local',s,l,audit_event,2500,2250,'Écart de pesée');
 if counted is null or zp_count_lot('owner-local',s,l,audit_event,2500,2250,'Écart de pesée') is distinct from counted
   or not exists(select 1 from zp_inventory_counts where id=counted and loss_cost=100) then raise exception 'inventory loss';end if;
 begin
  perform zp_count_lot('owner-local',s,l,gen_random_uuid(),2500,2000,'Ancien relevé');
  raise exception 'stale count';
 exception when raise_exception then if sqlerrm<>'STALE_INVENTORY_COUNT' then raise;end if;end;
 begin
  perform zp_produce('owner-local',s,product,gen_random_uuid(),5);
  raise exception 'overproduced';
 exception when raise_exception then if sqlerrm<>'INGREDIENT_SHORTAGE' then raise;end if;end;
 if exists(select 1 from zp_production_consumption) or exists(select 1 from zp_production_batches)
  or not exists(select 1 from zp_ingredient_lots where id=l and remaining_milli=2250 and remaining_cost=901)
 then raise exception 'partial write after shortage';end if;
 receipt:=zp_produce('owner-local',s,product,work_event,3);
 batch:=(receipt->>'id')::uuid;
 if batch is null or receipt->>'cost_xaf' is distinct from '600'
   or zp_produce('owner-local',s,product,work_event,3) is distinct from receipt
   or not exists(select 1 from zp_menu_items where available_qty=3)
 then raise exception 'batch cost';end if;
 begin
  perform zp_expired_preparation_discard('owner-local',s,batch,gen_random_uuid(),'Trop tôt');
  raise exception 'live batch discarded';
 exception when raise_exception then if sqlerrm<>'EXPIRED_PREPARATION_REVIEW' then raise;end if;end;
 -- Force only the expiry date, then use the real write-off and replay paths.
 update zp_production_batches set expires_at=now()-interval '10 minutes' where id=batch;
 written_off:=zp_expired_preparation_discard('owner-local',s,batch,loss_event,'Lot arrivé à échéance');
 if written_off is null or zp_expired_preparation_discard('owner-local',s,batch,loss_event,'Lot arrivé à échéance') is distinct from written_off
  or not exists(select 1 from zp_expired_preparation_losses where servings=3 and loss_cost=600)
  or not exists(select 1 from zp_production_batches where remaining_servings=0 and remaining_cost_xaf=0)
  or not exists(select 1 from zp_menu_items where available_qty=0)
  or not exists(select 1 from zp_ingredient_lots where id=l and remaining_milli=750 and remaining_cost=301)
  or (select sum(qty_milli) from zp_production_consumption) is distinct from 1500
 then raise exception 'expiry mismatch';end if;
 cost_sum:=(select sum(loss_cost) from zp_inventory_counts)+(select sum(loss_cost) from zp_expired_preparation_losses)
   +(select sum(remaining_cost) from zp_ingredient_lots);
 if cost_sum is distinct from 1001 then raise exception 'inventory conservation';end if;
 raise notice 'ZIPPLE_OK 2500=250+1500+750 milli; cost 1001=100 count loss+600 expired+301 remaining, shortage rolled back, no duplicate';
end $lab$;
