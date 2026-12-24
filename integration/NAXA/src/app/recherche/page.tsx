"use client";
import { useLanguage } from "@/components/LanguageDocumentSync";

import { Label as NaxaLabel } from "@/components/LanguageDocumentSync";
import { IllustrationPageClient } from "@/components/IllustrationPageClient";
import { Recherche } from "@/components/Recherche";

export default function RecherchePage() {
  const locale=useLanguage();
  return <main className="mx-auto min-h-screen max-w-2xl px-4 pb-24">
    <IllustrationPageClient src="/couvertures/recherche.webp" alt="Illustration de la recherche de produits" titre="Recherche de produits" />
    <h1 className="text-2xl font-black text-naxa-green-900"><NaxaLabel text="Rechercher un médicament"/></h1>
    <p className="mb-5 mt-2 text-sm text-slate-600">{locale==="ar"?"أدخل اسم الدواء أو امسح الوصفة، ثم قارن مخزون الصيدليات الشريكة.":locale==="en"?"Enter the medicine name or scan a prescription, then compare stock at partner pharmacies.":"Saisissez le nom du médicament ou utilisez le scanner d’ordonnance. Comparez ensuite les stocks des pharmacies partenaires."}</p>
    <Recherche langue={locale==="en"?"en":"fr"} />
  </main>;
}
