const fs=require('node:fs'),assert=require('node:assert/strict'),crypto=require('node:crypto'),esbuild=require('esbuild');
const root=process.env.GITHUB_WORKSPACE+'/qa-phase/coherent/';
const data=JSON.parse(fs.readFileSync(root+'input.json'));
const bundle=esbuild.buildSync({stdin:{contents:'export * from "./daily-briefing";export * from "./briefing-questions";export * from "./calendar-export";',resolveDir:process.cwd()+'/apps/web/naxa-services/src/erp',loader:'ts'},write:false,platform:'node',format:'cjs',bundle:true,define:{'import.meta.env':'{}'}}).outputFiles[0].text;
const m={exports:{}};
new Function('module','exports','require',bundle)(m,m.exports,require);
const x=m.exports;
const expected={"site.csv":"b1efed2934e7c8611278501fb2c03d15dab3bd835fe3a41d92c0c07f0d0ceef3","personal.csv":"e82ef03408b79bdad610ae75d39e8b7d82450177d013a5fda57a5c1a37887c07","event.ics":"7aff7cbf75b3e6eb60c458e0899e624653162e4985587318bbe11499c98efeab","cancel.ics":"75f365f2f8ec52f92c75b644cc5669847c9fa78c4a0e771635a64a4881080818","split.json":"ca19eb5524edb5572dc0672e1cd891b20ce65f2bb549a45d31b09f0d149ee244","refund.json":"5a62c8d184c06bbebada4259473f2e51a3577baaf396bddcaa4ab4a1980ae46b"};
const digest=(file,raw)=>{const h=crypto.createHash('sha256').update(raw).digest('hex');console.log('DOCUMENT',file,h);assert.equal(h,expected[file]);};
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

const erp='apps/web/naxa-services/src/erp/';
const plans=fs.readFileSync(erp+'commission-plans.tsx','utf8');
const review=fs.readFileSync(erp+'commission-review.tsx','utf8');
function exact(s,start,stop){const i=s.indexOf(start),j=s.indexOf(stop,i);assert.ok(i>=0&&j>i);return s.slice(i,j)}
function original(params,block){return new Function(...params,esbuild.transformSync('function check('+params.join(',')+'){'+block+'}',{loader:'ts'}).code+';return check('+params.join(',')+')')}
const share=original(['chosen','shareText'],exact(plans,'const uuid=','function validPlan')+exact(plans,'function sharesFor','const valid=')+exact(plans,'const alloc=chosen.map','\n')+'return alloc;');
const refund=original(['refundParts','rows'],exact(review,'const entries=Object.entries(refundParts)','const key=JSON.stringify([refundPayment')+'return entries;');
const a='60000000-0000-4000-8000-000000000241',b='60000000-0000-4000-8000-000000000242';
const line='85000000-0000-4000-8000-000000000247',appointment='82000000-0000-4000-8000-000000000247';
const allocate=raw=>share([{line,appointment}],{[line]:raw});
const one=allocate(b+' 6000\n'+a+' 4000');
assert.deepEqual(one,allocate(a+' 4000\n'+b+' 6000'));
assert.throws(()=>allocate(a+' 4000\n'+a+' 6000'),/SHARES/);
assert.throws(()=>allocate(a+' 4000\n'+b+' 6001'),/SHARES/);
const reverse=(base,status='approved')=>refund({[a]:{base,delta:'50'}},[{id:a,status,base_amount_xaf:1600,commission_xaf:60}]);
assert.throws(()=>reverse('1601'),/REFUND_INPUT/);
assert.throws(()=>reverse('1200','pending_approval'),/REFUND_INPUT/);
digest('split.json',JSON.stringify(one));digest('refund.json',JSON.stringify(reverse('1200')));
console.log('PASS WEB source expressions allocation + refund in isolation');
