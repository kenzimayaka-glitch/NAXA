// Structural checks. Does not assert production behaviour, permission parity or translations of dynamic content.
const fs=require("node:fs"),assert=require("node:assert/strict"),ts=require("typescript");
const crypto=require("node:crypto");
const read=p=>fs.readFileSync(p,"utf8");
const android="android/app/src/main/java/cm/naxa/app/";
const routes=fs.readdirSync("src/app",{recursive:true}).filter(p=>/(^|\/)page\.tsx$/.test(p))
 .map(p=>("/"+p).replace(/\/\([^/]+\)/g,"").replace(/\/page\.tsx$/,"")||"/");
const registry=read("docs/ANDROID_PARITE_20261212.md");
const rows=[...registry.matchAll(/\[\x60([^\x60]+)\x60\]\(\.\.\/([^)]+)\) \| \[[^\]]+\]\(\.\.\/([^)]+)\)/g)];
assert.deepEqual(rows.map(r=>r[1]).sort(),routes.slice().sort());
for(const [,route,web,kt] of rows) {
  assert.ok(fs.existsSync(decodeURIComponent(web)),route+" "+web);
  assert.ok(fs.existsSync(kt),route+" "+kt);
}
const manifest=JSON.parse(read("public/manifest.webmanifest"));
assert.equal(manifest.scope,"/");
for(const link of [manifest.start_url,...manifest.shortcuts.map(x=>x.url)])assert.ok(routes.includes(link.split("?")[0]),link);
console.log(routes.length,"Web routes in PWA scope with existing Android source references");
const webLabels=JSON.parse(read("src/components/LanguageDocumentSync.tsx").split("const labels:Record<string,string[]>=")[1].trim().slice(0,-1));
const nativeLabels=Object.fromEntries([...read(android+"StoreLanguage.kt").matchAll(/"([^"\n]+)" to \("([^"\n]+)" to "([^"\n]+)"\)/g)].map(([,fr,en,ar])=>[fr,[en,ar]]));
assert.deepEqual(webLabels,nativeLabels);
for(const [key,[en,ar]] of Object.entries(webLabels))assert.ok(en.trim()&&ar.trim(),key);
console.log(Object.keys(webLabels).length,"shared FR/EN/AR labels");
const out={};
new Function("exports",ts.transpileModule(read("src/lib/catalogue/medicineExamples.ts"),
 {compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText)(out);
const native=read(android+"MedicineExamples.kt");
const keys=[...native.matchAll(/"([^"]+)" -> MedicineExample\(R.drawable.(example_\d+),/g)];
assert.equal(keys.length,10);
for(const [,name,id] of keys) {
 const entry=out.medicineExample(name);
 assert.equal(entry.file,id+".jpg");
 for(const field of ["author","license","source","link"])assert.ok(entry[field]&&native.includes(entry[field]));
 for(const prefix of ["public/medicines/","android/app/src/main/res/drawable-nodpi/"]){
   const bytes=fs.readFileSync(prefix+entry.file);
   assert.equal(crypto.createHash("sha256").update(bytes).digest("hex"),entry.sha256);
 }
 assert.equal(out.medicineExample(name+" 50 mg"),null);
}
assert.equal(out.medicineExample("__proto__"),null);
console.log(keys.length,"identical credited examples, no approximate matching");
assert.ok(!read("src/app/gardes/page.tsx").includes("MboaPHARMA"));
assert.ok(!read(android+"MarketplaceHome.kt").includes('valueOfField("publisher")'));
assert.ok(!read("public/offline.html").includes("unregister("));
console.log("Duty cards and offline recovery checked");
async function offline(locale,headline) {
 const vm=require("node:vm");
 const elements={};
 const byId=id=>elements[id]??={addEventListener(event,handler){this[event]=handler},style:{}};
 const document={getElementById:byId,documentElement:{}};
 let reloads=0,available=false;
 const location={pathname:"/client/profil",reload(){reloads++}};
 const context={window:{addEventListener(){}},document,localStorage:{getItem(){return locale}},location,
   AbortController,setTimeout,clearTimeout,fetch:async()=>({ok:available,headers:{get:()=>"application/json"}})};
 const js=read("public/offline.html").match(/<script>([\s\S]*?)<\/script>/)[1];
 vm.runInNewContext(js,context);
 await new Promise(resolve=>setImmediate(resolve));
 assert.equal(byId("title").textContent,headline);
 assert.equal(document.documentElement.dir,locale==="ar"?"rtl":"ltr");
 await byId("retry").click();
 assert.equal(reloads,0);
 available=true;
 await byId("retry").click();
 assert.equal(reloads,1);
}
Promise.all([
 offline("fr","Connexion impossible pour le moment"),
 offline("en","Unable to connect"),
 offline("ar","تعذر الاتصال")
]).then(()=>console.log("Offline fallback FR/EN/AR and same-route retry OK")).catch(err=>{
 console.error(err);process.exitCode=1;
});
