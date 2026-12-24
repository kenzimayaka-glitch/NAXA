package cm.naxa.tv

import java.io.*
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.security.MessageDigest
import kotlinx.coroutines.*

fun verifyCopy(input:InputStream,out:OutputStream,bytes:Long,hash:String,checkActive:()->Unit={}){
 require(bytes>0 && hash.matches(Regex("[a-f0-9]{64}")))
 val md=MessageDigest.getInstance("SHA-256")
 val buf=ByteArray(65536)
 var size=0L
 while(true){
  checkActive()
  val n=input.read(buf)
  if(n<0)break
  size+=n
  require(size<=bytes)
  md.update(buf,0,n)
  out.write(buf,0,n)
 }
 require(size==bytes && md.digest().joinToString(""){"%02x".format(it)}==hash)
}

suspend fun download(url:String,bytes:Long,hash:String,target:File)=withContext(Dispatchers.IO){
 require(url.startsWith("https://"))
 val dir=requireNotNull(target.parentFile)
 dir.mkdirs()
 require(bytes>0 && bytes<dir.usableSpace-16_777_216L)
 val tmp=File.createTempFile("part",null,dir)
 val conn=URL(url).openConnection() as HttpsURLConnection
 try{
  conn.connectTimeout=12000
  conn.readTimeout=20000
  conn.instanceFollowRedirects=false
  conn.setRequestProperty("Accept-Encoding","identity")
  require(conn.responseCode==200)
  conn.inputStream.use{input->tmp.outputStream().use{output->
   verifyCopy(input,output,bytes,hash){ensureActive()}
  }}
  ensureActive()
  check(tmp.renameTo(target))
 }finally{conn.disconnect();tmp.delete()}
}
fun resumePoint(position:Long,duration:Long)=if(position<5000L || (duration>0 && duration-position<10000L))0L else position
