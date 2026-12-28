package cm.naxa.naxa360

import java.io.*
import java.security.MessageDigest
import java.util.UUID

internal fun bookHash(bytes:ByteArray):String {
    val alphabet="0123456789abcdef"
    return buildString(64) {
        MessageDigest.getInstance("SHA-256").digest(bytes).forEach {
            val n=it.toInt() and 255
            append(alphabet[n ushr 4])
            append(alphabet[n and 15])
        }
    }
}

internal data class BookWrite(val operation:String, val value:ByteArray) {
    val hash=bookHash(value)
    init { require(UUID.fromString(operation).toString()==operation && value.size in 8..4194304) }
}

internal data class BookCursor(val revision:Long=0, val baseline:String="", val pending:BookWrite?=null) {
    init {
        require(revision>=0 && ((revision==0L && baseline.isEmpty()) ||
            (revision>0 && baseline.matches(Regex("[0-9a-f]{64}")))))
    }
}

// One authenticated envelope binds the book to its synchronization cursor and unsent write.
internal object Checkpoint {
    private const val FORMAT=0x4e334232
    fun pack(book:PersonalBook):ByteArray {
        val bytes=ByteArrayOutputStream()
        val cursor=book.cursor
        DataOutputStream(bytes).use { out ->
            fun block(value:ByteArray) {
                out.writeInt(value.size)
                out.write(value)
            }
            out.writeInt(FORMAT)
            block(BookCodec.encode(book))
            out.writeLong(cursor.revision)
            out.writeUTF(cursor.baseline)
            out.writeBoolean(cursor.pending!=null)
            cursor.pending?.let { out.writeUTF(it.operation); block(it.value) }
        }
        return bytes.toByteArray()
    }

    fun unpack(raw:ByteArray):PersonalBook=DataInputStream(raw.inputStream()).use { input ->
        fun block():ByteArray {
            val size=input.readInt()
            require(size in 8..4194304 && size<=input.available())
            return ByteArray(size).also { input.readFully(it) }
        }
        when(input.readInt()) {
            1 -> BookCodec.decode(raw)
            FORMAT -> {
                val book=BookCodec.decode(block())
                val rev=input.readLong()
                val hash=input.readUTF()
                val pending=if(input.readBoolean()) BookWrite(input.readUTF(),block()) else null
                require(input.read()==-1)
                book.cursor=BookCursor(rev,hash,pending)
                book
            }
            else -> throw IOException("Unknown local format")
        }
    }
}
