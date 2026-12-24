export function select(rows,kind,q,now){
 return rows.filter(p=>['tv','radio','replay'].includes(p.kind)&&(!kind||kind===p.kind)&&Date.parse(p.valid_until)>now&&/^https:\/\//.test(p.url)&&p.name.toLowerCase().includes(q.trim().toLowerCase()))
}