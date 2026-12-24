package cm.naxa.naxaservices

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class NativeReportExportTest {
    @Test fun xlsxContainsRealWorksheetWithNumbersAndNoFormulaInjection(){
        val out=ByteArrayOutputStream()
        NativeReportExport.writeXlsx(out,listOf(listOf("Site","CA","Marge"),listOf("=A1<&",1000L,null)))
        val files=mutableMapOf<String,String>()
        ZipInputStream(out.toByteArray().inputStream()).use { z ->
            while(true){val e=z.nextEntry?:break;files[e.name]=z.readBytes().toString(Charsets.UTF_8)}
        }
        assertTrue(files.containsKey("[Content_Types].xml"))
        assertTrue(files.containsKey("xl/workbook.xml"))
        val sheet=files.getValue("xl/worksheets/sheet1.xml")
        assertTrue(sheet.contains("=A1&lt;&amp;"))
        assertTrue(sheet.contains("<c r=\"B2\"><v>1000</v></c>"))
        assertFalse(sheet.contains("<f>"))
        assertFalse(sheet.contains("r=\"C2\""))
    }

    @Test fun englishReportKeepsExactAmountsAndHasLocalizedExportCopy() {
        val copy = NativeReportCopy.forLanguage("en")
        assertEquals("Month", copy.period("month"))
        assertEquals("Unavailable", copy.missingValue)
        assertEquals("Not certified: local data, not an accounting close.", copy.disclaimer)
        assertEquals("PDF report saved.", copy.pdfSaved)
        val out = ByteArrayOutputStream()
        NativeReportExport.writeXlsx(out, listOf(listOf(copy.title, copy.period("month")), copy.headers, listOf("Akwa", 1200L)), copy)
        val entries = mutableMapOf<String,String>()
        ZipInputStream(out.toByteArray().inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
            }
        }
        val sheet = entries.getValue("xl/worksheets/sheet1.xml")
        assertTrue(entries.getValue("xl/workbook.xml").contains("name=\"Report\""))
        assertTrue(sheet.contains("Confirmed revenue XAF"))
        assertTrue(sheet.contains("<c r=\"B3\"><v>1200</v></c>"))
        assertFalse(sheet.contains("CA confirmé FCFA"))
    }

    @Test fun frenchReportUsesFrenchCopyWithoutRawPeriodTokens() {
        val copy = NativeReportCopy.forLanguage("fr")
        assertEquals(listOf("Jour", "Mois", "Année"), listOf("day","month","year").map(copy::period))
        assertEquals("Rapport", copy.worksheet)
        assertEquals("Non déterminable", copy.period("invalid"))
        assertEquals("Rapport PDF enregistré.", copy.pdfSaved)
    }
}
