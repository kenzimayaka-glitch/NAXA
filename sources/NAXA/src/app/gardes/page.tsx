"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useLanguage, translate } from "@/components/LanguageDocumentSync";
import { dutyPeriod, type PharmacieGardeCard } from "@/components/gardes/PharmaciesGardeListe";

type Duty = PharmacieGardeCard & {start:string;end:string;lat:number|null;lng:number|null};
export default function Gardes() {
  const locale=useLanguage();
  const t=(s:string)=>translate(s,locale);
  const [items,setItems]=useState<Duty[]|null>(null);
  const [query,setQuery]=useState("");
  const [failed,setFailed]=useState(false);
  const [retry,setRetry]=useState(0);
  useEffect(()=>{
    let alive=true;
    let timer:number;
    const controller=new AbortController();
    async function refresh(){
      try {
        const response=await fetch("/api/pharmacies/gardes",{cache:"no-store",signal:controller.signal});
        if(!response.ok) throw Error();
        const result=await response.json();
        if(!result.ok || !Array.isArray(result.pharmacies)) throw Error();
        if(alive){
          const now=Date.now();
          setItems(result.pharmacies.filter((r:Duty)=> Date.parse(r.start)<=now && now<Date.parse(r.end)));
          setFailed(false);
        }
      } catch {
        if(alive){ setItems([]);setFailed(true); }
      } finally { if(alive) timer=window.setTimeout(refresh,60000); }
    }
    void refresh();
    return ()=>{alive=false; controller.abort();window.clearTimeout(timer)};
  },[retry]);
  const clean=(s:string)=>s.toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g,"").trim();
  const visible=items?.filter(row=>clean([row.nom,row.quartier,row.ville].join(" ")).includes(clean(query)))??[];
  return <main className="mx-auto max-w-4xl space-y-4 px-4 py-6 pb-32">
    <Link className="font-bold underline" href="/">{t("Accueil")}</Link>
    <header className="rounded-3xl bg-[#0B3D26] p-6 text-white">
      <h1 className="text-2xl font-bold">{t("Pharmacies de garde au Cameroun")}</h1>
      <p className="mt-2">{t("Appelez avant de vous déplacer.")}</p>
    </header>
    <input type="search" value={query} aria-label={t("Ville, quartier ou pharmacie")} placeholder={t("Ville, quartier ou pharmacie")} onChange={e=>setQuery(e.target.value)} className="min-h-12 w-full rounded-xl border p-3"/>
    <div role="status">{failed?<button className="py-3 underline" onClick={()=>setRetry(n=>n+1)}>{t("Planning de garde indisponible")} · {t("Réessayer")}</button>:!items?t("Vérification des gardes…"):!items.length?t("Aucune garde vérifiée en cours."):!visible.length?t("Aucune garde pour cette recherche."):null}</div>
    {Array.from(new Set(visible.map(row=>row.ville))).map(city=><section key={city??"unknown"}>
      <h2 className="mb-2 text-xl font-bold">{city}</h2>
      <ul className="grid gap-3 sm:grid-cols-2">{visible.filter(row=>row.ville===city).map(row=>{
        const number=row.telephone?.replace(/^\+?237/,"");
        return <li className="rounded-2xl border p-4" key={row.id}>
          <h3 className="font-bold">{row.nom}</h3><p>{row.quartier}</p>
          <p className="text-sm">{dutyPeriod(row, locale)}</p>
          {number && /^[26]\d{8}$/.test(number)?<a className="block py-3 font-bold underline" dir="ltr" href={"tel:+237"+number}>+237 {number}</a>:<p>{t("Téléphone non renseigné")}</p>}
          {row.lat!=null && row.lng!=null && Math.abs(row.lat)<=90 && Math.abs(row.lng)<=180 && (row.lat!==0||row.lng!==0) && <a className="underline" href={"https://www.google.com/maps/dir/?api=1&destination="+row.lat+","+row.lng}>{t("Itinéraire")}</a>}
        </li>})}</ul>
    </section>)}
  </main>;
}
