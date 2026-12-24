package cm.naxa.tv
import org.junit.Test
import org.junit.Assert.*
class TournamentTest {
 @Test fun allSizes(){
  for(n in 2..32){
   val rounds=schedule((1..n).map{it.toString()})
   assertEquals(n-1+n%2,rounds.size)
   rounds.forEach{assertEquals(it.size*2,it.flatMap{listOf(it.first,it.second)}.distinct().size)}
   assertEquals(n*(n-1)/2,rounds.flatten().map{setOf(it.first,it.second)}.distinct().size)
  }
 }
 @Test(expected=IllegalArgumentException::class) fun duplicate(){schedule(listOf("A","A"))}
}