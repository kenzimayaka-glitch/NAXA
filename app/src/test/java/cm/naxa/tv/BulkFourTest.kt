package cm.naxa.tv
import org.junit.Test
import org.junit.Assert.*
import java.io.ByteArrayOutputStream
class BulkFourTest{
 private val hash="ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
 private fun copy(value:String,count:Long=3):String{
  val out=ByteArrayOutputStream()
  verifyCopy(value.byteInputStream(),out,count,hash)
  return out.toString()
 }
 @Test fun exact(){assertEquals("abc",copy("abc"))}
 @Test(expected=IllegalArgumentException::class) fun truncated(){copy("ab")}
 @Test(expected=IllegalArgumentException::class) fun oversized(){copy("abcd")}
 @Test(expected=IllegalArgumentException::class) fun wrongDigest(){copy("abd")}
 @Test fun resume(){assertEquals(0L,resumePoint(96000,100000));assertEquals(25000L,resumePoint(25000,100000))}
 @Test fun outcome(){
  val end=listOf(0,1,4,3,8).fold(" ".repeat(9),::move)
  assertEquals('X',lineWinner(end))
  assertTrue(runCatching{move(end,2)}.isFailure)
  assertNull(lineWinner("XOXXOOOXX"))
 }
 @Test fun pairs(){
  val p=Pairs(listOf(1,2,2,1)).choose(0).choose(3)
  assertEquals(setOf(0,3),p.found)
  assertTrue(runCatching{p.choose(0)}.isFailure)
  assertEquals(4,p.choose(1).choose(2).found.size)
  assertEquals(2,Pairs(listOf(1,2)).choose(0).choose(1).open.size)
 }
}