import assert from "node:assert/strict";
import {mkdir,writeFile} from "node:fs/promises";
import {resolve} from "node:path";
export async function verify({context,publicOrigin,db,b,site,scalar,id,token,org,member}){
 const folder=resolve(process.env.RUNNER_TEMP,"zipple-workspace-evidence");
 await mkdir(folder,{recursive:true});
 const log=[];
 const snackSite=id();
 await db.query("insert into zp_sites values($1,$2,'Snack test',true)",[snackSite,org]);
 await db.query("insert into zp_site_scopes values($1,$2,$3)",[member,org,snackSite]);
 const cases=[
 ["chef","Assiette témoin","Atelier du chef","kitchen","Plats"],
 ["grill","Poulet braisé","Snack Builder · Grillades","kitchen","Grillades"],
 ["salad","Salade du jour","Salad Builder","kitchen","Salades"],
 ["bar","Jus maison","Comptoir virtuel","bar","Boissons"],
 ["table","Riz du jour","Atelier du chef","kitchen","Plats"],
 ["snack","Plantains frits","Snack Builder · Comptoir","snack","Accompagnements"]];
 const cash=new Map();
 const failures=[];
 for(const [key,name,tab,post,category] of cases){
  const sid=key==="snack"?snackSite:site;
  const ctx=await context(),page=await ctx.newPage();page.setDefaultTimeout(8500);
  const row={key,post,checks:[]};log.push(row);
  const pass=stage=>{row.checks.push(stage);console.log(key,stage)};
  const ok=async(action,body={})=>{const r=await b(action,{site_id:sid,...body});assert.equal(r.status,200,key+" "+action+" "+r.status+" "+r.body?.error);return r.body.data};
  try{
   if(!cash.has(sid)){
    if(key==="snack")await ok("mode",{space:"snack_bar",bar:false,delivery:false});
    await ok("cash_open",{opening_xaf:0});
    cash.set(sid,await scalar("select id from zp_cash_sessions where site_id=$1 and desk_id is null and closed_at is null",[sid]));
   }
   const item=await ok("menu_add",{name,post,price_xaf:1000,qty:4});
   await db.query("update zp_menu_items set category=$1 where id=$2",[category,item]);
   const table=await ok("table_create",{label:"QR "+key});
   await ok("table_open",{table_id:table.id});
   const role=(root,label)=>root.getByRole("button",{name:label,exact:true});
   const opening=page.waitForResponse(r=>r.request().method()==="POST"&&r.url().endsWith("/guest_open"));
   await page.goto(publicOrigin+"/#table="+table.qr);
   await role(page,"Voir la carte").click();
   const guest=(await (await opening).json()).guest_token;
   const experiences=page.getByRole("group",{name:"Expériences de la carte"});
   await experiences.getByRole("button",{name:new RegExp(tab)}).click();
   const qty=page.getByRole("spinbutton",{name:new RegExp(name)});
   const total=async amount=>{const text=(await page.locator(".zp-guest-total strong").innerText()).replace(/\s/g,"");assert.equal(text,amount+"FCFA")};
   await qty.fill("1");await total(1000);
   await qty.fill("2");await total(2000);pass("quantity-price");
   const basket=page.getByRole("dialog",{name:"Mon panier"});
   await role(page,"Détail").click();
   await basket.waitFor();assert.ok((await basket.innerText()).includes(name));pass("basket");
   if(key==="table"){await role(basket,"Voir ma table").click();await basket.locator("[data-scene=table]").waitFor()}
   await role(basket,"Modifier").click();await basket.waitFor({state:"hidden"});
   await qty.fill("1");await total(1000);pass("edit");
   await experiences.getByRole("button",{name:/Toute la carte/}).click();
   await role(page.getByRole("group",{name:"Présentation de la carte"}),"Carte classique").click();
   assert.equal(await qty.inputValue(),"1");await total(1000);pass("classic");
   await experiences.getByRole("button",{name:new RegExp(tab)}).click();
   if(key==="table"){await role(page,"Détail").click();if(await role(basket,"Voir ma table").count())await role(basket,"Voir ma table").click();await basket.locator("[data-scene=table]").waitFor();await role(basket,"Modifier").click()}
   await total(1000);
   const response=page.waitForResponse(r=>r.url().endsWith("/guest_order_create")&&r.request().method()==="POST");
   await role(page,"Confirmer ma commande").click();
   const reply=await response;
   const order=(await reply.json()).data;
   assert.ok(order?.id);await page.getByRole("heading",{name:"Commande confirmée"}).waitFor();
   const payload=reply.request().postDataJSON();
   assert.equal(payload.lines[0].item_id,item);assert.equal(payload.lines[0].qty,1);
   const replay=await b("guest_order_create",payload,guest,true);
   assert.equal(replay.body?.data?.id,order.id);
   assert.equal(Number(await scalar("select available_qty from zp_menu_items where id=$1",[item])),3);pass("replay");
   const read=await b("guest_order_read",{order_id:order.id},guest,true);
   assert.equal(read.body.data.lines[0].post,post);pass("routing");
   for(const next of ["preparing","ready","served"])await ok("line_advance",{order_id:order.id,item_id:item,next});
   const receipt=await ok("cash_record_mixed",{cash_id:cash.get(sid),order_id:order.id,request_id:id(),tenders:[{method:"cash",amount_xaf:400,reference:null},{method:"mtn_momo",amount_xaf:600,reference:"QA-"+id()}]});
   assert.ok(receipt);assert.equal(Number(await scalar("select sum(amount_xaf) from zp_cash_tenders where receipt_id=$1",[receipt])),1000);pass("mixed");
   const proof=await b("guest_receipt",{order_id:order.id},guest,true);
   assert.equal(proof.body.data.available,true);assert.equal(proof.body.data.paid_xaf,1000);pass("confirmed");
   const add=async(label,qty=4)=>ok("menu_add",{name:key+" "+label,post,price_xaf:500,qty});
   const main=await add("base"),small=await add("Standard"),large=await add("Grande"),sold=await add("Rupture",0),extra=await add("Option"),formula=await add(name+" composé",0);
   const details={item_id:formula,category,subcategory:"Formules",description:"Recette intégrée",variant:"",kind:"formula",prep_minutes:5,low_threshold:1,available_from:null,available_until:null};
   await ok("catalog_update",{...details,active:false});
   await ok("formula_define",{formula_id:formula,components:[{component_id:main,qty:1}]});
   await ok("formula_groups_define",{formula_id:formula,groups:[
    {name:"Variante",required:true,qty:1,options:[{component_id:small,delta_xaf:0},{component_id:large,delta_xaf:200},{component_id:sold,delta_xaf:0}]},
    {name:"Supplément",required:false,qty:1,options:[{component_id:extra,delta_xaf:100}]}]});
   await ok("catalog_update",{...details,active:true});
   const p=await ctx.newPage();p.setDefaultTimeout(6500);
   await p.goto(publicOrigin+"/#table="+table.qr);
   await role(p,"Voir la carte").click();
   await p.getByRole("group",{name:"Expériences de la carte"}).getByRole("button",{name:new RegExp(tab)}).click();
   const line=p.locator("#zp-menu-item-"+formula);
   await line.locator("input[type=number]").fill("1");
   const options=line.locator(".zp-studio-options");
   await options.getByRole("button",{name:/Grande/}).waitFor();pass("studio");
   const choose=name=>options.getByRole("button",{name:new RegExp(name)});
   const send=role(p,"Confirmer ma commande");
   assert.ok(await send.isDisabled());assert.ok(await choose("Rupture").isDisabled());pass("blocked");
   const sum=async n=>assert.equal((await p.locator(".zp-guest-total strong").innerText()).replace(/\s/g,""),n+"FCFA");
   await choose("Standard").click();await sum(500);
   await choose("Grande").click();await sum(700);pass("variant");
   await choose("Option").click();await sum(800);pass("extra");
   await choose("Sans option").click();await sum(700);
   await send.click();await p.getByRole("heading",{name:"Commande confirmée"}).waitFor();
   const stock=async id=>Number(await scalar("select available_qty from zp_menu_items where id=$1",[id]));
   assert.equal(await stock(large),3);assert.equal(await stock(small),4);assert.equal(await stock(extra),4);
   assert.equal(Number(await scalar("select total_xaf from zp_orders where org_id=$1 and commercial_lines @> $2::jsonb",[org,JSON.stringify([{item_id:formula}])])),700);
   pass("selection");
  }catch(e){failures.push(key);console.error(key,String(e.message).slice(0,160),e.stack.split("\n").filter(x=>x.includes("immersive-live")).at(-1))}
  finally{await ctx.close();await writeFile(resolve(folder,"qr-live.json"),JSON.stringify(log,null,2))}
 }
 assert.deepEqual(failures,[]);
}
