"use client";

import { Label, translate, useLanguage, type Language } from "@/components/LanguageDocumentSync";
import { useCallback, useEffect, useRef, useState } from "react";
import { PhotoPharmacie } from "@/components/PhotoPharmacie";

export type PharmacieGardeCard = {
  id: string;
  publisher?:string; ville?:string|null;
  nom: string;
  quartier: string | null;
  telephone: string | null;
  autresTelephones: string[];
  imageUrl: string | null;
  imageType?: "photo-verifiee" | "photo-source" | "illustration";
  start?: string;
  end?: string;
  periode: string | null;
  horaires?: string | null;
  source: string;
};

export function dutyPeriod(row: PharmacieGardeCard, language: Language) {
  const start = Date.parse(row.start ?? "");
  const end = Date.parse(row.end ?? "");
  if (!Number.isFinite(start) || !Number.isFinite(end) || start >= end) return row.periode;
  const dates = new Intl.DateTimeFormat(language, {
    timeZone: "Africa/Douala", dateStyle: "medium", timeStyle: "short", hourCycle: "h23"
  });
  return dates.format(start) + " – " + dates.format(end);
}

type Props = { pharmacies: PharmacieGardeCard[] };

function nettoyerTelephone(value: string): string {
  return value.replace(/[^+\d]/g, "");
}

export function PharmaciesGardeListe({ pharmacies }: Props) {
  const language = useLanguage();
  const t = (text: string) => translate(text, language);
  const [selection, setSelection] = useState<PharmacieGardeCard | null>(null);
  const [indexVisible, setIndexVisible] = useState(0);
  const railRef = useRef<HTMLDivElement>(null);
  const pauseAutoRef = useRef(false);

  const afficherPharmacie = useCallback((index: number, behavior: ScrollBehavior = "smooth") => {
    if (!pharmacies.length || !railRef.current) return;
    const nextIndex = (index + pharmacies.length) % pharmacies.length;
    const rail = railRef.current;
    const slide = rail.children.item(nextIndex) as HTMLElement | null;
    const targetLeft = slide
      ? rail.scrollLeft + slide.getBoundingClientRect().left - rail.getBoundingClientRect().left
      : nextIndex * rail.clientWidth;
    const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    rail.scrollTo({ left: targetLeft, behavior: reducedMotion ? "auto" : behavior });
    setIndexVisible(nextIndex);
  }, [pharmacies.length]);

  useEffect(() => {
    if (pharmacies.length < 2 || selection || window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    const interval = window.setInterval(() => {
      if (!pauseAutoRef.current) afficherPharmacie(indexVisible - 1);
    }, 3000);
    return () => window.clearInterval(interval);
  }, [pharmacies.length, selection, indexVisible, afficherPharmacie]);

  useEffect(()=>{
    if(selection && !pharmacies.some(row=>row.id===selection.id)) setSelection(null);
    if(indexVisible>=pharmacies.length) setIndexVisible(0);
  },[pharmacies,selection,indexVisible]);

  return (
    <>
      {pharmacies.length > 0 && (
        <section aria-label={t("Pharmacies de garde")} className="space-y-2">
          <div className="flex items-center justify-between gap-2">
            <button type="button" onClick={() => afficherPharmacie(indexVisible - 1)} className="inline-flex min-h-10 min-w-10 items-center justify-center rounded-full border border-naxa-green-200 bg-white text-lg font-bold text-naxa-green-800 shadow-sm" aria-label={t("Pharmacie précédente")}>{language==="ar"?"›":"‹"}</button>
            <p className="text-center text-xs text-slate-500" aria-live="polite" aria-atomic="true">
              {indexVisible + 1} / {pharmacies.length}
            </p>
            <button type="button" onClick={() => afficherPharmacie(indexVisible + 1)} className="inline-flex min-h-10 min-w-10 items-center justify-center rounded-full border border-naxa-green-200 bg-white text-lg font-bold text-naxa-green-800 shadow-sm" aria-label={t("Pharmacie suivante")}>{language==="ar"?"‹":"›"}</button>
          </div>
          <div
            ref={railRef}
            className="flex snap-x snap-mandatory gap-3 overflow-x-auto scroll-smooth"
            style={{ scrollbarWidth: "none", WebkitOverflowScrolling: "touch" }}
            onScroll={(event) => {
              const rail = event.currentTarget;
              if (!rail.clientWidth) return;
              const railLeft = rail.getBoundingClientRect().left;
              let nearestIndex = 0;
              let nearestDistance = Number.POSITIVE_INFINITY;
              Array.from(rail.children).forEach((child, index) => {
                const distance = Math.abs((child as HTMLElement).getBoundingClientRect().left - railLeft);
                if (distance < nearestDistance) {
                  nearestDistance = distance;
                  nearestIndex = index;
                }
              });
              setIndexVisible(Math.min(pharmacies.length - 1, Math.max(0, nearestIndex)));
            }}
            onTouchStart={() => { pauseAutoRef.current = true; }}
            onTouchCancel={() => { pauseAutoRef.current = false; }}
            onTouchEnd={() => { window.setTimeout(() => { pauseAutoRef.current = false; }, 1200); }}
            onMouseEnter={() => { pauseAutoRef.current = true; }}
            onMouseLeave={() => { pauseAutoRef.current = false; }}
          >
            {pharmacies.map((pharmacie) => (
              <article key={pharmacie.id} className="carte min-w-full snap-start overflow-hidden p-0">
                <button
                  type="button"
                  onClick={() => setSelection(pharmacie)}
                  className="block w-full p-3 text-left focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-naxa-green-700"
                  aria-label={`${t("Voir les coordonnées publiques de")} ${pharmacie.nom}`}
                >
                  <PhotoPharmacie nom={pharmacie.nom} src={pharmacie.imageUrl} lieu={pharmacie.quartier} illustration={pharmacie.imageType === "illustration"} />
                  <span className="block font-bold text-naxa-green-900">{pharmacie.nom}</span>
                  {pharmacie.quartier && <span className="mt-1 block text-sm text-slate-600">{pharmacie.quartier}</span>}
                  <span className="mt-1 block text-sm font-semibold text-naxa-green-700"><Label text="Ouvrir la fiche · contact et localisation"/></span>
                  <span className="mt-2 block text-[10px] text-slate-400">{pharmacie.ville}</span>
                </button>
              </article>
            ))}
          </div>
        </section>
      )}

      {selection && (
        <div
          className="fixed inset-0 z-[100] flex items-end justify-center bg-black/50 p-0 sm:items-center sm:p-4"
          role="presentation"
          onClick={(event) => { if (event.target === event.currentTarget) setSelection(null); }}
        >
          <section
            role="dialog"
            aria-modal="true"
            aria-labelledby="pharmacie-garde-titre"
            className="max-h-[88dvh] w-full max-w-lg overflow-y-auto rounded-t-3xl bg-white p-5 shadow-2xl sm:rounded-3xl"
          >
            <div className="mb-3 flex items-start justify-between gap-3">
              <h2 id="pharmacie-garde-titre" className="text-xl font-extrabold text-naxa-green-900">{selection.nom}</h2>
              <button type="button" onClick={() => setSelection(null)} className="min-h-10 min-w-10 rounded-full border text-xl" aria-label={t("Fermer les informations")}>×</button>
            </div>

            <PhotoPharmacie nom={selection.nom} src={selection.imageUrl} lieu={selection.quartier} illustration={selection.imageType === "illustration"} />

            <section className="mt-4 rounded-2xl border border-emerald-100 bg-emerald-50/70 p-4" aria-label={t("Coordonnées publiques")}>
              <h3 className="font-bold text-naxa-green-900"><Label text="Coordonnées publiques"/></h3>
              {selection.quartier
                ? <p className="mt-2 text-sm leading-5 text-slate-700"><Label text="Quartier"/> · {selection.quartier}</p>
                : <p className="mt-2 text-sm text-slate-600">{t("Aucun quartier précis n’est renseigné dans la liste publique.")}</p>}
              {selection.horaires?.trim() && <p className="mt-2 text-sm text-slate-700">{t("Horaires publiés")} · {selection.horaires}</p>}
              {selection.telephone ? (
                <a
                  className="mt-4 inline-flex min-h-12 w-full items-center justify-center gap-2 rounded-xl bg-naxa-green-700 px-4 font-extrabold text-white hover:bg-naxa-green-900 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-naxa-green-700"
                  href={`tel:${selection.publisher==="MboaPHARMA"?"+237":""}${nettoyerTelephone(selection.telephone)}`}
                  aria-label={`${t("Appeler")} ${selection.nom} · ${selection.telephone}`}
                >
                  <span aria-hidden="true">☎</span> <Label text="Appeler la pharmacie"/>
                </a>
              ) : <p className="mt-3 text-sm text-slate-600"><Label text="Téléphone non renseigné"/></p>}
              {selection.autresTelephones.length > 0 && (
                <div className="mt-3">
                  <p className="text-sm font-semibold text-slate-700"><Label text="Autres numéros publics"/></p>
                  <ul className="mt-1 space-y-1">
                    {selection.autresTelephones.map((telephone) => (
                      <li key={telephone}>
                        <a className="text-sm font-semibold text-naxa-green-700 underline underline-offset-2" href={`tel:${nettoyerTelephone(telephone)}`}><bdi dir="ltr">{telephone}</bdi> · {t("Appeler")}</a>
                      </li>
                    ))}
                  </ul>
                </div>
              )}
              {selection.quartier && (
                <a
                  className="mt-3 inline-flex min-h-11 w-full items-center justify-center rounded-xl border border-naxa-green-700 bg-white px-4 text-sm font-bold text-naxa-green-800 underline-offset-2 hover:underline"
                  href={`https://www.google.com/maps/search/?api=1&query=${encodeURIComponent([selection.nom, selection.quartier, selection.ville].filter(Boolean).join(" "))}`}
                  target="_blank"
                  rel="noreferrer"
                >
                  {t("Voir la localisation sur la carte")}
                </a>
              )}
            </section>

            {(selection.periode || (selection.start && selection.end)) && (
              <p className="mt-3 rounded-xl bg-slate-50 p-3 text-sm text-slate-700">
                <strong><Label text="Période de garde"/></strong> {dutyPeriod(selection, language)}
              </p>
            )}

            <div className="mt-4 border-t border-slate-100 pt-3">
              <p className="text-[10px] leading-relaxed text-slate-400">
                <Label text="Appelez avant de vous déplacer."/>
              </p>
            </div>
          </section>
        </div>
      )}
    </>
  );
}
