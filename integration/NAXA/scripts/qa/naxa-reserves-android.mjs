// Node 24. Fixtures only. No network, account, real certificate, secret or payment.
import assert from "node:assert/strict";
import {test} from "node:test";
import {readFileSync} from "node:fs";
import {stripTypeScriptTypes} from "node:module";
import {androidAssetLinks} from "../../cloudflare/android-assetlinks.mjs";
const source = name => stripTypeScriptTypes(readFileSync(new URL("../../src/lib/ai/"+name+".ts",import.meta.url),"utf8"));
const url = code => "data:text/javascript;base64,"+Buffer.from(code).toString("base64");
const providers = url(source("providers"));
const {analyseServiceReport} = await import(url(source("service-analysis").replace('"./providers"',JSON.stringify(providers))));
const {requestAiJson,AI_ORDER}=await import(providers);
const link="https://naxa-plus.naxa-home.workers.dev/.well-known/assetlinks.json";
const env={NAXA_ANDROID_SIGNING_CERT_SHA256:"ab".repeat(32)};
test("Association Android et certificat configuré",async()=>{
 const r=androidAssetLinks(new Request(link),env);
 assert.equal(r.status,200);
 assert.deepEqual(await r.json(),[{relation:["delegate_permission/common.handle_all_urls"],target:{namespace:"android_app",package_name:"cm.naxa.app",sha256_cert_fingerprints:[Array(32).fill("AB").join(":")]}}]);
 assert.equal(await androidAssetLinks(new Request(link,{method:"HEAD"}),env).text(),"");
});
test("Association refusée hors domaine, méthode ou certificat attendus",()=>{
 for(const path of [link+"?x=1",link.replace("https","http"),link.replace(".dev/",".dev.example/"),link+"/"])assert.equal(androidAssetLinks(new Request(path),env),null);
 assert.equal(androidAssetLinks(new Request(link,{method:"POST"}),env),null);
 for(const fingerprint of [null,"xx".repeat(32),"a".repeat(63)])assert.equal(androidAssetLinks(new Request(link),{NAXA_ANDROID_SIGNING_CERT_SHA256:fingerprint}),null);
});
test("J’IA limite les données, refuse le second fournisseur et les faits inventés",async t=>{
 t.mock.method(globalThis,"fetch",async (address,options)=>{
   assert.equal(new URL(address).hostname,"generativelanguage.googleapis.com");
   assert.equal(options.redirect,"manual");
   assert.ok(!options.body.includes("secret-fixture"));
   return Response.json({candidates:[{content:{parts:[{text:JSON.stringify({points:[fact]})}]}}]});
 });
 const old=process.env;
 process.env={GEMINI_API_KEY:"test",GROQ_API_KEY:"test"};
 t.after(()=>{process.env=old});
 const row={source_kind:"stock_inventory",phase:"closing",metrics:{references_comptees:3,patient:"secret-fixture"}};
 let fact="Références comptées · 3";
 assert.deepEqual(AI_ORDER,["gemini"]);
 assert.equal((await requestAiJson("groq","test")).ok,false);
 assert.equal((await analyseServiceReport(row)).status,"disponible");
 fact="Références comptées · 4";
 assert.equal((await analyseServiceReport(row)).status,"local");
 assert.equal((await analyseServiceReport({})).status,"local");
 assert.equal(fetch.mock.calls.length,2);
});
