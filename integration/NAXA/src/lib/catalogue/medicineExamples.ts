// Editorial examples only. Never use these as product identifiers or evidence of availability.
const examples:Record<string,{file:string;author:string;license:string;source:string;link:string;sha256:string}>={
  "Paracétamol": {
    "file": "example_0.jpg",
    "author": "JIP",
    "license": "CC BY-SA 4.0",
    "link": "https://creativecommons.org/licenses/by-sa/4.0",
    "source": "https://commons.wikimedia.org/wiki/File:Panadol_500_mg.jpg",
    "sha256": "05be4f6ff9e46d05a8b377ecb8e502b8f7f869a0ce26fa362f58d26bb30df326"
  },
  "Coartem": {
    "file": "example_1.jpg",
    "author": "Adoscam",
    "license": "CC BY-SA 4.0",
    "link": "https://creativecommons.org/licenses/by-sa/4.0",
    "source": "https://commons.wikimedia.org/wiki/File:M%C3%A9dicament%CC%A0_coartem_contre_paludisme_(Malaria)_01.jpg",
    "sha256": "0e209cc6c17cece4ac00eb985b8c4446bbcc8dad3e02451cc1aeb94b0982329d"
  },
  "Ibuprofène": {
    "file": "example_2.jpg",
    "author": "Mx. Granger",
    "license": "CC0",
    "link": "https://creativecommons.org/publicdomain/zero/1.0/deed.en",
    "source": "https://commons.wikimedia.org/wiki/File:Amneal_Pharmaceuticals_ibuprofen_tablets.jpg",
    "sha256": "ea367a542dfe876f017459ea343e85a814fba2adb1498fecb948fd3d2181d739"
  },
  "Métronidazole": {
    "file": "example_3.jpg",
    "author": "Tony Webster",
    "license": "CC BY 4.0",
    "link": "https://creativecommons.org/licenses/by/4.0",
    "source": "https://commons.wikimedia.org/wiki/File:Metronidazole_500mg_Antibiotic_Pills_(K_11)_(55006373575).jpg",
    "sha256": "7355fd5108497ea13aac94afb3352f67509347f78a4aa948b1438b069a6a997e"
  },
  "Cétirizine": {
    "file": "example_4.jpg",
    "author": "Telaneo",
    "license": "CC0",
    "link": "https://creativecommons.org/publicdomain/zero/1.0/deed.en",
    "source": "https://commons.wikimedia.org/wiki/File:Cetirizin.jpg",
    "sha256": "f5fff8d0654edee7ae7a6a31320acf6244e07885873cfe6fcc1d67c47e0e1cec"
  },
  "Oméprazole": {
    "file": "example_5.jpg",
    "author": "Usoracional",
    "license": "CC BY-SA 3.0",
    "link": "https://creativecommons.org/licenses/by-sa/3.0",
    "source": "https://commons.wikimedia.org/wiki/File:Omeprazol.jpg",
    "sha256": "8ae15f433c8f889830f6c361204778f9821b4ef98f6faaca5de920404627f676"
  },
  "Ciprofloxacine": {
    "file": "example_6.jpg",
    "author": "Shorelander~commonswiki",
    "license": "CC BY 2.5",
    "link": "https://creativecommons.org/licenses/by/2.5",
    "source": "https://commons.wikimedia.org/wiki/File:Ciprofloxacin.jpg",
    "sha256": "ce0348b597c9e95105fdfa78d6011c83fb413a29e28fe2a0abffcb38bec17c88"
  },
  "Diclofénac": {
    "file": "example_7.jpg",
    "author": "Editor182",
    "license": "Public domain",
    "link": "https://creativecommons.org/publicdomain/mark/1.0/",
    "source": "https://commons.wikimedia.org/wiki/File:Voltaren_tablets.jpg",
    "sha256": "a0ed1abe337b83275f8312e76674f3c97f7f0ae31fcdf8f49a7f44cc756a0f1d"
  },
  "Azithromycine": {
    "file": "example_8.jpg",
    "author": "Anonymous1941",
    "license": "CC BY-SA 4.0",
    "link": "https://creativecommons.org/licenses/by-sa/4.0",
    "source": "https://commons.wikimedia.org/wiki/File:Zithromax_(Azithromycin)_tablets.jpg",
    "sha256": "4f0a41f7ec77c845212e40c4f40947ca42309b33bd83ca3d980be07565ac2e31"
  },
  "Amoxicilline + acide clavulanique": {
    "file": "example_9.jpg",
    "author": "Bree",
    "license": "CC0",
    "link": "https://creativecommons.org/publicdomain/zero/1.0/deed.en",
    "source": "https://commons.wikimedia.org/wiki/File:Augmentin_Amoxicilline-acide_clavulanique_875mg-125mg.JPG",
    "sha256": "050a7db3f5edb98dc5e44ce7b8b98db4466dd0e225d50a7b4cf2d015e6882621"
  }
};
export function medicineExample(name:string){
 const key=name.normalize("NFC").trim();
 return Object.prototype.hasOwnProperty.call(examples,key)?examples[key]:null;
}
