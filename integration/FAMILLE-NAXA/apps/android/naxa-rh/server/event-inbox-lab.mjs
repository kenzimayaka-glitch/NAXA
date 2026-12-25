// Isolated reference inbox after verification by a trusted transport.
// No webhook, employee account creation, pay calculation or outbound request.
import {DatabaseSync} from 'node:sqlite';
const id=s=>typeof s==='string'&&/^[A-Za-z0-9][A-Za-z0-9_-]{0,95}$/.test(s);
const day=d=>typeof d==='string'&&/^\d{4}-\d{2}-\d{2}$/.test(d)&&Number.isFinite(Date.parse(d))&&new Date(d).toISOString().slice(0,10)===d;
const exact=(o,fields)=>o&&Object.getPrototypeOf(o)===Object.prototype&&Object.keys(o).length===fields.length&&fields.every(k=>Object.hasOwn(o,k));
function envelope(e){
  if(!exact(e,['event_id','type','schema_version','producer','occurred_at','tenant_link_id','subject_ref',
      'correlation_id','causation_id','idempotency_key','sequence','payload'])||
      e.schema_version!==1||!Number.isSafeInteger(e.sequence)||e.sequence<1||
      typeof e.event_id!=='string'||!/^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/.test(e.event_id)||
      ![e.tenant_link_id,e.subject_ref,e.correlation_id,e.causation_id,e.idempotency_key].every(id)||
      typeof e.occurred_at!=='string'||!Number.isFinite(Date.parse(e.occurred_at))||
      new Date(e.occurred_at).toISOString()!==e.occurred_at)return null;
  const p=e.payload;
  if(e.producer==='jobly'){
    if(e.type==='employment.offer.accepted'&&exact(p,['request_ref','authorization_ref'])&&
       id(p.request_ref)&&id(p.authorization_ref))return 'pending_hr_review';
    if(e.type==='employment.offer.withdrawn'&&exact(p,[]))return 'withdrawn';
  }
  if(e.producer==='erp'&&e.type==='work.activity.recorded'&&exact(p,['date','minutes'])&&
     day(p.date)&&Number.isSafeInteger(p.minutes)&&p.minutes>0&&p.minutes<=1440)return 'pending_time_review';
  return null;
}
export function openReferenceInbox({filename,verify,clock=Date.now,interrupt=()=>{}}){
  if(process.env.GITHUB_ACTIONS!=='true'||process.env.GITHUB_REPOSITORY!=='kenzimayaka-glitch/NAXA'||typeof verify!=='function')
    throw Error('ISOLATED_ONLY');
  const db=new DatabaseSync(filename);
  db.exec(`CREATE TABLE IF NOT EXISTS incoming(
    tenant TEXT,site TEXT,producer TEXT,link TEXT,subject TEXT,seq INTEGER,eid TEXT,idem TEXT,
    body TEXT,status TEXT,PRIMARY KEY(tenant,site,producer,link,subject,seq),
    UNIQUE(tenant,site,producer,link,eid),UNIQUE(tenant,site,producer,link,idem))`);
  function authorized(token,e){
    const g=verify(token);
    if(g?.active!==true||g.revokedAt!=null||g.enabled!==true||!id(g.tenant)||!id(g.site)||g.link!==e.tenant_link_id||
       g.producer!==e.producer||!Number.isSafeInteger(g.expires)||g.expires<=clock()||
       !Array.isArray(g.types)||!g.types.includes(e.type))return null;
    return [g.tenant,g.site,g.producer,g.link];
  }
  function receive(token,e){
    const status=envelope(e);
    if(!status)return 400;
    const key=authorized(token,e);
    if(!key)return 403;
    // Stable form excludes object ordering, includes all validated payload fields.
    const body=JSON.stringify(e,(_,v)=>v&&typeof v==='object'?Object.fromEntries(Object.keys(v).sort().map(k=>[k,v[k]])):v);
    let committed=false;
    db.exec('BEGIN IMMEDIATE');
    try{
      const prior=db.prepare('SELECT body FROM incoming WHERE tenant=? AND site=? AND producer=? AND link=? AND (eid=? OR idem=?)')
        .all(...key,e.event_id,e.idempotency_key);
      if(prior.length){
        if(JSON.stringify(authorized(token,e))!==JSON.stringify(key))return 403;
        return prior.length===1&&prior[0].body===body?200:409;
      }
      const last=db.prepare('SELECT seq,status,body FROM incoming WHERE tenant=? AND site=? AND producer=? AND link=? AND subject=? ORDER BY seq DESC LIMIT 1')
        .get(...key,e.subject_ref);
      if(e.sequence!==(last?.seq??0)+1||
          (e.producer==='jobly'&&(last?last.status!=='pending_hr_review'||status!=='withdrawn':status!=='pending_hr_review')))return 409;
      if(last&&JSON.parse(last.body).occurred_at>e.occurred_at)return 409;
      // Review pending time by civil day, even when separate requests use different IDs.
      if(e.producer==='erp'){
        const total=db.prepare(`SELECT coalesce(sum(json_extract(body,'$.payload.minutes')),0) AS minutes
          FROM incoming WHERE tenant=? AND site=? AND producer=? AND link=? AND subject=?
          AND json_extract(body,'$.payload.date')=?`).get(...key,e.subject_ref,e.payload.date);
        if(total.minutes+e.payload.minutes>1440)return 409;
      }
      db.prepare('INSERT INTO incoming VALUES(?,?,?,?,?,?,?,?,?,?)')
        .run(...key,e.subject_ref,e.sequence,e.event_id,e.idempotency_key,body,status);
      interrupt();
      if(JSON.stringify(authorized(token,e))!==JSON.stringify(key))return 403;
      db.exec('COMMIT');
      committed=true;
      return 202;
    } finally {
      if(!committed)db.exec('ROLLBACK');
    }
  }
  // Aggregate pending ERP minutes only. No payroll entry or automatic approval.
  function timeReview(token,{subject,from,until}={}){
    if(!id(subject)||!day(from)||!day(until)||until<=from||
       (Date.parse(until)-Date.parse(from))/86400000>366)return {status:400};
    const access=()=>{
      const grant=verify(token);
      if(!grant||grant.active!==true||grant.enabled!==true||grant.revokedAt!=null||
         grant.producer!=='erp'||!id(grant.link)||!id(grant.tenant)||!id(grant.site)||
         !Number.isSafeInteger(grant.expires)||grant.expires<=clock()||
         !Array.isArray(grant.timeReviewSubjects)||!grant.timeReviewSubjects.includes(subject)||
         !Array.isArray(grant.types)||!grant.types.includes('work.activity.recorded'))return null;
      return [grant.tenant,grant.site,grant.link];
    };
    const key=access();
    if(!key)return {status:403};
    const days=db.prepare(`SELECT json_extract(body,'$.payload.date') AS day,
       sum(json_extract(body,'$.payload.minutes')) AS minutes,count(*) AS entries
       FROM incoming WHERE producer='erp' AND tenant=? AND site=? AND link=? AND subject=?
       AND status='pending_time_review' AND json_extract(body,'$.payload.date')>=?
       AND json_extract(body,'$.payload.date')<? GROUP BY 1 ORDER BY 1`).all(...key,subject,from,until);
    if(JSON.stringify(access())!==JSON.stringify(key))return {status:403};
    return {status:200,subject,from,until,days,totalMinutes:days.reduce((n,d)=>n+d.minutes,0),approved:false};
  }
  return {receive,timeReview,close:()=>db.close()};
}
