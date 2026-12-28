// Services only. Input must come from a fresh, verified Services session and
// entitlement lookup, never from a caller-provided JSON document or JWT claims alone.
const uuid=x=>typeof x==='string'&&/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/.test(x)
export function forSession(session,access,registry) {
 const deny=()=>({principal:null,connected_card_programs:[]})
 const a=session?.account
 if(session?.app_code!=='naxa-services'||session.require_password_change!==false||
    session.valid!==true||a?.role_code!=='promoter'||!uuid(a.member_id)||!uuid(a.organization_id)||
    !Array.isArray(a.active_site_ids)||!Array.isArray(registry)||access?.organization_id!==a.organization_id||
    access?.state!=='active'||access.paid_access!==true||access.card_entitlement!==true)return deny()
 const programs=[]
 const keys=new Set()
 for(const p of registry){
    if(!p||p.enabled!==true||p.org!==a.organization_id||!uuid(p.program)||!uuid(p.site)||
        !a.active_site_ids.includes(p.site)||!['points','visits','frequency','spend'].includes(p.code))continue
    const key=p.site+':'+p.code
    if(keys.has(key)||programs.some(r=>r.site===p.site&&r.program===p.program))return deny()
    keys.add(key)
    programs.push({code:p.code,site:p.site,program:p.program})
 }
 if(!programs.length)return deny()
 return {connected_card_programs:programs,principal:{app:'naxa-services',org:a.organization_id,
    role:a.role_code,actor:a.member_id,sites:[...new Set(programs.map(r=>r.site))],planAllowed:true,
    grants:programs.map(({site,program})=>({site,program}))}}
}
