package cm.naxa.btp

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class QuoteDeskTest {
    @get:Rule val ui = createComposeRule()
    private val day = LocalDate.of(2027,1,10)
    private fun offer(vendor:String = "A", unit:String = "t", qty:String = "2", price:String = "1500") =
        listOf("offer","C1",vendor,"Lot 4",unit,qty,price,"10","XAF","2027-01-20","2027-01-15","file-$vendor","DAP",day.toString())
    private fun reject(block:()->Unit) { assertTrue(runCatching { block() }.isFailure) }

    @Test fun compareAndSelect() {
        val b = TenderBook(day)
        b.record(offer())
        val choice = listOf("choice","C1","B","Délai confirmé",day.toString())
        reject { b.record(choice) }
        b.record(offer("B","kg","2000","1,45"))
        assertEquals("3300",b.offers.first().total.stripTrailingZeros().toPlainString())
        assertEquals("3190",b.offers.last().total.stripTrailingZeros().toPlainString())
        b.record(choice)
        assertEquals(choice,b.choices["C1"])
        reject { b.record(choice) }
        reject { b.record(offer("C")) }
    }

    @Test fun refuseMixedScopeAndStaleBid() {
        val b = TenderBook(day.plusDays(6))
        b.record(offer())
        for ((i,v) in mapOf(2 to "a",3 to "Lot 5",4 to "L",5 to "3",6 to "-2",7 to "101",
            8 to "USD",9 to "2027-01-01",10 to "2027-01-02",11 to "FILE-A")) {
            reject { b.record(offer("B").toMutableList().apply { this[i]=v }) }
        }
        b.record(offer("B"))
        reject { b.record(listOf("choice","C1","A","Délais","2027-01-16")) }
        assertTrue(b.choices.isEmpty())
    }

    @Test fun separateProjectAndModule() {
        val a = listOf(listOf("A","tender","1","10")+offer(),listOf("B","tender","2","11")+offer("B"),
            listOf("A","daily","3","15","note"))
        assertEquals(listOf(offer()),bookSlice(a,"A","tender"))
        assertTrue(bookSlice(a,"B","daily").isEmpty())
        reject { bookSlice(a.reversed(),"A","daily") }
    }

    @Test fun saveAndReadBack() {
        var disk: SiteBookRows = emptyList()
        ui.setContent { MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) {
            SiteBooks("A",true,{ disk }) { prev, next -> check(disk==prev); disk=next }
        } } }
        fun hit(id:String) { ui.onNodeWithTag(id).performScrollTo().performClick() }
        hit("openSiteBooks")
        hit("book-tender")
        ui.waitUntil(8000) { ui.onAllNodesWithTag("tender0").fetchSemanticsNodes().isNotEmpty() }
        val expiry = LocalDate.now().plusDays(15).toString()
        val fields = listOf("Q","B","Steel","kg","100","3","0","XAF",expiry,expiry,"F2","Local")
        fields.forEachIndexed { i, value -> ui.onNodeWithTag("tender$i").performScrollTo().performTextInput(value) }
        ui.onNodeWithTag("tenderSave").performScrollTo().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.waitUntil(8000) { ui.onAllNodesWithText("Saved and read back on this device.").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("B · 300 XAF · 0 %").assertExists()
        ui.runOnIdle { assertEquals(fields,bookSlice(disk,"A","tender").single().drop(1).dropLast(1)) }
    }
}
