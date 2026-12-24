package cm.naxa.kultiva

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.InputStream

class NativeBackupReadProgressTest {
    @Test fun preservesBytesWhenDocumentProviderReturnsZero() {
        val expected=byteArrayOf(0x41,0,0x7f,0x42)
        val stream=object:InputStream(){
            var cursor=0
            override fun read():Int=if(cursor==expected.size)-1 else expected[cursor++].toInt() and 0xff
            override fun read(buffer:ByteArray,offset:Int,length:Int):Int {
                if(cursor==0||cursor==2)return 0
                val next=read()
                if(next<0)return -1
                buffer[offset]=next.toByte()
                return 1
            }
        }
        assertArrayEquals(expected, NativeLocalRecovery.readBounded(stream))
    }

    @Test fun zeroBulkReadCannotBypassSizeLimit() {
        val stream=object:InputStream(){
            var remaining=NativeLocalRecovery.MAX_BYTES+1
            var bulkFilled=false
            override fun read():Int=if(remaining-- > 0) 0x41 else -1
            override fun read(buffer:ByteArray,offset:Int,length:Int):Int {
                if(bulkFilled&&remaining==1)return 0
                if(remaining<=0)return -1
                val size=minOf(length, remaining-1)
                buffer.fill(0x41,offset,offset+size)
                remaining-=size
                bulkFilled=true
                return size
            }
        }
        assertNull(NativeLocalRecovery.readBounded(stream))
    }
}
