package cm.naxa.app

import org.junit.Test
import org.junit.Assert.assertEquals

/** Test the production route policy. No backend permission is inferred. */
class DeltaRole9Test {
    private val uid="30000000-0000-4000-8000-000000000001"
    private val site="10000000-0000-4000-8000-000000000001"
    private val paths=mapOf(
        "payment" to "", "language" to "", "staff" to "", "channels" to "", "settlements" to "",
        "partner-universes" to "", "merchant" to "", "receipts" to "", "assistant" to "", "exams" to "",
        "reminders" to "", "partner-catalogue" to "", "partner-team" to "", "unknown" to "",
        "office" to "REFERENCES REPORTS RECONCILIATION INSURERS RIGHTS TILLS PAYMENT MERCHANT",
        "reports" to "REPORT TERMS ORDERS", "tools" to "INBOX REVIEW FOLLOW SERVICES SETTINGS SECURITY",
        "govern" to "ALERTS RECALLS AGREEMENTS PARTNERS CUMUL SETTINGS")
    private val sections=paths.flatMap { (key,items)->
        listOf(key,key+"/UNKNOWN") + items.split(" ").filter{it.isNotBlank()}.map{key+"/"+it}
    }
    private fun verify(p:NaxaProfile,expected:String) {
        val permitted=expected.split(" ").filter{it.isNotBlank()}.toSet()
        check(sections.containsAll(permitted))
        var good=0
        for (item in sections){
            val (id,s)=item.substringBefore("/") to item.substringAfter("/","")
            val actual=canOpenModule(p,ModuleRoute(id,s))
            assertEquals(p.activeWorkspace+" "+p.effectiveRole+" "+item,item in permitted,actual)
            if(actual)good++
        }
        println("ROUTES "+p.activeWorkspace+" "+p.effectiveRole+" age="+p.ageVerified+" allowed="+good+" denied="+(sections.size-good))
    }
    private val admin="govern govern/ALERTS govern/RECALLS govern/AGREEMENTS govern/PARTNERS govern/CUMUL govern/SETTINGS partner-universes staff settlements channels reports reports/REPORT reports/TERMS reports/ORDERS"
    private val alerts="govern"
    private val post="govern tools tools/INBOX"
    private val reports="reports reports/REPORT"
    private val pharmacy=mapOf(
        "pharmacie" to "$post office office/MERCHANT",
        "caisse" to "$post $reports",
        "responsable" to "$post $reports office office/TILLS office/MERCHANT",
        "promoteur" to "$post $reports tools/SETTINGS tools/SERVICES tools/SECURITY receipts office office/TILLS office/MERCHANT office/RIGHTS office/PAYMENT",
        "comptable" to "$post office office/REFERENCES office/REPORTS office/RECONCILIATION office/INSURERS",
        "pharmacien" to "$post tools/FOLLOW tools/REVIEW",
        "gestionnaire_stock" to post, "magasinier" to post)
    @Test fun actualRoleAcrossSites() {
        for((role,allowed) in pharmacy) {
            val scoped=NaxaProfile(uid,role,true,activePharmacyId=site)
            verify(scoped,allowed)
            verify(scoped.copy(ageVerified=false),"")
            verify(scoped.copy(activeWorkspace="client"),alerts)
        }
    }
    @Test fun inheritedRightsAfterSwitch() {
        val p=NaxaProfile(uid,"admin",true)
        verify(p,admin)
        verify(p.copy(ageVerified=false),"")
        verify(p.copy(activeWorkspace="client",activeRole="client"),"govern payment language")
        verify(p.copy(activeWorkspace="pharmacy",activeRole="comptable",activePharmacyId=site),pharmacy.getValue("comptable"))
        verify(p.copy(activeWorkspace="pharmacy",activeRole="caisse",activePharmacyId=site),pharmacy.getValue("caisse"))
        verify(p.copy(activeWorkspace="pharmacy",activeRole="promoteur",activePharmacyId=site),"govern $reports office office/TILLS office/MERCHANT office/RIGHTS")
        verify(p.copy(activeWorkspace="livreur",activeRole="livreur"),alerts)
    }
    @Test fun centerAndPartnerIsolation() {
        val p=NaxaProfile(uid,"client",true,activeWorkspace="medical_exams",activeCenterId=site)
        for(role in listOf("directeur","accueil","caissier","comptable","responsable_qualite","responsable_securite")){
            verify(p.copy(activeRole=role),"govern assistant")
            verify(p.copy(activeRole=role,activeCenterId=null),alerts)
        }
        for(role in listOf("biologiste","radiologue","exam_scope_ambiguous","pharmacien"))verify(p.copy(activeRole=role),alerts)
        val partner=p.copy(activeWorkspace="partner",activePartnerId=site,activeCenterId=null,activePartnerType="parapharmacie")
        for(role in listOf("manager","owner")){
            verify(partner.copy(activeRole=role),"govern merchant exams partner-catalogue")
            verify(partner.copy(activeRole=role,activePartnerType="professionnel_domicile"),"govern merchant exams reminders")
            verify(partner.copy(activeRole=role,activePartnerId=null),alerts)
        }
        for(role in listOf("promoteur","responsable")) verify(partner.copy(activeRole=role),"govern partner-catalogue partner-team")
        verify(partner.copy(activeRole="partner_context_unresolved"),alerts)
    }
    @Test fun ticketPermissionMatrix(){
        var n=0
        for(status in listOf("ouvert","en_cours","en_attente_client","resolu","ferme"))
        for(kind in listOf("support_naxa","pharmacie"))
        for(bits in 0..7)
        for(note in listOf(false,true)){
            val g=listOf("ticket_view_assigned","ticket_reply","ticket_internal_note").filterIndexed{i,_->(bits and (1 shl i))!=0}.toSet()
            val expected=kind=="support_naxa" && status !in setOf("resolu","ferme") && (bits and 1)==1 && (bits and (if(note)4 else 2))!=0
            assertEquals("$kind $status $bits $note",expected,staffCanSend(false,kind,status,g,note)); n++
        }
        println("TICKETS "+n)
    }
}
