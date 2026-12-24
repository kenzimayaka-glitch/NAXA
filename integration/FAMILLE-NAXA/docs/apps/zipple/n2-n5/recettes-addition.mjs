import {build} from "esbuild";
import assert from "node:assert/strict";
import {readFile} from "node:fs/promises";

// Mount production components with deterministic responses on a separate, local-only page.
export async function qualifyBills(browser,base){
 const context=await browser.newContext({viewport:{width:360,height:820},serviceWorkers:"block",reducedMotion:"reduce"});
 try{
 const page=await context.newPage();
 const errors=[];
 page.on("pageerror",e=>errors.push(e.message));
 page.setDefaultTimeout(8000);
 const html=await (await context.request.get(base)).text();
 const css=(html.match(/<link[^>]+rel="stylesheet"[^>]*>/g)||[]).join("");
 await context.route("**/*",r=>r.request().url()===base+"/test-bills"?r.fulfill({contentType:"text/html",body:'<!doctype html><meta charset="utf-8">'+css+'<strong>Recette · aucune transaction réelle</strong><main id="demo"></main>'}):r.request().url().startsWith(base+"/")?r.continue():r.abort());
 await page.goto(base+"/test-bills");
 const bundle=await build({stdin:{loader:"tsx",resolveDir:process.cwd()+"/apps/web/zipple/src/business",contents:`
 import React from "react";
 import {createRoot} from "react-dom/client";
 import {CollaborationAdmission} from "./CollaborationAdmission";
 import {VenueDesignEditor} from "./VenueDesignEditor";
 import {SplitBillWorkspace} from "./SplitBillWorkspace";
 import {CollaborativeGuestBill} from "./CollaborativeGuestBill";
 const root=createRoot(document.getElementById("demo"));
 const calls=window.calls=[];
 let settled=false;
 const split=async(a,b)=>{
  if(a==="split_snapshot")return {cash_sessions:[{id:"c",label:"Caisse de test"}],orders:settled?[]:[{id:"o",number:1,total_xaf:1000,balance_xaf:1000,lines:[]}]};
  if(a!=="cash_record_mixed")throw Error(a);
  calls.push(b);if(calls.length===1)return null;
  settled=true;return "receipt-test";
 };
 const settled_at="2026-12-19T12:00:00Z";
 window.selectMode=()=>{
  const admission=async(a,b)=>({data:a==="guest_collaboration_admission"?{enabled:true,approved:true}:{mode:b.mode??null,can_order:b.mode==="M2"}});
  root.render(<div className="zp-guest-experience"><CollaborationAdmission call={admission} online en={false} onOrderAllowed={v=>window.allowed=v}/></div>)
 };
 window.venue=()=>root.render(<VenueDesignEditor items={[]} en={false} online call={async()=>({site_name:"Site de démonstration",revision:1,primary_color:"#0E224D",accent_color:"#F56202",style:"express",logo:null,cover:null})}/>);
 window.show=mode=>{
 const call=async a=>({data:a==="guest_receipt"?{available:true,receipt_id:"test",order_number:1,site_name:"Site de démonstration",settled_at,total_xaf:1000,paid_xaf:1000,refunded_xaf:0,credit_note_xaf:0,methods:[{method:"cash",amount_xaf:1000}],lines:[{name:"Test",qty:1,price_xaf:1000}]}:
 {enabled:true,mode,organizer:mode==="M3",closed:false,order_count:2,paid_count:1,ordered_total_xaf:2000,own_orders:[{id:"o",number:1,total_xaf:1000,payment_status:"paid",receipt:{available:true}}],groups:mode==="M2"?[]:[{group_id:"92023a56-a3c4-41d9-8c70-622b9bd9023d",paid_xaf:1000,refunded_xaf:0,settled_at,method:"cash"}]}});
 root.render(mode?<div className="zp-guest-experience" data-view="guest"><CollaborativeGuestBill key={mode} call={call} en={false} online/></div>:<SplitBillWorkspace scopeKey="test" call={split} en={false} disabled={false} refreshParent={async()=>{}}/>)
 };
 window.show(null);`},bundle:true,format:"iife",write:false,loader:{".css":"empty"},define:{"process.env.NODE_ENV":'"production"'}});
 await page.addScriptTag({content:bundle.outputFiles[0].text});
 const snap=name=>page.screenshot({path:"zipple-browser-proof/"+name+".png",fullPage:true});
 const field=name=>page.getByLabel(name,{exact:true});
 await field("Caisse du règlement fractionné").selectOption("c");
 await field("Commande à fractionner").selectOption("o");
 await field("Type de fractionnement").selectOption("mixed");
 const submit=page.getByText("Confirmer le paiement complet reçu",{exact:true});
 await field("Montant du règlement 1").fill("600");
 await field("Moyen du règlement 2").selectOption("mtn_momo");
 await field("Montant du règlement 2").fill("400");
 assert.ok(await submit.isDisabled());
 await field("Référence du règlement 2").fill("TEST");
 await field("Montant du règlement 2").fill("401");
 assert.ok(await submit.isDisabled());
 await field("Montant du règlement 2").fill("400");
 const panel=page.locator(".zp-payment-panel");
 await page.waitForFunction(()=>getComputedStyle(document.querySelector(".zp-payment-panel")).backgroundColor==="rgb(255, 255, 255)");
 assert.ok(await panel.evaluate(n=>n.scrollWidth<=n.clientWidth));
 await snap("mixte");
 await page.locator("main").evaluate(n=>n.dataset.theme="dark");
 await page.waitForFunction(()=>getComputedStyle(document.querySelector(".zp-payment-panel")).backgroundColor==="rgb(16, 24, 39)");
 await snap("mixte-nuit");
 await page.locator("main").evaluate(n=>n.dataset.theme="light");
 await submit.click();
 const retry=page.getByText("Réessayer le même règlement",{exact:true});
 await retry.waitFor();
 assert.equal(await page.getByText(/Règlement confirmé/).count(),0);
 assert.ok(await submit.isDisabled());
 await snap("incertain");
 await retry.click();
 await page.getByText(/Règlement confirmé — solde : 0 FCFA/).waitFor();
 const calls=await page.evaluate(()=>window.calls);
 assert.equal(calls.length,2);assert.ok(calls[0].request_id);assert.deepEqual(calls[0],calls[1]);
 assert.deepEqual(calls[1].tenders.map(t=>[t.method,t.amount_xaf]),[["cash",600],["mtn_momo",400]]);
 for(const [mode,label,name] of [["M1","Addition commune","commun"],["M2","Addition individuelle","individuel"],["M3","Règlement par l’organisateur","groupe"]]){
  await page.evaluate(m=>window.show(m),mode);
  await page.getByText(label+" · 1/2 commandes réglées",{exact:true}).waitFor();
  assert.equal(await page.getByText("Règlement commun confirmé",{exact:true}).count(),mode==="M2"?0:1);
  assert.equal(await page.getByRole("progressbar").evaluate(n=>n.position),.5);
  await snap(name);
  const [download]=await Promise.all([page.waitForEvent("download"),page.getByText(mode==="M2"?"Télécharger mon reçu PDF":"Télécharger le récapitulatif PDF").click()]);
  if(mode==="M2")await download.saveAs("zipple-browser-proof/recu-test.pdf");
  assert.equal((await readFile(await download.path())).subarray(0,5).toString(),"%PDF-");
 }
 await page.evaluate(()=>window.selectMode());
 const separate=page.getByRole("button",{name:/Commander séparément/});
 await separate.waitFor();
 assert.equal(await page.evaluate(()=>window.allowed),false);
 await snap("participants");
 await separate.click();
 await page.waitForFunction(()=>window.allowed===true);
 await page.evaluate(()=>window.venue());
 await page.getByText("Charger la personnalisation").click();
 await page.getByText("Photographies des produits",{exact:true}).waitFor();
 await snap("site");
 assert.deepEqual(errors,[]);
 const startup=await context.newPage();
 await startup.emulateMedia({reducedMotion:"no-preference"});
 await startup.goto(base,{waitUntil:"domcontentloaded"});
 const overlay=startup.locator(".naxa-startup");
 await overlay.waitFor({state:"attached",timeout:5000});
 await startup.waitForFunction(()=>document.querySelectorAll(".naxa-startup img").length===2&&Number(getComputedStyle(document.querySelector(".naxa-startup-product")).opacity)>.8);
 await startup.screenshot({path:"zipple-browser-proof/splash.png"});
 await startup.keyboard.press("Tab");
 await overlay.waitFor({state:"detached",timeout:2000});
 console.log("ZIPPLE_BILLS_OK 3 modes, 3 PDF, mixed payment validation and stable replay");
 }finally{await context.close()}
}
