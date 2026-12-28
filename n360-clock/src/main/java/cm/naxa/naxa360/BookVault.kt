package cm.naxa.naxa360

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.util.Base64
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal class BookScope private constructor(val id:String) {
    companion object {
        fun personal(origin:String,actor:String,site:String):BookScope {
            require((origin.startsWith("https://") || (isInstrumentedEndpoint(origin))) && validSite(actor) && validSite(site))
            return BookScope(digest("naxa360/personal-owner/v1|$origin|$actor|$site".toByteArray()))
        }
    }
}

private fun digest(value:ByteArray)=Base64.encodeToString(MessageDigest.getInstance("SHA-256")
    .digest(value),Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

internal object BookVault {
    private const val LIMIT=8*1024*1024+4096
    fun file(context:Context,id:String):File {
        require(id.matches(Regex("[a-zA-Z0-9_-]{43}")))
        return File(context.noBackupFilesDir,"n360-$id.bin")
    }

    private fun key(alias:String,create:Boolean):SecretKey {
        val store=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing=store.getKey(alias,null)
        if(existing!=null) return existing as SecretKey
        check(create)
        val params=KeyGenParameterSpec.Builder(alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).setRandomizedEncryptionRequired(true).build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").run {
            init(params)
            generateKey()
        }
    }

    internal fun seal(label:String,bytes:ByteArray):ByteArray {
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE,key("n360."+label,true))
        c.updateAAD(label.toByteArray())
        check(c.iv.size==12)
        return c.iv+c.doFinal(bytes)
    }

    internal fun unseal(label:String,bytes:ByteArray):ByteArray {
        require(bytes.size in 29..LIMIT)
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE,key("n360."+label,false),GCMParameterSpec(128,bytes,0,12))
        c.updateAAD(label.toByteArray())
        return c.doFinal(bytes,12,bytes.size-12)
    }

    internal fun replace(file:AtomicFile,bytes:ByteArray) {
        val output=file.startWrite()
        try {
            output.write(bytes)
            output.fd.sync()
            file.finishWrite(output)
        } catch(e:Exception) {
            file.failWrite(output)
            throw e
        }
        check(file.readFully().contentEquals(bytes))
    }

    @Synchronized fun open(context:Context,scope:BookScope,active:()->Boolean):PersonalBook =
        load(context,scope.id,true,active)

    @Synchronized internal fun load(context:Context,id:String,create:Boolean,active:()->Boolean):PersonalBook {
        check(active())
        val path=file(context,id)
        val atomic=AtomicFile(path)
        fun read():ByteArray? {
            if(!path.exists() && !File(path.path+".bak").exists()) return null
            return atomic.openRead().use {
                require(it.channel.size() in 29L..LIMIT.toLong())
                it.readBytes()
            }
        }
        val old=read()
        val label="book.v1."+id
        val book=if(old==null) {
            check(create)
            PersonalBook()
        } else Checkpoint.unpack(unseal(label,old))
        var revision=old?.let(::digest)
        check(active())
        book.attach(id) {
            synchronized(BookVault) {
                check(active() && read()?.let(::digest)==revision)
                val sealed=seal(label,Checkpoint.pack(book))
                check(active())
                replace(atomic,sealed)
                revision=digest(sealed)
            }
        }
        return book
    }
}
