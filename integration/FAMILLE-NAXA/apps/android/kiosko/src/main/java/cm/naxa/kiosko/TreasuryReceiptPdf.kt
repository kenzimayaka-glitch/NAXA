package cm.naxa.kiosko

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

internal fun treasuryReceiptPdfLines(receipt:TreasuryReceipt):List<String> = buildList {
 add("KIOSKO — Reçu déclaratif")
 add("Référence : ${receipt.eventId}")
 if(receipt.kind=="close"){
  add("Espèces comptées : ${checkNotNull(receipt.counted)} FCFA")
  add("Écart déclaré : ${checkNotNull(receipt.variance)} FCFA")
 }else add("Montant déclaré : ${receipt.amount} FCFA")
 add("Ce document ne confirme aucun paiement opérateur.")
}

internal fun writeTreasuryReceiptPdf(receipt:TreasuryReceipt,output:OutputStream){
 val doc=PdfDocument()
 try {
  val page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,1).create())
  try {
   val ink=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.BLACK}
   treasuryReceiptPdfLines(receipt).forEachIndexed{index,line->
    ink.textSize=if(index==0)20f else 12f
    page.canvas.drawText(line,40f,60f+index*26f,ink)
   }
  }finally{doc.finishPage(page)}
  doc.writeTo(output)
 }finally{doc.close()}
}
