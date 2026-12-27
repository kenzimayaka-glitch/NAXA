const fs=require('node:fs'),assert=require('node:assert/strict'),crypto=require('node:crypto'),esbuild=require('esbuild');
const root=process.env.GITHUB_WORKSPACE+'/qa-phase/coherent/';
const data=JSON.parse(fs.readFileSync(root+'input.json'));
const bundle=esbuild.buildSync({stdin:{contents:'export * from "./daily-briefing";export * from "./briefing-questions";export * from "./calendar-export";',resolveDir:process.cwd()+'/apps/web/naxa-services/src/erp',loader:'ts'},write:false,platform:'node',format:'cjs',bundle:true,define:{'import.meta.env':'{}'}}).outputFiles[0].text;
const m={exports:{}};
new Function('module','exports','require',bundle)(m,m.exports,require);
const x=m.exports;
const digest=(file,raw)=>console.log('DOCUMENT',file,crypto.createHash('sha256').update(raw).digest('hex'));
for(const cancel of [true,false]){
 const r=x.calendarEvent({...data.meeting,...(cancel?{revision:4,status:'CANCELLED'}:{})},Date.parse("2026-12-27T09:00:00Z"));
 assert.ok(r.includes('CLASS:PRIVATE')&&r.split('\r\n').every(line=>Buffer.byteLength(line)<=75));
 digest(cancel?'cancel.ics':'event.ics',r);
}
const days=data.days.map(r=>r.day);
const own=x.summarizeBriefingPeriod(days,data.reduced);
const site=x.summarizeBriefingPeriod(days,data.days);
assert.equal(site.revenue,9000);assert.equal(site.sales,5);assert.equal(site.completed,4);assert.equal(own.revenue,null);
assert.throws(()=>x.summarizeBriefingPeriod(days,[data.days[0],data.reduced[1]]));
assert.throws(()=>x.validatedDetails({network_sales:10},'personal'));
for(const l of data.languages){
 const detail=x.briefingNarration(site.rows[0],l,true);
 const personal=x.briefingNarration(own.rows[0],l,true);
 assert.ok(detail.length>x.briefingNarration(site.rows[0],l,false).length);
 for(let i=5000;i<=5029;i++){
  assert.ok(detail.includes(String(i)));
  if(i>5004)assert.ok(!personal.includes(String(i)));
 }
 const answer=x.metricAnswer(site,'appointments',l);
 assert.ok(answer.endsWith(': 12'));assert.equal(x.matchMetric(answer.split(':')[0]+'?',l,'site'),'appointments');
 assert.equal(x.metricAnswer(own,'revenue',l),null);
}
digest('site.csv',x.briefingPeriodCsv(site));digest('personal.csv',x.briefingPeriodCsv(own));
console.log('PASS WEB DOCUMENTS 2-day reports, private finance, 30 detail fields in 6 languages, questions and calendar revisions');
