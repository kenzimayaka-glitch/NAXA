// Run from a clean checkout with Node 24. Install the test dependencies in an isolated directory.
// npm install --prefix "$TMPDIR/naxa-ui" --ignore-scripts --no-save jsdom@31.3.0 react@19.3.1 react-dom@19.3.1 typescript@5.9.3
// NODE_PATH="$TMPDIR/naxa-ui/node_modules" node scripts/qa-naxa-catalogue-i18n.cjs

{
const ts=require("typescript"),assert=require("node:assert/strict"),fs=require("node:fs"),{JSDOM}=require("jsdom");
const {window}=new JSDOM('<html><body><div id="app"></div></body></html>',{url:'https://app.test'});
Object.assign(global,{window,document:window.document,CustomEvent:window.CustomEvent,localStorage:window.localStorage,IS_REACT_ACT_ENVIRONMENT:true});
const React=require("react"),{act}=React,{createRoot}=require("react-dom/client");
const compile=p=>{
 const src=fs.readFileSync(require('node:path').join(__dirname,'../src',p+'.tsx'),'utf8');
 const r=ts.transpileModule(src,{compilerOptions:{target:ts.ScriptTarget.ES2022,module:ts.ModuleKind.CommonJS,jsx:ts.JsxEmit.ReactJSX},reportDiagnostics:true});
 assert.deepEqual(r.diagnostics,[]);return r.outputText;
};
const api={};
new Function('exports','require',compile('components/LanguageDocumentSync'))(api,require);
compile('app/client/profil/langue/page');compile('app/client/profil/page');
const root=createRoot(document.querySelector('#app'));
act(()=>root.render(React.createElement(React.Fragment,null,React.createElement(api.LanguageDocumentSync),React.createElement(api.LanguagePicker),React.createElement(api.Label,{text:'Notifications de version'}))));
const picker=document.querySelector('select');
function choose(code,txt){
 act(()=>{picker.value=code;picker.dispatchEvent(new window.Event('change',{bubbles:true}))});
 assert.equal(picker.value,code);assert.equal(document.documentElement.lang,code);assert.equal(document.documentElement.dir,code==='ar'?'rtl':'ltr');assert(document.body.textContent.endsWith(txt));
}
for(let blocked of [false,true]){
 if(blocked)global.localStorage={getItem(){throw Error('denied')},setItem(){throw Error('denied')}};
 choose('ar','إشعارات الإصدارات');choose('en','Release notifications');choose('fr','Notifications de version');
}
act(()=>root.unmount());console.log('React 6/6 language switches + direction, normal and blocked storage, TSX syntax 3/3');

window.close();
}

{
const ts=require("typescript"),assert=require("node:assert/strict"),fs=require("node:fs"),{JSDOM}=require("jsdom");
const {window}=new JSDOM('<html><body><div id="app"></div></body></html>',{url:'https://app.test'});
Object.assign(global,{window,document:window.document,CustomEvent:window.CustomEvent,localStorage:window.localStorage,IS_REACT_ACT_ENVIRONMENT:true});
const React=require("react"),{act}=React,{createRoot}=require("react-dom/client");
const compile=p=>{
 const src=fs.readFileSync(require('node:path').join(__dirname,'../src',p+'.tsx'),'utf8');
 const r=ts.transpileModule(src,{compilerOptions:{target:ts.ScriptTarget.ES2022,module:ts.ModuleKind.CommonJS,jsx:ts.JsxEmit.ReactJSX},reportDiagnostics:true});
 assert.deepEqual(r.diagnostics,[]);return r.outputText;
};
const api={};
new Function('exports','require',compile('components/LanguageDocumentSync'))(api,require);
const mod={};
new Function('exports','require',compile('components/gardes/PharmaciesGardeListe'))(mod,p=>p.endsWith('LanguageDocumentSync')?api:p.endsWith('PhotoPharmacie')?{PhotoPharmacie:()=>null}:require(p));
compile('app/gardes/page');
const root=createRoot(document.getElementById('app'));
const row={id:"test",nom:"A",quartier:"B",ville:"Douala",telephone:"612345678",publisher:"MboaPHARMA",autresTelephones:[],start:'2026-12-23T23:00:00Z',end:'2026-12-25T07:00:00Z',periode:'legacy'};
act(()=>root.render(React.createElement(mod.PharmaciesGardeListe,{pharmacies:[row]})));
act(()=>document.querySelector('article button').click());
for (const [lang,map,close] of [['fr','Voir la localisation sur la carte','Fermer les informations'],['ar','عرض الموقع على الخريطة','إغلاق التفاصيل'],['en','View location on map','Close details']]){
 act(()=>api.selectLanguage(lang));
 const dialog=document.querySelector('[role=dialog]');
 assert(dialog.textContent.includes(map));assert.equal(dialog.querySelector('button').getAttribute('aria-label'),close);
 assert.equal(dialog.querySelector('a').getAttribute('href'),'tel:+237612345678');
 assert.match(dialog.textContent,/(00:00|٠٠:٠٠)/);assert.match(dialog.textContent,/(08:00|٠٨:٠٠)/);assert(!dialog.textContent.includes('legacy'));
}
assert.equal(mod.dutyPeriod({...row,start:'invalid'},'ar'),'legacy');
act(()=>root.unmount());console.log('3/3 dialog FR AR EN and date fallback OK');

window.close();
}

{
const ts=require("typescript"),assert=require("node:assert/strict"),fs=require("node:fs"),{JSDOM}=require("jsdom");
const {window}=new JSDOM('<html><body><div id="app"></div></body></html>',{url:'https://app.test'});
Object.assign(global,{window,document:window.document,CustomEvent:window.CustomEvent,localStorage:window.localStorage,IS_REACT_ACT_ENVIRONMENT:true});
const React=require("react"),{act}=React,{createRoot}=require("react-dom/client");
const compile=p=>{
 const src=fs.readFileSync(require('node:path').join(__dirname,'../src',p+'.tsx'),'utf8');
 const r=ts.transpileModule(src,{compilerOptions:{target:ts.ScriptTarget.ES2022,module:ts.ModuleKind.CommonJS,jsx:ts.JsxEmit.ReactJSX},reportDiagnostics:true});
 assert.deepEqual(r.diagnostics,[]);return r.outputText;
};
const api={};
new Function('exports','require',compile('components/LanguageDocumentSync'))(api,require);
const mod={};const Comp=()=>null;
new Function('exports','require',compile('components/universes/UniverseProductGrid'))(mod,p=>p.endsWith('LanguageDocumentSync')?api:p.includes('CatalogueTiles')?{CatalogueTiles:Comp}:p.includes('panier')?{usePanier:()=>({lignes:[]})}:p.includes('universe-product-rules')?{excludedFromBabyUniverse:()=>false,isMedicationProduct:()=>false}:p==='next/link'?{default:Comp}:p.startsWith('@/')?{}:require(p));
const root=createRoot(document.getElementById('app'));
for(const universe of ['bebe-maman','parapharmacie']){
 for(const [lang,empty] of [['en','No products'],['ar','لم تُنشر'],['fr','Aucun produit']]){
 act(()=>{api.selectLanguage(lang);root.render(React.createElement(mod.UniverseProductGrid,{universe,products:[]}))});
 assert(document.body.textContent.includes(empty),document.body.textContent);
 assert(!document.body.textContent.includes("cart.length"));
 }}
const tiles={};
new Function('exports','require',compile('components/universes/CatalogueTiles'))(tiles,p=>p.endsWith('LanguageDocumentSync')?api:require(p));
window.HTMLDialogElement.prototype.showModal=function(){this.open=true};
window.HTMLDialogElement.prototype.close=function(){this.open=false};
for(const universe of ['bebe-maman','parapharmacie']){
 for(const [lang,sold] of [['en','Out of stock'],['ar','نفد المخزون'],['fr','En rupture']]){
 for(const qty of [0,5]){
 const row={owner_type:'pharmacie',owner_id:'1',product_id:'2',name:'Sample',partner_name:'Test',category:'Test',available_quantity:qty,price_fcfa:2500,photo_url:'https://example.invalid/x.jpg'};
 act(()=>{api.selectLanguage(lang);root.render(React.createElement(mod.UniverseProductGrid,{universe,products:[row]}))});
 assert.equal(document.querySelector('article button').disabled,!qty);assert.equal(document.querySelector('article').textContent.includes(sold),!qty);
 const show=rows=>act(()=>root.render(React.createElement(tiles.CatalogueTiles,{universe,rows})));
 show([row]);act(()=>document.querySelector('img').dispatchEvent(new window.Event('error')));
 assert(document.querySelector('img').src.includes('/catalogues/'));
 act(()=>document.querySelector('button').click());
 const dialog=document.querySelector('dialog'); assert(dialog.open);assert.equal(dialog.textContent.includes(sold),!qty);show([]);assert(!dialog.open);assert(!dialog.textContent.includes('Sample'));
 }}}
act(()=>root.unmount());console.log('12/12 availability, failed photo, offer removal');

window.close();
}
