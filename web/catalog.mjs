// Preserve the server's existing catalogue scope. An optional, trusted per-content
// classification may narrow it, never add a URL or an item absent from that catalogue.
function allowed(p,now,policy){
 if(!p||typeof p.name!=='string'||!p.name.trim()||!['tv','radio','replay'].includes(p.kind)||
  typeof p.url!=='string'||!/^https:\/\//.test(p.url)||!(Date.parse(p.valid_until)>now))return false
 try{const url=new URL(p.url);if(!url.hostname||url.username||url.password)return false}catch{return false}
 if(p.revoked===true||p.free===false)return false
 if(policy===undefined)return p.minimum_age===undefined||p.minimum_age===0
 if(!policy||typeof p.id!=='string'||!p.id||!Array.isArray(policy.grants))return false
 const matches=policy.grants.filter(g=>g?.id===p.id)
 if(matches.length!==1)return false
 const grant=matches[0]
 if(grant.free!==true||grant.revoked!==false||!(Date.parse(grant.valid_until)>now)||
  !Number.isInteger(grant.minimum_age)||grant.minimum_age<0||grant.minimum_age>18)return false
 const rating=p.minimum_age===undefined?grant.minimum_age:p.minimum_age
 if(!Number.isInteger(rating)||rating<0||rating>18)return false
 const minimum=Math.max(grant.minimum_age,rating)
 if(minimum===0)return true
 if(!Number.isSafeInteger(policy.age_limit)||policy.age_limit<minimum||policy.age_limit>18)return false
 return minimum<18||(policy.adult_verified===true&&Date.parse(policy.unlocked_until)>now)
}
export function select(rows,kind,q,now,policy){
 if(!Array.isArray(rows))return []
 return rows.filter(p=>allowed(p,now,policy)&&(!kind||kind===p.kind)&&p.name.toLowerCase().includes(q.trim().toLowerCase()))
}
export function sameProgramme(item,rows,now,policy){
 if(!item?.id||!Array.isArray(rows))return null
 const matches=rows.filter(r=>r?.id===item.id)
 if(matches.length!==1)return null
 const row=matches[0]
 if(!allowed(row,now,policy)||row.kind!==item.kind||row.url!==item.url||row.stage_open!==item.stage_open)return null
 return row
}
