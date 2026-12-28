package cm.naxa.campus237

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

internal data class ExamSheet(val bitmap:Bitmap,val pages:Int)

// Render only validated, already visible fields of one current result. Do not
// open an external PDF, create a share URI or persist any named private file.
internal fun renderExamSheet(context:Context,lines:List<String>,page:Int):ExamSheet {
    require(lines.size in 2..24 && lines.all { it.isNotBlank() && it.length<=1024 })
    val ink=TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize=17f;color=Color.rgb(17,42,73) }
    fun block(text:String)=StaticLayout.Builder.obtain(text,0,text.length,ink,515)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(true).setLineSpacing(1f,1.08f).build()
    val header=block(lines.first())
    val groups=mutableListOf(mutableListOf<StaticLayout>())
    var pos=76+header.height
    for(text in lines.drop(1)){
        val item=block(text)
        require(76+header.height+item.height<=773)
        if(pos+item.height>773){groups.add(mutableListOf());pos=76+header.height}
        groups.last().add(item)
        pos+=item.height+12
    }
    require(page in groups.indices)
    val file=File.createTempFile("edu-", ".tmp",context.noBackupFilesDir)
    try {
        ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_WRITE).use { fd->
            // Unlink while empty. The descriptor is the only way to access the bytes.
            check(file.delete())
            val doc=PdfDocument()
            try {
                for((index,group) in groups.withIndex()) {
                    val sheet=doc.startPage(PdfDocument.PageInfo.Builder(595,842,index+1).create())
                    try {
                        val c=sheet.canvas
                        c.drawColor(Color.WHITE)
                        fun draw(layout:StaticLayout,y:Int){
                            c.save()
                            c.translate(40f,y.toFloat())
                            layout.draw(c)
                            c.restore()
                        }
                        draw(header,34)
                        var y=76+header.height
                        for(layout in group){draw(layout,y);y+=layout.height+12}
                        c.drawLine(40f,785f,555f,785f,ink)
                        draw(block(context.getString(R.string.edu_private_page,index+1,groups.size)),795)
                    } finally { doc.finishPage(sheet) }
                }
                ParcelFileDescriptor.AutoCloseOutputStream(ParcelFileDescriptor.dup(fd.fileDescriptor)).use {
                    doc.writeTo(it)
                }
            } finally { doc.close() }
            PdfRenderer(ParcelFileDescriptor.dup(fd.fileDescriptor)).use { pdf->
                check(pdf.pageCount==groups.size)
                val image=Bitmap.createBitmap(1190,1684,Bitmap.Config.ARGB_8888)
                pdf.openPage(page).use {
                    it.render(image,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                }
                return ExamSheet(image,pdf.pageCount)
            }
        }
    } finally { if(file.exists())file.delete() }
}

@Composable internal fun PrivateExamSheet(lines:List<String>) {
    val context=LocalContext.current
    key(lines) {
        var open by remember {mutableStateOf(false)}
        var page by remember {mutableIntStateOf(0)}
        BackHandler(open){open=false;page=0}
        OutlinedButton(onClick={open=!open;page=0},modifier=Modifier.fillMaxWidth()
            .heightIn(min=52.dp).testTag("edu-exam-preview")) {
            Text(stringResource(if(open)R.string.edu_private_close else R.string.edu_private_preview))
        }
        if(open)key(page) {
            val requested=page
            var sheet by remember {mutableStateOf<ExamSheet?>(null)}
            var failed by remember {mutableStateOf(false)}
            LaunchedEffect(context,lines,page){
                try { sheet=withContext(Dispatchers.IO){ renderExamSheet(context,lines,requested) } }
                catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(_:Exception){failed=true}
            }
            val visible=sheet
            if(visible==null){
                Text(stringResource(if(failed)R.string.edu_private_error else R.string.edu_private_loading),
                    modifier=Modifier.semantics{liveRegion=LiveRegionMode.Polite})
            }else{
                Text(lines.first(),style=MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.edu_private_page,page+1,visible.pages),
                    Modifier.testTag("edu-preview-page").semantics{liveRegion=LiveRegionMode.Polite})
                // The full accessible source text is immediately above this image.
                Image(visible.bitmap.asImageBitmap(),null,Modifier.fillMaxWidth().aspectRatio(595f/842f)
                    .testTag("edu-private-sheet"))
                if(visible.pages>1) Row(Modifier.fillMaxWidth()) {
                    TextButton(onClick={if(page==requested && page>0)page--},enabled=page>0,modifier=Modifier.weight(1f)
                        .heightIn(min=48.dp).testTag("edu-sheet-prev")) { Text(stringResource(R.string.edu_private_previous)) }
                    TextButton(onClick={if(page==requested && page+1<visible.pages)page++},enabled=page+1<visible.pages,modifier=Modifier.weight(1f)
                        .heightIn(min=48.dp).testTag("edu-sheet-next")) { Text(stringResource(R.string.edu_private_next)) }
                }
            }
        }
    }
}
