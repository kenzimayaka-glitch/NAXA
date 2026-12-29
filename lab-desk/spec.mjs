import {experiment,wire} from './authority.mjs'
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
const rejectFacts={policy:false,compatibility:'KG_FAILURE',identity:false,member:false,read:false,write:false,
 offer:false,plan:'FREE',remaining:false,account:false,activated:false,siteOpen:false,network:false,
 revoked:true,knownRisk:true,release:'DIFFERENT',withdrawn:true,channel:'CLIENT_SAYS_VERIFIED',
 hardwareClaim:true,grant:false,serviceReady:false,separateVerification:false,mode:'unknown'}
for(const [name,value] of Object.entries(rejectFacts)){
 const {d}=fixture({[name]:value})
 no(d.identity());ok(d.totals().queued===0);d.dispose()
}
console.log('DESK admission_refusals='+Object.keys(rejectFacts).length)
{
 const {d,operator,authority}=fixture()
 const id=d.identity()
 no(d.finish('IDENTITY',proof(operator,id)))
 no(d.finish('IDENTITY',proof(authority,id)))
 const response=proof(authority,d.identity())
 const permit=d.finish('IDENTITY',response).permit
 no(d.finish('IDENTITY',response))
 const a=d.bind(permit),b=d.bind(permit)
 const session=d.finish('BIND',proof(operator,a))
 ok(session.sid);no(d.finish('BIND',proof(operator,b)))
 no(d.bind(permit))
 const tx=d.start(session.sid,['HOME'])
 no(d.finish('REVIEW',proof(operator,tx)))
 no(d.finish('OPERATE',proof(operator,tx)))
 d.dispose()
 const k=key().publicKey
 let rejected=false
 try{experiment({operator:k,authority:k,reviewer:k},()=>100)}catch{rejected=true}
 ok(rejected)
 console.log('DESK separate_signers=yes identity_replay=denied parallel_permit=denied wrong_audience=denied')
}
{
 const {d,login,operator,reviewer,op}=fixture()
 const sid=login()
 const denied=['ACCOUNT','HISTORY','CASH','POST','RETURN','PAY','STOCK','CRM','RECEIPT','EXPORT',
 'ADMIN','OFFLINE','CHANGE_ROLE','APPROVE','SERVICE_PAYMENT','CUSTOMER','SYNC']
 for(const name of denied)no(d.start(sid,[name]))
 const event=token()
 for(const bad of [['ORDER',event,'A',0],['ORDER',event,'A',1,1],['QUOTE','B',-1],
 ['ORDER',event,'B',9],['NOTE',event,'MTN',0],['NOTE',event,'OM',1.5],['NOTE',event,'OM',5001],
 ['NOTE',event,'OM',2,'extra'],['ORDER',event,'C',2],['NOTE',event,'UNKNOWN',2],
 ['STATE',token()],['HOME','admin']])no(d.start(sid,bad))
 const req=['ORDER',event,'A',2]
 const c=d.start(sid,req)
 const edit=JSON.parse(c.bytes)
 edit[6][2][4]=1
 no(d.finish('OPERATE',proof(operator,c,wire(edit))))
 no(d.finish('OPERATE',proof(operator,c)))
 no(d.finish('OPERATE',proof(reviewer,d.start(sid,req))))
 const ext=d.start(sid,req)
 no(d.finish('OPERATE',{...proof(operator,ext),admin:true}))
 no(d.finish('OPERATE',proof(operator,ext)))
 ok(d.totals().queued===0)
 d.dispose()
 console.log('DESK blocked_operations='+denied.length+' invalid_orders_or_scope=12 changed_total=denied extra_role=denied')
}
{
 const {d,login,operator,reviewer,op}=fixture()
 const sid=login(),event=token(), req=['ORDER',event,'A',3]
 const one=op(sid,req)
 ok(op(sid,req).ref===one.ref)
 no(op(sid,['ORDER',event,'A',2]))
 const other=login()
 no(d.start(other,['STATE',one.ref]))
 no(op(other,req))
 no(d.finish('REVIEW',proof(operator,d.decide(one.ref,'ACCEPT'))))
 const altered=d.decide(one.ref,'ACCEPT')
 const obj=JSON.parse(altered.bytes)
 obj[6][7]='REJECT'
 no(d.finish('REVIEW',proof(reviewer,altered,wire(obj))))
 no(d.finish('REVIEW',proof(reviewer,altered)))
 ok(d.totals().work===0)
 const first=proof(reviewer,d.decide(one.ref,'ACCEPT'))
 const otherApproval=proof(reviewer,d.decide(one.ref,'REJECT'))
 ok(d.finish('REVIEW',first).state==='FOR_PREPARATION')
 no(d.finish('REVIEW',first))
 no(d.finish('REVIEW',otherApproval))
 ok(op(sid,['STATE',one.ref]).state==='FOR_PREPARATION')
 ok(d.totals().queued===1&&d.totals().work===1)
 const two=op(sid,['ORDER',token(),'B',1])
 ok(d.finish('REVIEW',proof(reviewer,d.decide(two.ref,'REJECT'))).state==='REJECTED')
 ok(d.totals().work===1);no(d.decide(two.ref,'ACCEPT'))
 console.log('DESK response_loss=one_row conflicting_key=denied foreign_status=denied altered_review=denied competing_reviews=one_result refusal_no_work=yes')
 d.dispose()
}
{
 const checks={approvalEpoch:2,approverRole:'reader',approverCurrent:false,approverSite:'elsewhere',
   secondTerminal:false,supervisor:'clerk'}
 for(const [k,v] of Object.entries(checks).slice(1)){
   const {d,login,submit}=fixture({[k]:v})
   const a=submit(login(),500)
   no(d.decide(a.ref,'ACCEPT'));ok(d.totals().work===0);d.dispose()
 }
 const changes={...checks,revoked:true,installation:token(),org:'other',site:'site2',catalogue:2,
   knownRisk:true,account:false,write:false,remaining:false,withdrawn:true,offer:false,identity:false}
 for(const [k,v] of Object.entries(changes)){
   const {d,login,submit,reviewer,operator}=fixture()
   const sid=login(),a=submit(sid,500),held=proof(reviewer,d.decide(a.ref,'ACCEPT'))
   const request=proof(operator,d.start(sid,['HOME']))
   d.change(k,v)
   no(d.finish('REVIEW',held));no(d.finish('OPERATE',request));no(d.start(sid,['HOME']))
   ok(d.totals().work===0);d.dispose()
 }
 console.log('DESK unauthorized_reviewers=5 stale_contexts='+Object.keys(changes).length+' reviewer_and_operator_both_blocked=yes')
}
{
 const {d,login,submit,reviewer,operator,advance,op}=fixture()
 const sid=login(),a=submit(sid,500)
 const review=proof(reviewer,d.decide(a.ref,'ACCEPT'))
 const held=proof(operator,d.start(sid,['STATE',a.ref]))
 advance(30000)
 no(d.finish('REVIEW',review));no(d.finish('OPERATE',held))
 advance(150000)
 no(d.decide(a.ref,'ACCEPT'))
 ok(op(sid,['STATE',a.ref]).state==='EXPIRED')
 advance(420000);no(d.start(sid,['HOME']))
 d.dispose()
 const rollback=fixture(),s=rollback.login()
 rollback.advance(-1)
 no(rollback.d.start(s,['HOME']));rollback.d.dispose()
 console.log('DESK challenge_expired=denied proposal_expired=denied session_expired=denied clock_rollback=denied')
}
{
 const {d,login,submit}=fixture()
 ok(submit(login(),5000))
 const two=login()
 ok(submit(two,3000))
 no(submit(two,1))
 d.change('operator','clerk2')
 const three=login()
 ok(submit(three,4000))
 no(submit(three,1))
 d.dispose()
 const q=fixture(),s=q.login()
 for(let i=0;i<5;i++)ok(q.submit(s,1))
 no(q.submit(s,1));q.d.dispose()
 const r=fixture(),sid=r.login()
 for(let i=0;i<56;i++)ok(r.d.start(sid,['HOME']))
 no(r.d.start(sid,['HOME']));r.d.dispose()
 console.log('DESK cumulative_actor_and_site_caps=yes session_split=denied count_limit=yes rate_limit=yes')
}
{
 const {d,reviewer,login,op}=fixture({mode:'solo',plan:'SOLO_OK',operator:'owner'})
 const sid=login()
 const q=op(sid,['ORDER',token(),'B',3])
 no(d.start(sid,['NOTE',token(),'MTN',500]))
 no(d.decide(q.ref,'ACCEPT'))
 const chosen=d.decide(q.ref,'HANDOFF')
 const r=d.finish('REVIEW',proof(reviewer,chosen))
 ok(r.state==='RETRIEVED_NO_SALE' && r.publicQuote[2]===2175)
 no(d.decide(q.ref,'HANDOFF'))
 ok(d.totals().work===0);d.dispose()
 const alone=fixture({mode:'solo',plan:'SOLO_OK',operator:'owner',secondTerminal:false})
 const quote=alone.op(alone.login(),['ORDER',token(),'A',1])
 no(alone.d.decide(quote.ref,'HANDOFF'))
 alone.d.dispose()
 console.log('DESK solo=separate_quote_retrieval_only self_review=denied no_second_terminal=handoff_denied')
}
