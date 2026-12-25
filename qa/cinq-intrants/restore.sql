do $lab$
declare
 o uuid:=(select org_id from zp_members); a uuid:=gen_random_uuid(); b uuid:=gen_random_uuid();
 ingredient_a uuid:=gen_random_uuid(); ingredient_b uuid:=gen_random_uuid();
 product uuid:=gen_random_uuid(); pack_a jsonb; pack_b jsonb; preview jsonb; outcome jsonb;
begin
 insert into zp_site_modes values(o,a),(o,b);
 insert into zp_ingredients values(ingredient_a,o,a,'Point A'),(ingredient_b,o,b,'Point B');
 insert into zp_menu_items values(product,o,a,true,4,null);
 insert into zp_prepared_transfers values(gen_random_uuid(),o,a,b);
 pack_a:=zp_business_backup('owner-local',a,'snapshot','{}');
 pack_b:=zp_business_backup('owner-local',b,'snapshot','{}');
 if (select count(*) from zipple_backup_private.catalog())<>101
   or (pack_a->>'records_text')::jsonb#>>'{zp_ingredients,0,id}' is distinct from ingredient_a::text
   or (pack_b->>'records_text')::jsonb#>>'{zp_ingredients,0,id}' is distinct from ingredient_b::text
   or jsonb_array_length((pack_a->>'records_text')::jsonb->'zp_ingredients')<>1
   or jsonb_array_length((pack_b->>'records_text')::jsonb->'zp_ingredients')<>1
   or jsonb_array_length((pack_a->>'records_text')::jsonb->'zp_prepared_transfers')<>1
   or jsonb_array_length((pack_b->>'records_text')::jsonb->'zp_prepared_transfers')<>1
 then raise exception 'site separation';end if;
 pack_a:=pack_a||'{"confirmed":true}';pack_b:=pack_b||'{"confirmed":true}';
 begin
  perform zp_business_backup('owner-local',b,'restore',pack_a);
  raise exception 'wrong site allowed';
 exception when raise_exception then if sqlerrm<>'DENIED' then raise;end if;end;
 begin
  perform zp_business_backup('owner-local',a,'restore',pack_a||'{"records_text":"{}"}');
  raise exception 'tampered backup';
 exception when raise_exception then if sqlerrm<>'DOCUMENT_INTEGRITY' then raise;end if;end;
 delete from zp_ingredients where id in (ingredient_a,ingredient_b);
 preview:=zp_business_backup('owner-local',a,'preview',pack_a);
 if preview->>'missing' is distinct from '1' or preview->>'restored' is distinct from '0' or exists(select 1 from zp_ingredients)
 then raise exception 'preview mutated';end if;
 outcome:=zp_business_backup('owner-local',a,'restore',pack_a);
 if outcome->>'restored' is distinct from '1' or outcome->>'notifications_replayed' is distinct from 'false'
   or exists(select 1 from zp_ingredients where site_id=b) or not exists(select 1 from zp_ingredients where id=ingredient_a and site_id=a)
 then raise exception 'restored wrong site';end if;
 if zp_business_backup('owner-local',a,'restore',pack_a)->>'restored' is distinct from '0'
 then raise exception 'duplicate restoration';end if;
 outcome:=zp_business_backup('owner-local',b,'restore',pack_b);
 if outcome->>'restored' is distinct from '1' or not exists(select 1 from zp_ingredients where id=ingredient_b and label='Point B' and site_id=b)
   or (select count(*) from zp_business_backup_restorations)<>2 then raise exception 'second site';end if;
 update zp_menu_items set available_qty=3 where id=product;
 outcome:=zp_business_backup('owner-local',a,'restore',pack_a);
 if outcome->>'reason' is distinct from 'newer_or_changed_data' or (select available_qty from zp_menu_items)<>3
 then raise exception 'newer stock overwritten';end if;
 delete from zp_menu_items where id=product;
 delete from zp_ingredients where id=ingredient_a;
 outcome:=zp_business_backup('owner-local',a,'restore',pack_a);
 if outcome->>'reason' is distinct from 'operational_reconciliation_required' or exists(select 1 from zp_ingredients where id=ingredient_a)
  or (select count(*) from zp_business_backup_restorations)<>2 then raise exception 'partial operational restore';end if;
 raise notice 'RESTORE_OK 101 catalog scopes, 2 site snapshots, 2 ingredient rows recovered, replay 0, wrong site/tamper/newer data/missing operational stock blocked';
end $lab$;
