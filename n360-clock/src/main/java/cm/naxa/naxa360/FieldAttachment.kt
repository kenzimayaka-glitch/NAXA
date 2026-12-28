package cm.naxa.naxa360

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.AtomicFile
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.UUID
import org.json.JSONObject

internal data class StoredProof(val key:UUID,val size:Int,val digest:String)

internal object FieldAttachment {
    const val LIMIT=4194304

    fun read(stream:InputStream,limit:Int):ByteArray {
        require(limit in 1..LIMIT)
        val out=ByteArrayOutputStream()
        val buffer=ByteArray(8192)
        while(true) {
            val n=stream.read(buffer,0,minOf(buffer.size,limit-out.size()+1))
            if(n<0)break
            require(n>0 && out.size()+n<=limit)
            out.write(buffer,0,n)
        }
        require(out.size()>0)
        return out.toByteArray()
    }

    fun document(resolver:ContentResolver,uri:Uri,model:Boolean):ByteArray {
        require(uri.scheme=="content" && !uri.authority.isNullOrBlank())
        return requireNotNull(resolver.openInputStream(uri)).use { read(it,if(model)262144 else LIMIT) }
    }

    // Only the fixed, image-required schema can be selected. Never retain the
    // document, remote asset identity or any field as an access decision.
    fun validateModel(version:Int,bytes:ByteArray) {
        require(bytes.size in 1..262144)
        if(bytes.size>=2 && bytes[0]==80.toByte() && bytes[1]==75.toByte()) {
            FieldImports.xlsx(version,bytes)
        } else {
            require(bytes.size<=8192)
            val raw=bytes.decodeToString(throwOnInvalidSequence=true)
            require(raw.count { it=='{' || it=='[' }<=16)
            val parser=org.json.JSONTokener(raw)
            val asset=parser.nextValue() as JSONObject
            require(parser.nextClean()=='\u0000' && asset.length()==1 && asset.has("content"))
            FieldImports.kobo(version,asset)
        }
    }

    // Strip metadata and external payloads. The digest refers to this exact
    // normalized PNG, never to the provider URI or original camera file.
    fun normalize(ref:FieldRef,bytes:ByteArray):ByteArray {
        require(bytes.size in 8..LIMIT)
        val options=BitmapFactory.Options().apply { inJustDecodeBounds=true }
        BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)
        FieldPhoto.inspect(ref,requireNotNull(options.outMimeType),bytes)
        val w=options.outWidth
        val h=options.outHeight
        require(w in 1..8192 && h in 1..8192 && w.toLong()*h<=32000000L)
        var sample=1
        while(maxOf(w,h)>1536*sample)sample*=2
        val decoded=requireNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size,
            BitmapFactory.Options().apply { inSampleSize=sample; inPreferredConfig=Bitmap.Config.ARGB_8888 }))
        try {
            val longest=maxOf(decoded.width,decoded.height)
            val image=if(longest<=960)decoded else Bitmap.createScaledBitmap(decoded,
                maxOf(1,decoded.width*960/longest),maxOf(1,decoded.height*960/longest),true)
            return try {
                val out=ByteArrayOutputStream()
                check(image.compress(Bitmap.CompressFormat.PNG,100,out))
                out.toByteArray().also { FieldPhoto.inspect(ref,"image/png",it) }
            } finally { if(image!==decoded)image.recycle() }
        } finally { decoded.recycle() }
    }
}

// The encrypted manifest commits the immutable file identifier and its digest.
// A replacement is staged first, so an interrupted operation keeps the old proof.
internal class FieldProofFiles(private val root:File,private val label:String) {
    private fun file(key:UUID)=AtomicFile(File(root,"$label.proof.$key"))
    private fun alias(revision:Int)="$label.image.$revision"
    fun stage(revision:Int,png:ByteArray,allowed:()->Boolean):StoredProof {
        val proof=StoredProof(UUID.randomUUID(),png.size,bookHash(png))
        val sealedBytes=BookVault.seal(alias(revision),png)
        check(allowed())
        BookVault.replace(file(proof.key),sealedBytes)
        return proof
    }
    fun cleanup(referenced:Set<UUID>) {
        val prefix="$label.proof."
        root.list().orEmpty().filter { it.startsWith(prefix) }.forEach { name ->
            val raw=name.removePrefix(prefix).removeSuffix(".bak").removeSuffix(".new")
            val key=runCatching { UUID.fromString(raw) }.getOrNull()
            if(key!=null && key !in referenced)file(key).delete()
        }
    }
    fun delete(proof:StoredProof) { file(proof.key).delete() }
    fun load(revision:Int,proof:StoredProof):ByteArray {
        require(proof.size in 8..FieldAttachment.LIMIT)
        val bytes=file(proof.key).openRead().use {
            check(it.channel.size()==proof.size+28L)
            it.readBytes()
        }
        return BookVault.unseal(alias(revision),bytes).also {
            check(it.size==proof.size && bookHash(it)==proof.digest)
        }
    }
}
