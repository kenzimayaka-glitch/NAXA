package cm.naxa.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import java.io.OutputStream
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Native Android print-service adapter, no direct Bluetooth protocol or false printer acknowledgement. */
internal enum class ExpressPrintFormat(val label: String, val widthMm: Int, val printableMm: Int) {
    THERMAL_58("58 mm", 58, 48),
    THERMAL_80("80 mm", 80, 72),
    A4("A4", 210, 180);

    val widthPoints: Int get() = (widthMm * 72.0 / 25.4).roundToInt()
    val widthMils: Int get() = (widthMm * 1000.0 / 25.4).roundToInt()
}

private fun milsToPoints(mils: Int): Int = (mils * 72.0 / 1000).roundToInt()
private fun marginPoints(mils: Int): Int = ceil(mils * 72.0 / 1000).toInt()
private fun pointsToMils(points: Int): Int = (points * 1000.0 / 72).roundToInt()

/** The source strings come exclusively from the re-read, verified paid receipt. */
internal class ExpressThermalPrint(
    private val ticket: ClientTicket,
    private val qr: Bitmap,
    private val format: ExpressPrintFormat
) : PrintDocumentAdapter() {
    init { require(format != ExpressPrintFormat.A4) }

    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9f; color = 0xff000000.toInt() }
    private val bold = Paint(text).apply { textSize = 10f; isFakeBoldText = true }
    // A 48/72 mm printed area leaves white space outside the head on ordinary 58/80 mm paper.
    private val side = ceil((format.widthMm - format.printableMm) / 2.0 * 72 / 25.4).toInt()
    private val maxPageHeight = (200 * 72.0 / 25.4).roundToInt()
    private val lineStep = 13
    private val qrSize = 84
    private data class Layout(
        val width: Int, val height: Int, val left: Int, val right: Int, val top: Int, val bottom: Int,
        val header: List<String>, val footer: List<String>, val pages: List<List<String>>
    )
    private var layout: Layout? = null

    // Split only at measured text boundaries. Long identifiers/products are not truncated.
    internal fun wrap(value: String, width: Int, paint: Paint = text): List<String> {
        require(width > 0)
        val content = value.replace(Regex("[\\p{Cntrl}]+"), " ").ifBlank { "—" }
        val result = mutableListOf<String>()
        var start = 0
        while (start < content.length) {
            var count = paint.breakText(content, start, content.length, true, width.toFloat(), null)
            require(count > 0)
            if (start + count < content.length && Character.isHighSurrogate(content[start + count - 1])) count--
            require(count > 0)
            val end = start + count
            result.add(content.substring(start, end))
            start = end
        }
        return result
    }

    private fun makeLayout(width: Int, height: Int, left: Int, right: Int, top: Int, bottom: Int): Layout {
        val area = width - left - right
        require(area >= qrSize && height > top + bottom)
        val header = wrap("NAXA+ / Ticket de caisse", area, bold) + wrap("Total net : ${ticket.total}", area, bold)
        val footer = wrap("Référence du ticket : ${ticket.manual}", area)
        val lines = ticket.rows.flatMap { (label, amount) -> wrap("$label : $amount", area) }
        val fixed = (header.size + footer.size + 1) * lineStep + qrSize + 20
        val perPage = (height - top - bottom - fixed) / lineStep
        require(perPage >= 1)
        val pages = if (lines.isEmpty()) listOf(emptyList()) else lines.chunked(perPage)
        return Layout(width,height,left,right,top,bottom,header,footer,pages)
    }

    private fun requestedLayout(): Layout {
        val top = 8
        val bottom = 8
        val first = makeLayout(format.widthPoints,maxPageHeight,side,side,top,bottom)
        val occupied = first.top + first.bottom + (first.header.size + first.footer.size + 1) * lineStep +
            qrSize + 20 + (first.pages.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1) * lineStep
        return makeLayout(format.widthPoints,occupied.coerceAtMost(maxPageHeight),side,side,top,bottom)
    }

    // Width in thousandths of an inch, physical points in PDF. The service must accept the selected roll.
    internal fun attributes(): PrintAttributes {
        val requested = requestedLayout()
        return PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize("naxa-roll-${format.widthMm}", "Ticket ${format.label}", format.widthMils, pointsToMils(requested.height)))
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
            .build()
    }

    private fun negotiate(attributes: PrintAttributes?): Layout {
        val attrs = requireNotNull(attributes)
        val media = requireNotNull(attrs.mediaSize)
        val width = milsToPoints(media.widthMils)
        val height = milsToPoints(media.heightMils)
        // Do not silently squeeze/expand a thermal ticket onto an A4 or a different roll.
        require(abs(width - format.widthPoints) <= 1) { "Format non pris en charge" }
        require(height in 100..maxPageHeight) { "Hauteur non prise en charge" }
        val margins = attrs.minMargins ?: PrintAttributes.Margins.NO_MARGINS
        return makeLayout(width,height,maxOf(side,marginPoints(margins.leftMils)),
            maxOf(side,marginPoints(margins.rightMils)),maxOf(8,marginPoints(margins.topMils)),
            maxOf(8,marginPoints(margins.bottomMils)))
    }

    internal fun pageCount(attributes: PrintAttributes = attributes()): Int = negotiate(attributes).pages.size

    override fun onLayout(old: PrintAttributes?, new: PrintAttributes?, signal: CancellationSignal,
        result: LayoutResultCallback, extras: Bundle?) {
        if (signal.isCanceled) { result.onLayoutCancelled(); return }
        try {
            val next = negotiate(new)
            val changed = next != layout
            layout = next
            result.onLayoutFinished(PrintDocumentInfo.Builder("Ticket-NAXA-${format.widthMm}mm.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(next.pages.size).build(), changed)
        } catch (_: Exception) {
            layout = null
            if (signal.isCanceled) result.onLayoutCancelled()
            else result.onLayoutFailed("Cette imprimante ne propose pas un format ${format.label} compatible. Choisissez un service adapté ou le PDF A4.")
        }
    }

    private fun draw(canvas: Canvas, l: Layout, index: Int) {
        var y = l.top
        val available = l.width - l.left - l.right
        fun line(s: String, ink: Paint = text) {
            y += lineStep
            check(y <= l.height - l.bottom)
            check(ink.measureText(s) <= available + 0.1f)
            canvas.drawText(s,l.left.toFloat(),y.toFloat(),ink)
        }
        l.header.forEach { line(it,bold) }
        y += 5
        l.pages[index].forEach { line(it) }
        y += 5
        val left = l.left + (available - qrSize) / 2
        check(y + qrSize <= l.height - l.bottom)
        canvas.drawBitmap(qr,null,Rect(left,y,left+qrSize,y+qrSize),null)
        y += qrSize + 5
        l.footer.forEach { line(it) }
        line("Page ${index+1} / ${l.pages.size}")
    }

    private fun selected(l: Layout, pages: Array<out PageRange>): List<Int> =
        l.pages.indices.filter { index -> pages.any { index in it.start..it.end } }

    private fun write(out: OutputStream, l: Layout, indices: List<Int>, signal: CancellationSignal) {
        require(indices.isNotEmpty())
        val document = PdfDocument()
        try {
            for (index in indices) {
                signal.throwIfCanceled()
                val page = document.startPage(PdfDocument.PageInfo.Builder(l.width,l.height,index+1).create())
                try { draw(page.canvas,l,index) } finally { document.finishPage(page) }
            }
            signal.throwIfCanceled()
            document.writeTo(out)
        } finally { document.close() }
    }

    internal fun writePdf(out: OutputStream, pages: Array<out PageRange>, signal: CancellationSignal,
        attributes: PrintAttributes = attributes()) {
        val l = negotiate(attributes)
        write(out,l,selected(l,pages),signal)
    }

    override fun onWrite(pages: Array<out PageRange>, destination: ParcelFileDescriptor,
        signal: CancellationSignal, result: WriteResultCallback) {
        try {
            val l = requireNotNull(layout)
            val indices = selected(l,pages)
            if (signal.isCanceled) { destination.close(); result.onWriteCancelled(); return }
            ParcelFileDescriptor.AutoCloseOutputStream(destination).use { write(it,l,indices,signal) }
            if (signal.isCanceled) result.onWriteCancelled()
            else result.onWriteFinished(indices.map { PageRange(it,it) }.toTypedArray())
        } catch (_: Exception) {
            runCatching { destination.close() }
            if (signal.isCanceled) result.onWriteCancelled()
            else result.onWriteFailed("Impossible de préparer le ticket thermique.")
        }
    }
}
