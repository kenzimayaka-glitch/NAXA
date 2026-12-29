const baseline=process.argv[2]==='before'
const {experiment,wire}=await import(baseline?'./snapshot.mjs':'./authority.mjs')
import {generateKeyPairSync,sign,randomBytes} from 'node:crypto'
const token=()=>randomBytes(32).toString('hex')
const key=()=>generateKeyPairSync('ec',{namedCurve:'prime256v1'})
function ok(value){if(!value)throw Error('assertion failed')}
function no(value){ok(value===null)}
const proof=(k,c,bytes=c.bytes)=>({id:c.id,signature:sign('sha256',bytes,k.privateKey)})
const fixture=(settings={})=>{
 const operator=key(),authority=key(),reviewer=key()
 let time=1000
 const d=experiment({operator:operator.publicKey,authority:authority.publicKey,reviewer:reviewer.publicKey},()=>time)
 for(const [k,v] of Object.entries({policy:true,compatibility:'EXPLICIT_LIMITED',identity:true,...settings}))d.change(k,v)
 function login(){
   const {permit}=d.finish('IDENTITY',proof(authority,d.identity()))
   return d.finish('BIND',proof(operator,d.bind(permit))).sid
 }
 const op=(sid,req)=>d.finish('OPERATE',proof(operator,d.start(sid,req)))
 const submit=(sid,amount)=>d.finish('OPERATE',proof(operator,d.start(sid,['NOTE',token(),'MTN',amount])))
 return {operator,authority,reviewer,d,login,op,submit,advance:n=>{time+=n}}
}
{
 const {d,login,op,advance}=fixture()
 const sid=login(),event=token(),req=['ORDER',event,'A',3]
 const first=op(sid,req)
 advance(179999)
 const prior=op(sid,req)
 ok(prior.ref===first.ref && prior.state==='PENDING')
 advance(1)
 const query=op(sid,['STATE',first.ref])
 const retry=op(sid,req)
 ok(query.state==='EXPIRED' && retry.ref===first.ref && d.totals().queued===1)
 no(d.decide(first.ref,'ACCEPT'))
 if(baseline){
   ok(retry.state==='PENDING')
   console.log('DESK regression_observed original_query=EXPIRED original_retry=PENDING one_row=true')
 }else{
   ok(first.reviewUntil===181000 && prior.reviewUntil===first.reviewUntil)
   ok(retry.state==='EXPIRED' && retry.reviewUntil===null && query.reviewUntil===null)
   console.log('DESK regression_fixed query=EXPIRED retry=EXPIRED at=180000 prior=179999 one_row=true')
 }
 d.dispose()
}
if(baseline)process.exit(0)
{
 const {d,login,op,advance,reviewer}=fixture()
 const sid=login()
 advance(599000)
 const ref=op(sid,['NOTE',token(),'OM',300])
 ok(ref.reviewUntil===601000)
 const signed=proof(reviewer,d.decide(ref.ref,'ACCEPT'))
 advance(1000)
 no(d.finish('REVIEW',signed))
 no(d.decide(ref.ref,'ACCEPT'))
 no(d.start(sid,['STATE',ref.ref]))
 ok(d.totals().work===0);d.dispose()
 console.log('DESK session_bound=1000 held_approval=denied expired_status_access=denied')
}
{
 const {d,login,op,submit,reviewer}=fixture()
 const sid=login()
 const req=['NOTE',token(),'OM',450]
 const first=op(sid,req)
 const approve=proof(reviewer,d.decide(first.ref,'ACCEPT'))
 ok(d.finish('REVIEW',approve).state==='EVIDENCE_REQUIRED')
 const inquiry=op(sid,['STATE',first.ref]),retry=op(sid,req)
 ok(inquiry.state==='EVIDENCE_REQUIRED' && retry.state===inquiry.state && retry.reviewUntil===null)
 for(let n=0;n<4;n++)ok(submit(sid,1))
 d.change('operator','second')
 const next=login()
 for(let n=0;n<3;n++)ok(submit(next,1))
 no(submit(next,1));ok(d.totals().queued===8 && d.totals().work===1)
 d.dispose()
 console.log('DESK note_after_review=EVIDENCE_REQUIRED immutable_result=yes per_site_count=8 ninth=denied')
}
{
 const {d,login}=fixture()
 const sid=login()
 for(let i=0;i<56;i++)no(d.finish('OPERATE',{}))
 no(d.start(sid,['HOME']))
 ok(d.totals().denied===57)
 console.log('DESK malformed_requests_counted=56 next_start=denied')
 d.dispose()
}
{
 // Model an exact in-flight relay, without an additional account or a public network.
 const {d,login,operator}=fixture()
 const sid=login()
 const c=d.start(sid,['ORDER',token(),'A',3])
 const subject=proof(operator,c)
 const relayed={id:subject.id,signature:Buffer.from(subject.signature)}
 ok(d.finish('OPERATE',relayed).state==='PENDING')
 no(d.finish('OPERATE',subject))
 ok(d.totals().queued===1 && d.totals().work===0)
 d.dispose()
 console.log('DESK limitation exact_forwarding_first_use=PENDING duplicate=denied work_without_reviewer=0')
}
