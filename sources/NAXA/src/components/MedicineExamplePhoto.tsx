import Image from "next/image";
import { Label } from "@/components/LanguageDocumentSync";
import { medicineExample } from "@/lib/catalogue/medicineExamples";

export function MedicineExamplePhoto({name}:{name:string}) {
  const example=medicineExample(name);
  if (!example) return null;
  return <figure className="max-w-40 text-xs leading-5">
    <Image src={"/medicines/"+example.file} width={160} height={108} className="h-24 w-full object-contain" alt=""/>
    <figcaption><Label text="Exemple photographique · la présentation vendue peut différer."/>{" "}
      <a className="underline" href={example.source} rel="noreferrer" target="_blank">Wikimedia Commons · {example.author}</a>{" · "}
      <a className="underline" href={example.link} rel="noreferrer" target="_blank">{example.license}</a>
    </figcaption>
  </figure>;
}
