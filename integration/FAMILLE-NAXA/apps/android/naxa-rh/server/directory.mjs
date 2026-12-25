// Read-only HR directory boundary. Authenticate and resolve current grants on
// every request. Repository rows must carry the scope obtained from the database.
const id = v => typeof v === 'string' && /^[A-Za-z0-9][A-Za-z0-9_.:-]{0,127}$/.test(v);
const respond = (code, data = {}) => Response.json(data, {status:code,headers:{'cache-control':'no-store'}});
export function directoryHandler({authenticate, membership, list}) {
  if (![authenticate,membership,list].every(x=>typeof x==='function')) throw Error('Missing authority');
  return async request => {
    try {
      const url = new URL(request.url);
      const match = /^\/v1\/organizations\/([^/]+)\/directory$/.exec(url.pathname);
      if (!match || !id(match[1]) || url.search) return respond(404);
      if (request.method !== 'POST') return respond(405);
      const organization = match[1];
      const token = /^Bearer ([^\s,]{1,8192})$/.exec(request.headers.get('authorization')||'');
      if (!token) return respond(401);
      const principal = await authenticate(token[1]);
      if (principal?.active!==true || !id(principal.subject) || !id(principal.session)) return respond(401);
      if (principal.organization !== organization) return respond(403);
      if (request.headers.get('content-type')?.split(';')[0].trim() !== 'application/json') return respond(415);
      const chunks = []; let size=0;
      for await (const chunk of request.body ?? []) {
        if ((size += chunk.length)>4096) return respond(413);
        chunks.push(chunk);
      }
      let data;
      try {data=JSON.parse(Buffer.concat(chunks).toString('utf8'))} catch {return respond(400)}
      if (!id(data?.site) || Object.keys(data).length!==1) return respond(400);
      const {site} = data;
      const permit = async () => {
        const m = await membership({subject:principal.subject,organization,site,session:principal.session});
        return m?.active===true && m.readDirectory===true && m.organization===organization &&
          m.site===site && m.subject===principal.subject && id(m.member) ? m.member : null;
      };
      const member = await permit();
      if (!member) return respond(403);
      const rows = await list({organization,site,member,limit:1001});
      if (!Array.isArray(rows) || rows.length>1000) return respond(503);
      const seen = new Set();
      const entries = rows.map(r=>{
        if(r.organization!==organization||r.site!==site||!id(r.id)||seen.has(r.id)||
           typeof r.displayName!=='string'|| !r.displayName.trim() || r.displayName.length>180)
          throw Error('Invalid row');
        seen.add(r.id);
        return {id:r.id,displayName:r.displayName};
      });
      const fresh=await authenticate(token[1]);
      if (fresh?.active!==true||fresh.session!==principal.session||fresh.subject!==principal.subject||
          fresh.organization!==organization||await permit()!==member) return respond(403);
      return respond(200,{organization,site,member,entries});
    } catch {return respond(503)}
  };
}
