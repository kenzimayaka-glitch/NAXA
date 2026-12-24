import { mkdir, readdir, readFile, rm, writeFile } from 'node:fs/promises';
import { dirname, join } from 'node:path';
import { createRequire } from 'node:module';
import { copy, products } from './vitrine-copy.mjs';
import { homeText, referenceHome, referenceNavigation, referenceFooter, referenceAssets } from './vitrine-suitch.mjs';
import { knownWebEntries, sectors } from './catalogue.mjs';
const dist=new URL('./dist/',import.meta.url).pathname;
const prior=await readFile(join(dist,'redirect-map.json'),'utf8').then(JSON.parse).catch(e=>{if(e.code!=='ENOENT')throw e;return {}});
const old=[...new Set([...JSON.parse(await readFile(join(dist,'routes.json'),'utf8')),...Object.keys(prior)])];
const esc=v=>String(v).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const langs=['fr','en','ar'], langLabel={fr:'Français',en:'English',ar:'العربية'};
const keys=['/','/solutions/','/contact/','/legal/','/legal/confidentialite/','/404.html'];
const image='/media/device-screens/naxa-client-home.webp';
const zippleImage='/media/interface-captures/zipple.webp';
const labels={fr:['Une capture sur des données de démonstration.','Solutions de santé, restauration et immobilier'],en:['Screenshot with sample data.','Software for healthcare, hospitality and property'],ar:['لقطة شاشة ببيانات تجريبية.','حلول للصحة والضيافة والعقارات']};
const paths=(l,p)=>(l==='fr'?'':'/'+l)+p;
const lnk=(href,label,cls='',extra='')=>`<a class="${cls}" href="${esc(href)}"${extra}>${esc(label)}</a>`;
const mail=(subject)=>'mailto:contact@naxa.cm?subject='+encodeURIComponent(subject);
const routeList=[], aliases={}, sectionIds=new Set(products.map(([slug])=>slug));
const sectorMap={sante:0,commerce:1,restauration:1,services:2,entreprise:3,finance:4,education:4};
function layout(l,route,title,description,body){
 const c=copy[l],nav=keys.slice(0,3).map((p,i)=>lnk(paths(l,p),c.nav[i],'',route===p?' aria-current="page"':'')).join('');
 const isHome=route==='/';const relative=p=>paths(l,p);
 const AL=langs.map(other=>`<link rel="alternate" hreflang="${other}" href="https://naxa.cm${paths(other,route)}">`).join('');
 const names=langs.map(other=>lnk(paths(other,route),langLabel[other],'',` lang="${other}" hreflang="${other}"${l===other?' aria-current="true"':''}`)).join('');
 return `<!doctype html><html lang="${l}" dir="${l==='ar'?'rtl':'ltr'}"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><meta name="robots" content="noindex,nofollow"><meta name="description" content="${esc(description)}"><title>${route==='/'?'NAXA':esc(title)}</title><link rel="canonical" href="https://naxa.cm${paths(l,route)}">${AL}<link rel="icon" href="/media/naxa-logo.png"><link rel="stylesheet" href="/vitrine.css"><script type="module" src="/vitrine-motion.mjs"></script>${isHome?'<link rel="stylesheet" href="/vitrine-suitch.css"><script type="module" src="/vitrine-suitch-motion.mjs"></script>':''}</head><body${isHome?' class="ref-page"':''}>${lnk('#main',c.skip,'skip')}${isHome?referenceNavigation(l,esc,relative,names):`<header class="mast"><div class="wrap mast-inner">${lnk(paths(l,'/'),'NAXA','brand')}<nav aria-label="${esc(c.nav.join(', '))}">${nav}</nav><nav class="languages" aria-label="${langLabel[l]}">${names}</nav></div></header>`}<main id="main">${body}</main>${isHome?referenceFooter(l,esc,relative,c):`<footer><div class="wrap foot"><strong>NAXA</strong><div>${lnk(paths(l,keys[3]),c.legal)}${lnk(paths(l,keys[4]),c.privacy)}</div></div></footer>`}</body></html>`;
}
for(const [i,l] of langs.entries()){
 const c=copy[l], phone=`<figure class="evidence-photo"><img src="${image}" width="1170" height="2532" alt="${esc(c.screen)}" decoding="async" loading="lazy"><figcaption>${esc(labels[l][0])}</figcaption></figure>`;
 const home=referenceHome(l,esc,p=>paths(l,p),c);
 const tabs=`<fieldset class="filters" hidden data-filters><legend>${esc(c.filters)}</legend><label><input type="radio" name="sector" value="all" checked><span>${esc(c.all)}</span></label>${c.groups.map((n,k)=>`<label><input type="radio" name="sector" value="${k}"><span>${esc(n)}</span></label>`).join('')}</fieldset>`;
 const tasting=[
  ['Pour le service en salle','Retrouver les commandes et organiser le service, au restaurant comme au snack.','Écran d’accueil de ZippLe','Voir ZippLe dans le catalogue'],
  ['For front-of-house teams','Keep track of orders and organise service in restaurants and snack bars.','ZippLe home screen','Find ZippLe in the catalogue'],
  ['لفرق الخدمة في المطاعم','متابعة الطلبات وتنظيم الخدمة في المطاعم ومحلات الوجبات السريعة.','الشاشة الرئيسية لتطبيق ZippLe','عرض ZippLe في الدليل']
 ][i];
 const feature=`<section class="showcase-band"><div class="wrap showcase-inner"><div><p class="context">${esc(tasting[0])}</p><h2>ZippLe</h2><p>${esc(tasting[1])}</p>${lnk('#zipple',tasting[3],'text-link')}</div><img src="${zippleImage}" width="1920" height="1080" alt="${esc(tasting[2])}" decoding="async" loading="lazy"></div></section>`;
 const catalog=`<section class="wrap page-intro"><h1>${esc(c.solutionsTitle)}</h1><p>${esc(c.solutionsIntro)}</p></section>${feature}<section class="wrap catalog">${tabs}${c.groups.map((name,k)=>`<section class="catalog-group" id="secteur-${k}" data-sector="${k}"><h2>${esc(name)}</h2>${products.filter(p=>p[2]===k).map(([slug,label,_,...descriptions])=>`<article id="${slug}" class="product"><details><summary>${slug==='naxa-rh'?'<img src="/media/naxa-rh-logo.svg" class="rh-logo" alt="">':''}<span><strong>${esc(label)}</strong><span class="product-description">${esc(descriptions[i])}</span></span></summary><div class="product-detail">${slug==='naxa'?phone:''}${knownWebEntries[slug]?lnk(knownWebEntries[slug],c.visit,'button'):''}${lnk(paths(l,'/contact/')+'?solution='+encodeURIComponent(slug)+'#demo',c.ask+' '+label,'text-link')}</div></details></article>`).join('')}</section>`).join('')}</section>`;
 const contact=`<section class="wrap page-intro"><h1>${esc(c.contactTitle)}</h1><p>${esc(c.contactIntro)}</p></section><section class="wrap contact"><article id="demo"><h2>${esc(c.sales)}</h2><p>${esc(c.salesBody)}</p><p><bdi>contact@naxa.cm</bdi></p>${lnk(mail(c.sales),c.send,'button',' data-email')}</article><article id="assistance"><h2>${esc(c.support)}</h2><p>${esc(c.supportBody)}</p>${lnk('mailto:support@naxa.cm','support@naxa.cm','text-link')}</article></section>`;
 const plain=(h,txt)=>`<article class="wrap page-intro"><h1>${esc(h)}</h1><p>${esc(txt)}</p></article>`;
 const bodies=[home,catalog,contact,plain(c.legal,c.legalBody),plain(c.privacy,c.privacyBody),`<section class="wrap page-intro"><h1>${esc(c.missing)}</h1>${lnk(paths(l,'/'),c.back,'text-link')}</section>`];
 const titles=[c.nav[0],c.solutionsTitle,c.nav[2],c.legal,c.privacy,c.missing], desc=[homeText[l].hero,c.solutionsIntro,c.contactIntro,c.legalBody,c.privacyBody,c.missing];
 for(const [j,logical] of keys.entries()){
  const route=paths(l,logical), file=join(dist,route+(route.endsWith('/')?'index.html':''));
  await mkdir(join(file,'..'),{recursive:true});await writeFile(file,layout(l,logical,titles[j],desc[j],bodies[j]));routeList.push(route);
 }
}
for(const route of old){
 if(routeList.includes(route))continue;
 const l=route.startsWith('/ar/')?'ar':route.startsWith('/en/')?'en':'fr';
 const p=l==='fr'?route:route.slice(3), [,family,id]=p.split('/');
 let target=paths(l,'/solutions/');
 if(['groupe','reference-video','exploration'].includes(family))target=paths(l,'/')+(family==='groupe'?'#a-propos':'');
 else if(['assistance','carriere'].includes(family))target=paths(l,'/contact/')+(family==='assistance'?'#assistance':'');
 else if(family==='metiers'&&Object.hasOwn(sectorMap,id)&&sectors.some(s=>s.slug===id))target+='#secteur-'+sectorMap[id];
 else if(['solutions','academy'].includes(family)&&sectionIds.has(id))target+='#'+id;
 else if(family==='legal')target=paths(l,'/legal/');
 aliases[route]=target;
 const file=join(dist,route+(route.endsWith('/')?'index.html':''));
 await rm(file,{force:true});
}
const redirs=Object.entries(aliases).flatMap(([src,dst])=>[src+' '+dst+' 301',...(src.endsWith('/')?[src.slice(0,-1)+' '+dst+' 301']:[])]);
if(redirs.length>1900)throw Error('Redirect budget exceeded');
for(const a of ['vitrine.css','vitrine-motion.mjs','vitrine-copy.mjs','vitrine-suitch.css','vitrine-suitch-motion.mjs'])await writeFile(join(dist,a),await readFile(new URL(a,import.meta.url)));
await writeFile(join(dist,'_redirects'),redirs.join('\n')+'\n');
await writeFile(join(dist,'redirect-map.json'),JSON.stringify(aliases,null,2));
await writeFile(join(dist,'routes.json'),JSON.stringify(routeList));
await writeFile(join(dist,'sitemap.xml'),'<?xml version="1.0" encoding="UTF-8"?><urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">'+routeList.filter(p=>!p.endsWith('.html')).map(p=>'<url><loc>https://naxa.cm'+esc(p)+'</loc></url>').join('')+'</urlset>');
// Archive tooling stays in Git; only files used by this preview are published.
const assets=new Set(['_headers','_redirects','robots.txt','redirect-map.json','routes.json','sitemap.xml',
 'vitrine.css','vitrine-motion.mjs','vitrine-copy.mjs','media/naxa-logo.png','media/naxa-rh-logo.svg',image.slice(1),zippleImage.slice(1),...referenceAssets]);
const fontPackage=dirname(createRequire(import.meta.url).resolve('@fontsource/inter/package.json'));
const fontDir=join(dist,'reference-fonts');
await mkdir(fontDir,{recursive:true});
for(const weight of [400,600,700,800]){
 const name='inter-latin-'+weight+'-normal.woff2';
 await writeFile(join(fontDir,name),await readFile(join(fontPackage,'files',name)));
 assets.add('reference-fonts/'+name);
}
await writeFile(join(fontDir,'LICENSE'),await readFile(join(fontPackage,'LICENSE')));
assets.add('reference-fonts/LICENSE');
for(const route of routeList)assets.add(route.slice(1)+(route.endsWith('/')?'index.html':''));
async function prune(dir, prefix=''){
 for(const entry of await readdir(dir,{withFileTypes:true})){
   const file=join(dir,entry.name), rel=prefix+entry.name;
   if(entry.isDirectory()){await prune(file,rel+'/');if(!(await readdir(file)).length)await rm(file,{recursive:true});}
   else if(!assets.has(rel))await rm(file);
 }
}
await prune(dist);
console.log('Vitrine: 3 public pages × 3 languages; '+Object.keys(aliases).length+' legacy routes redirected.');
