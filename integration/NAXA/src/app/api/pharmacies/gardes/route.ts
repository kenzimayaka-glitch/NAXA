import { publishedDuty } from "@/lib/pharmacies-gardes/published";
import { NextResponse } from "next/server";
import { supabasePublic } from "@/lib/supabase/server";

export const dynamic = "force-dynamic";
export const revalidate = 60;

type VerifiedDutyRow = {
  id: string;
  nom: string;
  ville: string | null;
  region: string | null;
  quartier: string | null;
  adresse: string | null;
  lat: number | null;
  lng: number | null;
  photo_url: string | null;
  photo_verifiee_le: string | null;
  garde_debut: string;
  garde_fin: string;
  garde_source_url: string;
  garde_verifiee_le: string;
};

function dateLisible(value: string): string {
  return new Intl.DateTimeFormat("fr-FR", {
    timeZone: "Africa/Douala",
    dateStyle: "medium",
    timeStyle: "short",
  }).format(new Date(value));
}

async function partnerSchedule() {
  try {
    const now = new Date();
    const nowIso = now.toISOString();
    const verificationMin = new Date(now.getTime() - 24 * 60 * 60 * 1000).toISOString();
    const { data, error } = await supabasePublic(0)
      .from("pharmacies")
      .select("id,nom,ville,region,quartier,adresse,lat,lng,photo_url,photo_verifiee_le,garde_debut,garde_fin,garde_source_url,garde_verifiee_le")
      .eq("actif", true)
      .eq("visible_recherche", true)
      .eq("est_demo", false)
      .is("archivee_le", null)
      .eq("de_garde", true)
      .lte("garde_debut", nowIso)
      .gt("garde_fin", nowIso)
      .not("garde_source_url", "is", null)
      .gt("garde_verifiee_le", verificationMin)
      .lte("garde_verifiee_le",nowIso)
      .order("region", { ascending: true })
      .order("ville", { ascending: true })
      .order("nom", { ascending: true })
      .limit(500)
      .abortSignal(AbortSignal.timeout(6000));

    if (error) {
      return NextResponse.json({
        ok: false,
        message: "Le planning NAXA n’a pas pu être vérifié.",
        pharmacies: [],
      }, { status: 503, headers: { "Cache-Control": "no-store" } });
    }

    const base = process.env.NEXT_PUBLIC_SUPABASE_URL ?? "";
    const pharmacies = ((data ?? []) as VerifiedDutyRow[])
      .filter(row => row.garde_source_url?.trim())
      .map((row) => {
      const photoUrl = row.photo_url && row.photo_verifiee_le
        && base && row.photo_url.startsWith(`${base}/storage/v1/object/public/pharmacies-photos/`)
        ? row.photo_url : null;
      return {
        id: row.id, publisher:"NAXA+",
        nom: row.nom,
        quartier: row.quartier || row.adresse || row.ville,
        telephone: null,
        autresTelephones: [],
        imageUrl: photoUrl,
        imageType: photoUrl ? "photo-verifiee" as const : undefined,
        start: row.garde_debut, end: row.garde_fin,
        periode: `${dateLisible(row.garde_debut)} au ${dateLisible(row.garde_fin)}`,
        source: row.garde_source_url,
        ville: row.ville,
        region: row.region,
        lat: row.lat,
        lng: row.lng,
        gardeVerifieeLe: row.garde_verifiee_le,
      };
    });

    return NextResponse.json({
      ok: true,
      source: "NAXA — plannings partenaires vérifiés",
      fetchedAt: nowIso,
      pharmacies,
    }, { headers: { "Cache-Control": "no-store" } });
  } catch {
    return NextResponse.json({
      ok: false,
      message: "Le planning NAXA est momentanément indisponible.",
      pharmacies: [],
    }, { status: 503, headers: { "Cache-Control": "no-store" } });
  }
}

export async function GET() {
  const now=new Date();
  const [response,external]=await Promise.all([partnerSchedule(),publishedDuty(now)]);
  if(!external.length) return response;
  const own=(await response.json()).pharmacies as Array<{nom:string;ville:string|null;telephone:string|null;quartier:string|null}>;
  const key=(p:{nom:string;ville:string|null})=>[p.ville,p.nom].join(" ").normalize("NFD").replace(/[\u0300-\u036f]/g,"").toLowerCase().replace(/\bpharmacie\b/g,"").replace(/[^a-z0-9]/g,"");
  const matches = new Map<string, typeof external>();
  for(const row of external) {
    const k = key(row);
    matches.set(k,[...(matches.get(k)??[]),row]);
  }
  // Only merge a public number when city, name and neighbourhood agree uniquely.
  const used = new Set<string>();
  for(const row of own) {
    const candidates = matches.get(key(row));
    if(!row.ville || !row.quartier || candidates?.length!==1) continue;
    const entry = candidates[0];
    if(entry.quartier.trim().toLowerCase()!==row.quartier.trim().toLowerCase()) continue;
    if(!row.telephone && entry.telephone) row.telephone="+237"+entry.telephone;
    used.add(entry.id);
  }
  return NextResponse.json({ok:true,source:"NAXA+ · MboaPHARMA",partnerScheduleAvailable:response.ok,
    fetchedAt:now.toISOString(),pharmacies:[...own,...external.filter(p=>!used.has(p.id))]},
    {headers:{"Cache-Control":"no-store"}});
}
