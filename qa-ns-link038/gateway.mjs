// HTTP contract for the isolated Services adapter. No production credentials or endpoints.
import {createHash,randomUUID} from 'node:crypto'
import QRCode from 'qrcode'
const digest=x=>createHash('sha256').update(x).digest('hex')
const uuid=x=>typeof x==='string' && /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/.test(x)
const fail=(status=403)=>{throw Object.assign(new Error('denied'),{http:status})}
const ops=['poster','read','earn','redeem']
const publicOps=['preview','join','refresh','stop','leave']
export function cards({pool,origin,authorize}){
 const secure=new URL(origin).protocol==='https:'
 if(!secure&&!/^http:\/\/127\.0\.0\.1:\d+$/.test(origin))fail()
 const cookieName=secure?'__Host-nsCard':'labCard'
 const limits=new Map()
 return async (req,res)=>{
    res.setHeader('Cache-Control','no-store')
    res.setHeader('Content-Type','application/json')
    const send=(status,data)=>{res.statusCode=status;res.end(JSON.stringify(data))}
    let db
    try{
      if(req.method!=='POST'||!/^application\/json(?:;|$)/i.test(req.headers['content-type']||''))fail(400)
      let raw=''
      for await(const part of req){raw+=part;if(raw.length>4096)fail(413)}
      const b=JSON.parse(raw),op=b.action,staff=ops.includes(op)
      if(b.app!=='naxa-services'||(!staff&&!publicOps.includes(op)))fail(400)
      let principal,owner
      if(staff){
        principal=await authorize(req.headers.authorization)
        if(!principal||principal.app!==b.app||principal.role!=='promoter'||principal.planAllowed!==true||principal.org!==b.org||!Array.isArray(principal.sites)||!principal.sites.includes(b.site)||!Array.isArray(principal.grants)||!principal.grants.some(g=>g.site===b.site&&g.program===b.program)||!uuid(b.program)||!uuid(principal.actor))fail()
      }else{
        if(req.headers.origin!==origin||!uuid(b.invite))fail()
        const ip=req.socket.remoteAddress,minute=Math.floor(Date.now()/60000)
        if(limits.get(ip)?.minute!==minute)limits.set(ip,{minute,n:0})
        if(++limits.get(ip).n>90)fail(429)
        let token=req.headers.cookie?.split(/; */).find(v=>v.startsWith(cookieName+'='))?.split('=')[1]
        if(!uuid(token)){
          if(op!=='preview')fail()
          token=randomUUID()
          res.setHeader('Set-Cookie',cookieName+'='+token+'; HttpOnly; SameSite=Strict; Path=/; Max-Age=2592000'+(secure?'; Secure':''))
        }
        owner=digest(token)
      }
      db=await pool.connect()
      const q=async(sql,args=[])=>(await db.query(sql,args)).rows
      await q('begin')
      await q("set local statement_timeout='5s'")
      const [p]=await q('select i.*, (p.active and i.active) as eligible from card_qa.invite i join public.ns_loyalty_programs p on p.id=i.program and p.org_id=i.org where '+(staff?'i.org=$1 and i.site=$2 and i.program=$3':'i.token=$1')+' for share of i,p',staff?[b.org,b.site,b.program]:[b.invite])
      if(!p||(!p.eligible&&(staff||op==='join')))fail(404)
      const profile={brand:p.brand,site:p.location,program:p.label,revision:p.revision,target:p.target,unit:p.unit_xaf,metric:p.metric,days:p.days,benefit:p.benefit}
      const finish=async data=>{await q('commit');send(200,data)}
      if(op==='poster')return await finish({...profile,url:origin+'/card/#'+p.token})
      if(staff){
        if(!uuid(b.card))fail(400)
        await q("select set_config('lab.actor',$1,true),set_config('lab.site',$2,true)",[principal.actor,b.site])
      }else await q('select pg_advisory_xact_lock(hashtextextended($1,0))',[owner+p.token])
      let [m]=await q('select * from card_qa.pass where invite=$1 and '+(staff?'id':'owner_hash')+'=$2 for update',[p.token,staff?b.card:owner])
      if(op==='preview'&&!m){
        if(!p.eligible)fail(404)
        return await finish(profile)
      }
      if(op==='join'){
        if(b.accept!==true||b.revision!==p.revision||typeof b.reminders!=='boolean')fail(400)
        if(!m){
          ;[m]=await q('insert into card_qa.pass(invite,owner_hash,revision) values($1,$2,$3) returning *',[p.token,owner,p.revision])
          await q('insert into public.ns_customers(id,org_id,site_id) values($1,$2,$3)',[m.id,p.org,p.site])
          await q("insert into card_qa.choice(holder,revision,channel,granted) values($1,$2,'member',true),($1,$2,'card',$3)",[m.id,p.revision,b.reminders])
        }
      }
      if(!m)fail(404)
      if(!staff && (op==='leave'||op==='stop')){
        for(const channel of (op==='leave'?['card','member']:['card'])){
          await q('insert into card_qa.choice(holder,revision,channel,granted) select $1::uuid,$2::bigint,$3,false where (select granted from card_qa.choice where holder=$1 and channel=$3 order by seq desc limit 1) is true',[m.id,m.revision,channel])
        }
        if(op==='leave'){
          await q('update card_qa.pass set revoked=now() where id=$1 and revoked is null',[m.id])
          return await finish({...profile,closed:true})
        }
      }
      if(m.revoked){if(staff||op==='join')fail(410);return await finish({...profile,closed:true})}
      if(!p.eligible||m.revision!==p.revision){
        if(staff||op==='join')fail(409)
        // Keep withdrawal possible after a change of terms or a suspension.
        const [choice]=await q("select granted from card_qa.choice where holder=$1 and channel='card' order by seq desc limit 1",[m.id])
        return await finish({...profile,withdrawalOnly:true,reminders:choice?.granted===true})
      }
      if(op==='earn'){
        if(!['sale','order'].includes(b.kind)||!uuid(b.source)||b.confirm!==true)fail(400)
        await q('select card_qa.bind_credit($1,$2,$3,$4,$5,$6,true)',[p.org,p.site,p.program,m.id,b.kind,b.source])
      }
      const state=async()=>{
        const [row]=await q('select * from card_qa.balance($1,$2,$3,$4,$5,$6,$7,$8,(select count(*) from card_qa.use_log where holder=$4))',[p.org,p.site,p.program,m.id,p.metric,p.unit_xaf,p.target,p.days])
        const [used]=await q('select count(*) used from card_qa.use_log where holder=$1',[m.id])
        return {...row,...used}
      }
      await q('select source_id from card_qa.credit where holder=$1 order by source_id for update',[m.id])
      let snapshot=await state()
      if(op==='redeem'){
        if(!uuid(b.request)||b.confirm!==true)fail(400)
        const [prior]=await q('select * from card_qa.use_log where id=$1',[b.request])
        if(prior){if(prior.holder!==m.id||prior.actor!==principal.actor||prior.cycle!==b.cycle)fail(409)}
        else{
          if(BigInt(snapshot.available)<1n||b.cycle!==String(BigInt(snapshot.used)+1n))fail(409)
          await q('insert into card_qa.use_log(id,holder,actor,cycle) values($1,$2,$3,$4)',[b.request,m.id,principal.actor,b.cycle])
          snapshot=await state()
        }
      }
      const [choice]=await q("select granted from card_qa.choice where holder=$1 and channel='card' order by seq desc limit 1",[m.id])
      const history=await q("select kind,stamp,amount from (select 'earn' kind,issued as stamp,amount from card_qa.credit where holder=$1 union all select 'reverse',t.recorded,t.amount from card_qa.correction t join card_qa.credit c using(org,site,program,kind,source_id) where c.holder=$1 union all select 'used',used,0 from card_qa.use_log where holder=$1) x order by stamp desc limit 20",[m.id])
      const view={...profile,...snapshot,history,card:m.id,reminders:choice?.granted===true}
      if(!staff)view.qr=await QRCode.toDataURL('NSC1:'+m.id,{margin:4,width:320})
      await finish(view)
    }catch(error){
      if(!error.http)console.error('SQL status',error.code||'unknown');if(db)await db.query('rollback').catch(()=>{})
      send(error.http||(['22023','P0002','42501','23505'].includes(error.code)?409:400),{error:'unavailable'})
    }finally{db?.release()}
 }
}
