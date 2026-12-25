package cm.naxa.tv
import org.junit.Test
import org.junit.Assert.*
class EditorialTest{
 @Test fun corpus(){
  for(game in 6..7)for(lang in 0..2){
   val questions=facts(game){f,e,a->listOf(f,e,a)[lang]}
   assertEquals(5,questions.map{it.question}.distinct().size)
   questions.forEach{assertEquals(3,it.choices.distinct().size);assertTrue(it.source.startsWith("https://"))}
  }
 }
}