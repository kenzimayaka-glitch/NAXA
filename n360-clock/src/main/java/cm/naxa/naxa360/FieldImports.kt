package cm.naxa.naxa360

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Xml
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

// Deliberately narrow import contract: one survey tab, inline text, two columns,
// fixed repeat + image schema. Reject unrecognized structures rather than dropping them.
internal object FieldImports {
    private const val DOC = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private const val REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"

    private fun xml(bytes: ByteArray): XmlPullParser {
        val text = bytes.toString(Charsets.UTF_8)
        require("<!" !in text && '\u0000' !in text && '\uFFFD' !in text)
        return Xml.newPullParser().apply { setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true); setInput(text.reader()) }
    }

    private fun entries(data: ByteArray): Map<String, ByteArray> {
        val expected = setOf("[Content_Types].xml", "_rels/.rels", "xl/workbook.xml",
            "xl/_rels/workbook.xml.rels", "xl/worksheets/sheet1.xml")
        require(data.size in 1..262144)
        val parts = mutableMapOf<String, ByteArray>()
        ZipInputStream(data.inputStream()).use { zip ->
            val buffer = ByteArray(2048)
            while (true) {
                val part = zip.nextEntry ?: break
                require(part.name in expected && part.name !in parts && !part.isDirectory)
                val out = ByteArrayOutputStream()
                while (true) {
                    val read = zip.read(buffer)
                    if (read < 0) break
                    require(read > 0 && out.size() + read <= 65536)
                    out.write(buffer, 0, read)
                }
                parts[part.name] = out.toByteArray()
            }
        }
        require(parts.keys == expected)
        return parts
    }

    private fun bind(templateVersion: Int, lines: List<Pair<String,String>>): FieldTemplate {
        require(lines.size == 6 && lines.last() == ("image" to "proof"))
        val sheet = buildString {
            append("type\tname")
            for ((kind, name) in lines) {
                require(kind.matches(Regex("[a-z_]+")) && name.matches(Regex("[a-z_]+")))
                append('\n').append(kind).append('\t').append(name)
            }
        }
        return FieldTemplate.importSurvey(templateVersion, sheet)
    }

    fun xlsx(templateVersion: Int, bytes: ByteArray): FieldTemplate {
        val parts = entries(bytes)
        val book = xml(parts.getValue("xl/workbook.xml"))
        val tags = mutableListOf<String>()
        while (book.next() != XmlPullParser.END_DOCUMENT) {
            if (book.eventType != XmlPullParser.START_TAG) continue
            require(book.namespace == DOC)
            tags += book.name
            if (book.name == "sheet") {
                require(book.getAttributeValue(null, "name") == "survey" &&
                    book.getAttributeValue(REL, "id") == "rId1")
            }
        }
        require(tags == listOf("workbook", "sheets", "sheet"))
        for ((name, expected) in listOf("_rels/.rels" to "xl/workbook.xml",
            "xl/_rels/workbook.xml.rels" to "worksheets/sheet1.xml")) {
            val links = xml(parts.getValue(name))
            var count = 0
            while (links.next() != XmlPullParser.END_DOCUMENT) {
                if (links.eventType != XmlPullParser.START_TAG || links.name == "Relationships") continue
                require(links.name == "Relationship" && links.getAttributeValue(null, "Id") == "rId1")
                require(links.getAttributeValue(null, "Target") == expected &&
                    links.getAttributeValue(null, "TargetMode") == null)
                count++
            }
            require(count == 1)
        }
        val sheet = xml(parts.getValue("xl/worksheets/sheet1.xml"))
        fun start(tag: String) {
            require(sheet.nextTag() == XmlPullParser.START_TAG && sheet.name == tag && sheet.namespace == DOC)
        }
        fun end(tag: String) {
            require(sheet.nextTag() == XmlPullParser.END_TAG && sheet.name == tag)
        }
        start("worksheet")
        start("sheetData")
        val rows = (1..7).map { i ->
            start("row")
            require(sheet.getAttributeValue(null, "r") == i.toString())
            fun cell(column: String): String {
                start("c")
                require(sheet.getAttributeValue(null, "r") == column + i &&
                    sheet.getAttributeValue(null, "t") == "inlineStr")
                start("is")
                start("t")
                val value = sheet.nextText()
                end("is")
                end("c")
                return value
            }
            val row = cell("A") to cell("B")
            end("row")
            row
        }
        end("sheetData")
        end("worksheet")
        require(rows.first() == ("type" to "name"))
        return bind(templateVersion, rows.drop(1))
    }

    // Normalized Kobo asset content. Only this supported subset may be imported.
    fun kobo(templateVersion: Int, asset: JSONObject): FieldTemplate {
        val content = asset.getJSONObject("content")
        val survey = content.getJSONArray("survey")
        require(content.length() == 1 && survey.length() == 6)
        return bind(templateVersion, (0 until survey.length()).map { index ->
            val row = survey.getJSONObject(index)
            require(row.length() == 2)
            val kind = row.get("type") as String
            val name = row.get("name") as String
            kind.replace(' ', '_') to name
        })
    }

    fun withPhoto(template: FieldTemplate, ref: FieldRef, rows: List<FieldItem>, png: ByteArray): FieldCollection {
        val photo = FieldPhoto.inspect(ref, "image/png", png)
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(png, 0, png.size, options)
        require(options.outMimeType == "image/png" && options.outWidth in 1..2048 && options.outHeight in 1..2048)
        val image: Bitmap = requireNotNull(BitmapFactory.decodeByteArray(png, 0, png.size))
        try {
            require(image.width == options.outWidth && image.height == options.outHeight)
        } finally { image.recycle() }
        return template.collect(ref, rows, photo)
    }
}
