import {readFileSync} from 'node:fs';
import assert from 'node:assert/strict';

// Read only allowlisted business function definitions. The archived scripts,
// migrations, grants, historical data, triggers and deployment guards are never run.
const reference=name=>readFileSync('integration/historique-valide/FAMILLE-NAXA/'+name+'.sql','utf8');
const source=reference('20261203085412_zipple_business_filiere_initiale');
const menu=reference('20261207002205_zipple_b2_006_guest_menu_active_filter');
function definition(name,code=source){
 const lines=code.split('\n'),marker='function public.'+name+'(';
 const start=lines.findLastIndex(l=>(l.startsWith('create '+marker)||l.startsWith('create or replace '+marker)));
 assert.ok(start>=0,name);
 const end=lines.findIndex((l,n)=>n>=start&&l.includes('$$;'));
 assert.ok(end>=start,name);
 const sql=lines.slice(start,end+1).join('\n');
 assert.ok(sql.endsWith('$$;')&&sql.split('$$').length===3&&sql.includes('security invoker'),name);
 return sql;
}
export function zippleLab({org,site,actor,item,guestHash,accessHash,session,table}){
 const sql=`
 create table zp_members(id uuid,org_id uuid,role_code text);
 create table zp_organizations(id uuid,active boolean);
 create table zp_sites(id uuid,name text,active boolean);
 create table zp_site_modes(site_id uuid,org_id uuid,space text);
 create table zp_guest_sessions(id uuid,org_id uuid,site_id uuid,table_session_id uuid,token_hash text,expires_at timestamptz);
 create table zp_tables(id uuid,label text,kind text);
 create table zp_table_sessions(id uuid,org_id uuid,site_id uuid,table_id uuid,closed_at timestamptz);
 create table zp_menu_items(id uuid primary key,org_id uuid,site_id uuid,name text,price_xaf int,low_threshold int,
   available_qty int check(available_qty>=0),sale_limit int,sale_limit_epoch uuid default gen_random_uuid(),
   kind text,post text,active boolean,available_channels text[],available_from time,available_until time,
   category text,subcategory text,description text,variant text,sale_unit text,prep_minutes int);
 create table zp_category_controls(site_id uuid,category text,active boolean);
 create table zp_production_batches(item_id uuid,remaining_servings int,expires_at timestamptz);
 create table zp_direct_sale_rules(item_id uuid,ingredient_id uuid,qty_milli bigint);
 create table zp_ingredient_lots(ingredient_id uuid,remaining_milli bigint,expires_on date,usable_until timestamptz);
 create table zp_price_rules(item_id uuid,channel text,price_xaf int,starts_at timestamptz,ends_at timestamptz);
 create table zp_formula_components(formula_id uuid,component_id uuid,qty int);
 create table zp_formula_groups(id uuid,formula_id uuid,required boolean,name text,qty int);
 create table zp_formula_options(group_id uuid,component_id uuid,delta_xaf int);
 create table zp_orders(id uuid primary key default gen_random_uuid(),org_id uuid,site_id uuid,member_id uuid,guest_id uuid,
   table_session_id uuid,request_id uuid,request_body jsonb,channel text,total_xaf bigint,status text default 'received',
   commercial_lines jsonb,guest_served_at timestamptz);
 create table zp_order_lines(order_id uuid,org_id uuid,site_id uuid,item_id uuid,qty int,unit_xaf int,post text,
   line_total_xaf bigint,instructions jsonb,sale_limit_epoch uuid);
 create table zp_order_events(order_id uuid,org_id uuid,site_id uuid,member_id uuid,event_type text,payload jsonb);
 create table zp_cash_receipts(order_id uuid);
 insert into zp_organizations values('${org}',true);
 insert into zp_sites values('${site}','ZIPPLE',true);
 insert into zp_site_modes values('${site}','${org}','restaurant');
 insert into zp_members values('${actor}','${org}','manager');
 insert into zp_tables values('${table}','Table 3','table');
 insert into zp_table_sessions values('${session}','${org}','${site}','${table}',null);
 insert into zp_guest_sessions values(gen_random_uuid(),'${org}','${site}','${session}','${guestHash}',now()+interval '15 min');
 insert into zp_menu_items(id,org_id,site_id,name,price_xaf,low_threshold,available_qty,sale_limit,kind,post,active,available_channels)
 values('${item}','${org}','${site}','Boisson',500,3,17,17,'drink','bar',true,array['table']);
 create function zp_business_actor(text,uuid) returns zp_members language plpgsql as $$
 begin
 if $1 is distinct from '${accessHash}' or $2 is distinct from '${site}'::uuid then raise exception 'DENIED';end if;
 return (select m from zp_members m);
 end $$;
 create function zp_operational_plan(uuid) returns text language sql as $$select 'PREMIUM' where $1='${org}'::uuid$$;
 `;
 return [sql,...['zp_item_in_window','zp_item_open','zp_direct_free','zp_direct_capacity','zp_current_price','zp_component_capacity',
  'zp_sellable_channel_qty','zp_formula_groups_view','zp_resolve_selection','zp_create_order','zp_cancel_unprepared_order',
  'zp_release_sale_limit'].map(n=>definition(n)),definition('zp_guest_menu',menu),
  'create trigger release_limit after update of status on zp_orders for each row execute function zp_release_sale_limit();'
 ].join('\n');
}
