package cm.naxa.app

internal data class MedicineExample(val resource:Int,val author:String,val license:String,val source:String,val link:String)
internal fun medicineExample(name:String):MedicineExample? = when(java.text.Normalizer.normalize(name.trim(),java.text.Normalizer.Form.NFC)) {
    "Paracétamol" -> MedicineExample(R.drawable.example_0, "JIP", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Panadol_500_mg.jpg", "https://creativecommons.org/licenses/by-sa/4.0")
    "Coartem" -> MedicineExample(R.drawable.example_1, "Adoscam", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:M%C3%A9dicament%CC%A0_coartem_contre_paludisme_(Malaria)_01.jpg", "https://creativecommons.org/licenses/by-sa/4.0")
    "Ibuprofène" -> MedicineExample(R.drawable.example_2, "Mx. Granger", "CC0", "https://commons.wikimedia.org/wiki/File:Amneal_Pharmaceuticals_ibuprofen_tablets.jpg", "https://creativecommons.org/publicdomain/zero/1.0/deed.en")
    "Métronidazole" -> MedicineExample(R.drawable.example_3, "Tony Webster", "CC BY 4.0", "https://commons.wikimedia.org/wiki/File:Metronidazole_500mg_Antibiotic_Pills_(K_11)_(55006373575).jpg", "https://creativecommons.org/licenses/by/4.0")
    "Cétirizine" -> MedicineExample(R.drawable.example_4, "Telaneo", "CC0", "https://commons.wikimedia.org/wiki/File:Cetirizin.jpg", "https://creativecommons.org/publicdomain/zero/1.0/deed.en")
    "Oméprazole" -> MedicineExample(R.drawable.example_5, "Usoracional", "CC BY-SA 3.0", "https://commons.wikimedia.org/wiki/File:Omeprazol.jpg", "https://creativecommons.org/licenses/by-sa/3.0")
    "Ciprofloxacine" -> MedicineExample(R.drawable.example_6, "Shorelander~commonswiki", "CC BY 2.5", "https://commons.wikimedia.org/wiki/File:Ciprofloxacin.jpg", "https://creativecommons.org/licenses/by/2.5")
    "Diclofénac" -> MedicineExample(R.drawable.example_7, "Editor182", "Public domain", "https://commons.wikimedia.org/wiki/File:Voltaren_tablets.jpg", "https://creativecommons.org/publicdomain/mark/1.0/")
    "Azithromycine" -> MedicineExample(R.drawable.example_8, "Anonymous1941", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Zithromax_(Azithromycin)_tablets.jpg", "https://creativecommons.org/licenses/by-sa/4.0")
    "Amoxicilline + acide clavulanique" -> MedicineExample(R.drawable.example_9, "Bree", "CC0", "https://commons.wikimedia.org/wiki/File:Augmentin_Amoxicilline-acide_clavulanique_875mg-125mg.JPG", "https://creativecommons.org/publicdomain/zero/1.0/deed.en")
    else -> null
}
