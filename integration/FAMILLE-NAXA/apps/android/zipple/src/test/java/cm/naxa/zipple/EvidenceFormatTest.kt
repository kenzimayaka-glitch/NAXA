package cm.naxa.zipple

import org.junit.Assert.*
import org.junit.Test

class EvidenceFormatTest {
    @Test fun metadataCannotRelabelAPreviousFile(){
        val pdf="%PDF-1.7".toByteArray()
        val jpg=byteArrayOf(-1,-40,-1,0,1,2,3,4,5)
        val png=byteArrayOf(-119,80,78,71,13,10,26,10)
        val records=mapOf("image/jpeg" to jpg,"image/png" to png,"application/pdf" to pdf)
        for((declared,_) in records)for((actual,bytes) in records)
            assertEquals(declared==actual,evidenceFormatMatches(declared,bytes))
    }
    @Test fun rejectUnknownShortAndOversizeFiles(){
        assertFalse(evidenceFormatMatches("application/octet-stream","%PDF-1.7".toByteArray()))
        assertFalse(evidenceFormatMatches("application/pdf","%PDF".toByteArray()))
        assertFalse(evidenceFormatMatches("application/pdf","%PDF-1.7".toByteArray()+ByteArray(2097152)))
    }
}
