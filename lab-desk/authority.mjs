// Standalone synthetic experiment. No network listener, product schema, credential or production route.
import {DatabaseSync} from 'node:sqlite'
import {createHash, randomBytes, verify} from 'node:crypto'

export const wire = body => Buffer.from(JSON.stringify(body),'utf8')
export const digest = value => createHash('sha256').update(value).digest('hex')
const random = () => randomBytes(32).toString('hex')
const fingerprint = k => digest(k.export({type:'spki',format:'der'}))
const fail = () => {throw new Error('policy')}
const requireIt = test => { if(!test)fail() }
const open = (o,n) => Array.isArray(o) && o.length===n
const closed = new Set(['HOME','LIST','QUOTE','ORDER','NOTE','STATE'])
const intended = v => typeof v==='string' && /^[a-f0-9]{64}$/.test(v)
const DAY=86400000
const catalogue=Object.freeze({A:350,B:725})
const cents = (sku,n) => {
  requireIt(typeof sku==='string' && Object.hasOwn(catalogue,sku) && Number.isSafeInteger(n) && n>=1 && n<=10)
  return catalogue[sku]*n
}
const audience='lab.invalid/counter/v1'
export function experiment(keys,now) {
  const db=new DatabaseSync(':memory:')
  db.exec(`
   CREATE TABLE challenge(id TEXT PRIMARY KEY,b TEXT NOT NULL,expires INTEGER NOT NULL);
   CREATE TABLE mandate(id TEXT PRIMARY KEY,stamp TEXT NOT NULL,untilMs INTEGER NOT NULL);
   CREATE TABLE session(id TEXT PRIMARY KEY,stamp TEXT NOT NULL,untilMs INTEGER NOT NULL);
   CREATE TABLE queue(ref TEXT PRIMARY KEY,actor TEXT,site TEXT,sid TEXT,event TEXT,
     stamp TEXT,payload TEXT,amount INTEGER,created INTEGER,state TEXT,
     UNIQUE(actor,site,event));
   CREATE TABLE work(ref TEXT PRIMARY KEY,kind TEXT,approvedAt INTEGER);
   CREATE TABLE audit(code TEXT,atMs INTEGER);
  `)
  const get=(q,...args)=>db.prepare(q).get(...args)
  const run=(q,...args)=>db.prepare(q).run(...args)
  const trace=code=>run('INSERT INTO audit VALUES (?,?)',code,now())
  // All these authorities are private test controls. No client inputs can set them.
  const f={policy:false,compatibility:'NOT_ASSESSED',identity:false,operator:'clerk',org:'labOrg',
    site:'labSite',member:true,read:true,write:true,offer:true,plan:'TEAM_OK',remaining:true,account:true,activated:true,
    siteOpen:true,network:true,revoked:false,knownRisk:false,release:'LAB_ONLY',withdrawn:false,
    channel:'UNVERIFIED_DIRECT',hardwareClaim:false,grant:true,revision:1,catalogue:1,mode:'team',
    installation:random(),serviceReady:true,
    supervisor:'owner',approverRole:'owner',approverCurrent:true,secondTerminal:true,
    separateVerification:true,approverSite:'labSite',approvalEpoch:1}
  for(const key of [keys.operator,keys.authority,keys.reviewer]){
    requireIt(key.type==='public' && key.asymmetricKeyType==='ec' &&
      key.asymmetricKeyDetails.namedCurve==='prime256v1')
  }
  const fingerprints=[keys.operator,keys.authority,keys.reviewer].map(fingerprint)
  requireIt(new Set(fingerprints).size===3)
  const stamp=()=>digest(wire([f.operator,f.org,f.site,f.installation,f.release,f.channel,
    f.revision,f.catalogue,f.mode,f.approvalEpoch,...fingerprints]))
  let high=now(),windowStart=now(),attempts=0
  function rate(){
    const t=now()
    requireIt(Number.isSafeInteger(t) && t>=high)
    high=t
    if(t-windowStart>=60000){windowStart=t;attempts=0}
    requireIt(++attempts<=60)
  }
  function eligible(){
    requireIt(f.policy===true && f.compatibility==='EXPLICIT_LIMITED' && f.identity===true &&
      f.member===true && f.account===true && f.activated===true && f.read===true &&
      f.write===true && f.offer===true && f.remaining===true && f.siteOpen===true &&
      ((f.mode==='team' && f.plan==='TEAM_OK') || (f.mode==='solo' && f.plan==='SOLO_OK' && f.operator==='owner')) && f.network===true &&
      f.revoked===false && f.knownRisk===false && f.release==='LAB_ONLY' && f.withdrawn===false &&
      f.grant===true && f.channel==='UNVERIFIED_DIRECT' && f.hardwareClaim===false &&
      f.serviceReady===true && f.separateVerification===true && ['team','solo'].includes(f.mode))
  }
  function reviewer(kind){
    requireIt(f.approverCurrent===true && f.approverRole==='owner' &&
      f.approverSite===f.site && f.secondTerminal===true)
    if(f.mode==='team')requireIt(f.supervisor!==f.operator)
    else requireIt(f.supervisor===f.operator && kind==='ORDER')
  }
  function session(sid){
    const row=get('SELECT * FROM session WHERE id=?',sid)
    requireIt(row && row.stamp===stamp() && row.untilMs>now())
    return row
  }
  function packet(type,parameters,untilMs){
    run('DELETE FROM challenge WHERE expires<=?',now())
    const nonce=random(), start=now()
    const b=[audience,type,nonce,stamp(),start,Math.min(untilMs,start+30000),parameters]
    requireIt(b[5]>start)
    run('INSERT INTO challenge VALUES (?,?,?)',nonce,JSON.stringify(b),b[5])
    return {id:nonce,bytes:wire(b)}
  }
  function action(sid,req){
    requireIt(Array.isArray(req) && closed.has(req[0]))
    const [op,event,a,b]=req
    if(op==='HOME'||op==='LIST'){
      requireIt(req.length===1)
      return [op]
    }
    if(op==='STATE'){
      requireIt(req.length===2 && intended(event))
      const row=get('SELECT * FROM queue WHERE ref=?',event)
      requireIt(row && row.sid===sid && row.stamp===stamp())
      return [op,event]
    }
    if(op==='QUOTE'){
      requireIt(req.length===3)
      return [op,event,a,cents(event,a),'XAF']
    }
    requireIt(open(req,4) && intended(event))
    if(op==='ORDER'){
      const due=cents(a,b)
      requireIt(due<=5000)
      return [op,event,a,b,due,'XAF']
    }
    requireIt(op==='NOTE' && f.mode==='team' && ['OM','MTN'].includes(a) &&
      Number.isSafeInteger(b) && b>0 && b<=5000)
    return [op,event,a,'deposit',b,'XAF']
  }
  function result(row){
    requireIt(row && row.stamp===stamp())
    const until=Math.min(row.created+180000,session(row.sid).untilMs)
    const state=row.state==='PENDING' && now()>=until?'EXPIRED':row.state
    return {ref:row.ref,state,reviewUntil:state==='PENDING'?until:null}
  }
  function insert(sid,body){
    const [op,event,,,amount]=body,stored=JSON.stringify(body)
    const old=get('SELECT * FROM queue WHERE actor=? AND site=? AND event=?',f.operator,f.site,event)
    if(old){
      requireIt(old.sid===sid && old.payload===stored && old.stamp===stamp())
      return result(old)
    }
    const since=now()-DAY
    for(const [where,key,max,count] of [['actor',f.operator,8000,5],['site',f.site,12000,8]]){
      const total=get('SELECT coalesce(sum(amount),0) AS amount,count(*) AS n FROM queue WHERE '+where+'=? AND created>?',key,since)
      requireIt(total.amount+amount<=max && total.n<count)
    }
    const ref=random()
    run('INSERT INTO queue VALUES (?,?,?,?,?,?,?,?,?,?)',ref,f.operator,f.site,sid,event,
        stamp(),stored,amount,now(),'PENDING')
    return result(get('SELECT * FROM queue WHERE ref=?',ref))
  }
  function review(ref,decision){
    requireIt(intended(ref) && ['ACCEPT','REJECT','HANDOFF'].includes(decision))
    const row=get('SELECT * FROM queue WHERE ref=?',ref)
    requireIt(result(row).state==='PENDING')
    const body=JSON.parse(row.payload)
    requireIt(['ORDER','NOTE'].includes(body[0]))
    reviewer(body[0])
    requireIt((f.mode==='solo')===(decision==='HANDOFF'))
    requireIt(JSON.stringify(action(row.sid,[body[0],body[1],body[2],body[0]==='ORDER'?body[3]:body[4]]))===row.payload)
    return [ref,f.operator,f.org,f.site,f.supervisor,body,f.catalogue,decision,row.created]
  }
  const permitted = fn => {
    try{rate();eligible();return fn()}catch{trace('DENY_START');return null}
  }
  // Private identity authority and separate supervisor see the full server reconstruction.
  const identity=()=>permitted(()=>packet('IDENTITY',[f.operator,f.org,f.site,
    f.installation,fingerprints[0],f.mode,f.release,f.channel,'NO_PAYMENT','NO_STOCK'],now()+30000))
  const bind=permit=>permitted(()=>{
    const row=get('SELECT * FROM mandate WHERE id=?',permit)
    requireIt(row && row.stamp===stamp())
    return packet('BIND',[permit,f.installation,fingerprints[0]],row.untilMs)
  })
  const start=(sid,req)=>permitted(()=>{
    const active=session(sid)
    return packet('OPERATE',[sid,req,action(sid,req)],active.untilMs)
  })
  const decide=(ref,decision)=>permitted(()=>packet('REVIEW',review(ref,decision),now()+30000))
  function complete(type,args) {
    if(type==='IDENTITY'){
      const permit=random()
      run('INSERT INTO mandate VALUES (?,?,?)',permit,stamp(),now()+30000)
      return {permit}
    }
    if(type==='BIND'){
      const row=get('DELETE FROM mandate WHERE id=? RETURNING *',args[0])
      requireIt(row && row.stamp===stamp() && now()<row.untilMs)
      const sid=random()
      run('INSERT INTO session VALUES (?,?,?)',sid,stamp(),now()+600000)
      return {sid}
    }
    if(type==='OPERATE'){
      const [sid,req,body]=args
      session(sid)
      requireIt(JSON.stringify(action(sid,req))===JSON.stringify(body))
      if(body[0]==='HOME')return {mode:'SUBMISSION_ONLY'}
      if(body[0]==='LIST')return {prices:catalogue,currency:'XAF'}
      if(body[0]==='QUOTE')return {quote:body[3],currency:'XAF'}
      if(body[0]==='STATE')return result(get('SELECT * FROM queue WHERE ref=?',body[1]))
      return insert(sid,body)
    }
    requireIt(type==='REVIEW')
    const [ref,,,,,body,,decision]=args
    requireIt(JSON.stringify(review(ref,decision))===JSON.stringify(args))
    const state=decision==='HANDOFF'?'RETRIEVED_NO_SALE':decision==='REJECT'?'REJECTED':body[0]==='ORDER'?'FOR_PREPARATION':'EVIDENCE_REQUIRED'
    requireIt(run("UPDATE queue SET state=? WHERE ref=? AND state='PENDING'",state,ref).changes===1)
    if(decision==='ACCEPT')run('INSERT INTO work VALUES (?,?,?)',ref,state,now())
    return decision==='HANDOFF'?{state,publicQuote:body.slice(2)}:{state}
  }
  function finish(endpoint,reply){
    if(!reply || !intended(reply.id)){
      try{rate()}catch{trace('DENY_RATE');return null}
      trace('DENY_INVALID')
      return null
    }
    db.exec('BEGIN IMMEDIATE')
    try{
      const row=get('DELETE FROM challenge WHERE id=? RETURNING b',reply.id)
      db.exec('SAVEPOINT business')
      try{
        rate();eligible()
        requireIt(row && Object.keys(reply).sort().join(',')==='id,signature' &&
          Buffer.isBuffer(reply.signature) && reply.signature.length<=80)
        const [domain,type,id,context,start,end,args]=JSON.parse(row.b)
        requireIt(domain===audience && type===endpoint && id===reply.id && context===stamp() &&
          now()>=start && now()<end)
        const key=type==='IDENTITY'?keys.authority:type==='REVIEW'?keys.reviewer:keys.operator
        requireIt(verify('sha256',Buffer.from(row.b),key,reply.signature))
        const result=complete(type,args)
        trace('ALLOW_'+type)
        db.exec('RELEASE business;COMMIT')
        return result
      }catch{
        db.exec('ROLLBACK TO business;RELEASE business')
        trace('DENY_PROOF')
        db.exec('COMMIT')
        return null
      }
    }catch(e){db.exec('ROLLBACK');throw e}
  }
  // Test controller only. Every change permanently retires the previous grant generation.
  function change(name,value){
    requireIt(Object.hasOwn(f,name) && name!=='revision')
    f[name]=value
    f.revision++
    db.exec("UPDATE queue SET state='VOID' WHERE state='PENDING';DELETE FROM session;DELETE FROM mandate;DELETE FROM challenge")
    trace('REVISION')
  }
  function totals(){
    return {queued:get('SELECT count(*) n FROM queue').n,work:get('SELECT count(*) n FROM work').n,
      accepted:get("SELECT count(*) n FROM audit WHERE code LIKE 'ALLOW_%'").n,
      denied:get("SELECT count(*) n FROM audit WHERE code LIKE 'DENY_%'").n}
  }
  return {change,identity,bind,start,decide,finish,totals,dispose:()=>db.close()}
}
