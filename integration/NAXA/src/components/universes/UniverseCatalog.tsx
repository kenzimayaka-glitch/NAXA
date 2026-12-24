import { supabasePublic } from "@/lib/supabase/server";
import { UniverseLanding } from "@/components/universes/UniverseLanding";
import { UniverseProductGrid } from "@/components/universes/UniverseProductGrid";


type UniverseKey = "parapharmacie" | "bebe-maman";
type CatalogProduct = {
  product_id: string; owner_type: "pharmacie" | "parapharmacie"; owner_id: string; partner_id: string | null; pharmacie_id: string | null; partner_name: string; universe_slug: string;
  name: string; brand: string | null; category: string; description: string | null;
  photo_url: string | null; price_fcfa: number; available_quantity: number; unit_label: string;
};
const config = {
  parapharmacie: { title: "Parapharmacie", description: "Hygiène et bien-être", color: "#0B7F85", soft: "#E6F7F6", imagePosition: "50% 0%" },
  "bebe-maman": { title: "Bébé & Maman", description: "Espace dédié", color: "#C93774", soft: "#FDEEF4", imagePosition: "50% 100%" },
};

const actionErrorText: Record<string, string> = {
  stock: "Un article du panier n’est plus disponible ou ne respecte pas les règles de cet univers. Actualisez le catalogue avant de réessayer.",
  compte: "Cette action nécessite un compte client connecté.",
  panier: "Le panier n’a pas pu être lu. Réessayez.",
  reservation: "La réservation n’a pas pu être préparée. Réessayez.",
};

export async function UniverseCatalog({ universe, actionError }: { universe: UniverseKey; actionError?: string }) {
  const actionMessage = actionError ? actionErrorText[actionError] ?? "Cette action n’a pas abouti. Réessayez." : null;
  const actionNotice = actionMessage ? <p role="alert" className="mb-4 rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-950">{actionMessage}</p> : null;
  const db=supabasePublic(30);
  const args={p_universe_slug:universe};
  const status=await db.rpc("get_universe_public_status");
  if(status.error || !status.data?.some((row:{slug:string;enabled:boolean})=>row.slug===universe && row.enabled))
    return <p role="status">Univers temporairement indisponible.</p>;
  const current=await db.rpc("get_universe_catalog_v2",args);
  const legacy=current.error?.code==="PGRST202";
  const {data,error}=legacy?await db.rpc("get_universe_catalog",args):current;
  if (error) {
    return <><UniverseLanding universe={universe}/><div className="mx-auto max-w-3xl px-4">{actionNotice}<p role="status" className="mt-3 rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-950">Le catalogue est temporairement indisponible. Réessayez dans quelques instants.</p></div></>;
  }
  const products = ((data ?? []) as CatalogProduct[])
    .filter(p=>p.universe_slug===universe && p.available_quantity>0 && p.price_fcfa>=0 &&
      (!legacy || (p.partner_id && (universe!=="bebe-maman" || p.pharmacie_id))))
    .map(p=>legacy ? {...p,readOnly:true,owner_id:p.pharmacie_id||p.partner_id!,
      owner_type:(p.pharmacie_id?"pharmacie":"parapharmacie") as CatalogProduct["owner_type"]}:p);
  const theme = config[universe];
  return <main className="min-h-screen bg-[#F8FAF9] px-4 pb-12 text-[#1F2937]"><div className="mx-auto max-w-6xl pt-4">
    {actionNotice}

    <section className="relative isolate mt-4 overflow-hidden rounded-3xl p-6 text-white shadow-sm sm:p-8" style={{backgroundColor:theme.color,backgroundImage:`linear-gradient(90deg, ${theme.color}F0 0%, ${theme.color}D9 62%, ${theme.color}A6 100%), url("/images/ecosystemes/ecosystemes.webp")`,backgroundSize:"100% 100%, 300% 200%",backgroundPosition:`center, ${theme.imagePosition}`}}><p className="text-xs font-extrabold uppercase tracking-widest text-white/90">NAXA · Disponibilités professionnelles</p><h1 className="mt-2 text-3xl font-black">{theme.title}</h1><p className="mt-1 text-sm font-extrabold text-white/95">{theme.description}</p><p className="mt-2 max-w-2xl text-sm leading-6 text-white/90">{universe === "bebe-maman" ? "Les pharmacies et parapharmacies participantes publient leurs offres depuis leur propre gestionnaire. Chaque stock reste détenu et géré par son établissement d’origine." : "Les pharmacies peuvent également y proposer des références éligibles issues de leur ERP, sans transfert ni duplication du stock."}</p><p className="mt-3 text-sm font-bold">{products.length} référence(s) publiée(s)</p></section>

    <div className="mt-5"><UniverseProductGrid products={products} universe={universe}/></div>
    <p className="mt-6 rounded-xl border border-slate-200 bg-white p-4 text-xs leading-5 text-slate-600">Les prix et disponibilités sont renseignés par le professionnel concerné. La réservation ne constitue pas un paiement ; le professionnel confirme la disponibilité.</p>
  </div></main>;
}
