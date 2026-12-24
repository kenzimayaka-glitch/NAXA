export const scheduleSource="https://mboapharma.cm/pharmacies-de-garde-du-jour/";
const localDay=(now:Date)=>new Date(now.getTime()+3600000).toISOString().slice(0,10);
const plain=(s:string)=>s.replace(/<[^>]{0,300}>/g," ").replace(/&#0*39;|&rsquo;/g,"’")
  .replace(/&amp;/g,"&").replace(/&nbsp;|📌|📍/gu," ").replace(/\s+/g," ").trim().slice(0,170);
const localDate=(year:number,month:number,day:number,hour:number)=>{
  const d=new Date(Date.UTC(year,month-1,day,hour)-3600000);
  const parts=localDay(d).split("-").map(Number);
  return parts[0]===year && parts[1]===month && parts[2]===day ? d : null;
};
export function parseDuty(page:string,now:Date) {
  if(page.length>1500000) return [];
  const html=page.replace(/\s+/g," ").replace(/class=["']?(mbp-[\w-]+)["']?/g,"class=$1");
  const day=new Intl.DateTimeFormat("fr-FR",{timeZone:"Africa/Douala",day:"numeric",month:"long",year:"numeric"});
  const header=html.match(/class=mbp-garde-header>(.{1,180}?)<\/div>/)?.[1]??"";
  const edition=plain(header).replace(/\b0([1-9]) (?=[a-zéû])/i,"$1 ");
  const yesterday=new Date(+now-86400000);
  const current=edition.endsWith(" "+day.format(now));
  if(!current && !edition.endsWith(" "+day.format(yesterday))) return [];
  const result=[];
  const ids=new Set<string>();
  for(const zone of html.split("class=mbp-garde-city>").slice(1,40)) {
    const city=plain(zone.split("<span")[0]).split("(")[0].trim();
    const m=zone.match(/class=mbp-periode>[^<]{0,48}?(\d{1,2})\/(\d{1,2}) au (\d{1,2})\/(\d{1,2})\/(\d{4})([^<]{0,40})<\/p>/);
    if(!city || !m) continue;
    const times=m[6].match(/\((\d{1,2})h\s*→\s*(\d{1,2})h\)/);
    if((m[6].trim()&&!times) || (times && (+times[1]>23 || +times[2]>23))) continue;
    const start=localDate(+m[5]-Number(+m[2]>+m[4]),+m[2],+m[1],Number(times?.[1]??0));
    const end=localDate(+m[5],+m[4],+m[3],Number(times?.[2]??0));
    if(!start || !end || now<start || now>=end || +end- +start>14*86400000) continue;
    // Before a new edition appears, accept only an explicit overnight shift
    // which began on the previous edition's day and ends today.
    if(!current && (!times || localDay(start)!==localDay(yesterday) ||
      localDay(end)!==localDay(now) || +end- +start>86400000)) continue;
    const periode=plain(m[0].split(">")[1]);
    for(const card of zone.split("class=mbp-pharm-card>").slice(1,120)) {
      const nom=plain(card.match(/class=mbp-pharm-nom>(.{1,250}?)<\/p>/)?.[1]?.replace(/<small.*?<\/small>/,"")??"");
      const quartier=plain(card.match(/class=mbp-pharm-adresse>(.{1,250}?)<\/p>/)?.[1]??"");
      const telephone=card.match(/href=["']?tel:(?:\+?237)?([26]\d{8})(?!\d)/)?.[1]??null;
      if(!nom || !quartier) continue;
      const id="published-"+[city,nom,quartier].map(encodeURIComponent).join("-");
      if(ids.has(id)) continue;
      ids.add(id);
      result.push({id,nom,ville:city,quartier,telephone,autresTelephones:[],imageUrl:null,periode,
        start:start.toISOString(),end:end.toISOString(),gardeVerifieeLe:now.toISOString(),
        publisher:"MboaPHARMA",source:scheduleSource,external:true,lat:null,lng:null,region:null});
    }
  }
  return result;
}

type Snapshot={ fetched:Date; rows:ReturnType<typeof parseDuty> };
let snapshot:Snapshot|undefined;
let pending:Promise<Snapshot|undefined>|undefined;

async function refresh(now:Date):Promise<Snapshot|undefined> {
  try {
    const response=await fetch(scheduleSource,{cache:"no-store",redirect:"error",signal:AbortSignal.timeout(6500)});
    if(!response.ok || !response.headers.get("content-type")?.includes("text/html"))return;
    const html=await response.text();
    if(!html.includes("mbp-garde-header")) return;
    // Never extend a withdrawn schedule by substituting a previous non-empty result.
    return {fetched:now,rows:parseDuty(html,now)};
  } catch { return; }
}

export async function publishedDuty(now:Date) {
  const valid=(s:Snapshot|undefined,ms:number)=>!!s && localDay(s.fetched)===localDay(now) &&
    +now>=+s.fetched && +now- +s.fetched<ms;
  if(!valid(snapshot,300000) || !snapshot?.rows.some(item=>Date.parse(item.end)>+now)) {
    pending ??= refresh(now).finally(()=>{ pending=undefined; });
    const updated=await pending;
    if(updated) snapshot=updated;
  }
  if(!snapshot || !valid(snapshot,900000))return [];
  return snapshot.rows.filter(item=>Date.parse(item.start)<=+now && +now<Date.parse(item.end));
}
