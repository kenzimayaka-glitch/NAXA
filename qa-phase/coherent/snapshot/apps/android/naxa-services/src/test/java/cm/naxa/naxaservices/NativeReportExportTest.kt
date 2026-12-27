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
        for ((locale, title) in mapOf("fr" to "Rapport", "en" to "Report", "ff-CM" to "Limooje")) {
            val lang=reportLanguage(locale)
            assertEquals(10,lang.headers.size)
            assertEquals(3,lang.periods.distinct().size)
            assertEquals(lang.periods[1],lang.period("month"))
            val bytes=ByteArrayOutputStream()
            NativeReportExport.writeXlsx(bytes,listOf(lang.headers,listOf("=1+2",3000L,null)),lang)
            ZipInputStream(bytes.toByteArray().inputStream()).use { z ->
                while(true){ val file=z.nextEntry?:break; files[file.name]=z.readBytes().toString(Charsets.UTF_8) }
            }
            assertTrue(files.getValue("xl/workbook.xml").contains("name=\"$title\""))
            val table=files.getValue("xl/worksheets/sheet1.xml")
            assertTrue(lang.headers.all { table.contains(it) })
            assertTrue(table.contains("<v>3000</v>"))
            assertFalse(table.contains("<f>"))
        }
    }
}
