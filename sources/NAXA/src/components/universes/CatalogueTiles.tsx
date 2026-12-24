"use client";
import { useEffect, useRef, useState } from "react";
import { translate,useLanguage } from "@/components/LanguageDocumentSync";

const covers={
  "parapharmacie":[["Soins de la peau",5],["Hygiène",6]],
  "bebe-maman":[["Bébé",8],["Maternité",7]],
  "examens":[["Analyses",1],["Bilans",2]],
  "prestations":[["Soins",9],["Consultation",3]]
} as const;
type Entry={name:string;photo_url?:string|null;description?:string|null;partner_name?:string|null;price_fcfa?:number|null;available_quantity?:number};
export function CatalogueTiles({universe,rows,choose}:{universe:keyof typeof covers;rows:Entry[];choose?:(q:string)=>void}) {
  const lang=useLanguage();
  const t=(s:string)=>translate(s,lang);
  const dialog=useRef<HTMLDialogElement>(null);
  const [details,setDetails]=useState<Entry|null>(null);
  const [failed, setFailed] = useState<Set<string>>(() => new Set());
  const fail = (url: string) => setFailed(old => new Set(old).add(url));
  const [preview, setPreview] = useState(false);
  const stale = !!details && (preview ? rows.length > 0 : !rows.includes(details));
  useEffect(() => {
    if (!stale) return;
    dialog.current?.close();
    setDetails(null);
  }, [stale]);
  const tiles:Entry[]=rows.length?rows.slice(0,8):covers[universe].map(([name])=>({name}));
  return <>
    <div className="my-4 grid grid-cols-2 gap-3 md:grid-cols-4">
      {tiles.map((row,i)=><button key={i} type="button" className="overflow-hidden rounded-2xl border bg-white text-start shadow-sm"
        onClick={()=>{setPreview(!rows.length);setDetails(row);dialog.current?.showModal()}}>
        <img className="aspect-[4/3] w-full object-cover" onError={row.photo_url&&!failed.has(row.photo_url)?()=>fail(row.photo_url!):undefined} referrerPolicy="no-referrer" src={row.photo_url&&!failed.has(row.photo_url)?row.photo_url:"/catalogues/photo_"+covers[universe][i%2][1]+".jpg"} alt=""/>
        {(!row.photo_url||failed.has(row.photo_url))&&<small className="px-3 text-gray-600">{t("Illustration")}</small>}
        <strong className="block p-3">{rows.length?row.name:t(row.name)}</strong>
        {row.price_fcfa!=null&&<span className="block px-3 pb-3">{row.price_fcfa.toLocaleString(lang)} FCFA</span>}
      </button>)}
    </div>
    <dialog ref={dialog} className="m-auto w-[90%] max-w-md rounded-3xl p-5 backdrop:bg-black/50">
      <button className="mb-4 min-h-11" type="button" onClick={()=>dialog.current?.close()}>{t("Fermer")}</button>
      {details&&!stale&&<section className="space-y-3">
        {details.photo_url&&!failed.has(details.photo_url)&&<img referrerPolicy="no-referrer" onError={()=>fail(details.photo_url!)} className="mx-auto h-44 object-contain" src={details.photo_url} alt={details.name}/>}
        <h2 className="text-xl font-bold">{rows.length?details.name:t(details.name)}</h2>
        {!rows.length?<p>{t("Aucune offre disponible actuellement.")}</p>:<>
          <p>{details.partner_name}</p><p>{details.description}</p>
          <p>{details.price_fcfa!=null?details.price_fcfa.toLocaleString(lang)+" FCFA":t("Tarif à confirmer")}</p>
          {details.available_quantity!=null&&<p>{details.available_quantity>0?t("En stock"):t("En rupture")} · {Math.max(0,details.available_quantity)}</p>}
          {choose?<button className="rounded-xl bg-emerald-900 p-3 text-white" type="button" onClick={()=>{
            choose(details.name);dialog.current?.close();document.getElementById("catalogue-results")?.scrollIntoView();
          }}>{t("Voir la fiche")}</button>:<a className="block underline" href={"/examens?q="+encodeURIComponent(details.name)+"#catalogue-results"}>{t("Voir la fiche")}</a>}
        </>}
      </section>}
    </dialog>
  </>;
}
