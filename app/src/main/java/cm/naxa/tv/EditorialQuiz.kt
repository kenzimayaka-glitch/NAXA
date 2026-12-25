package cm.naxa.tv
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import kotlin.random.Random

data class Fact(val question:String,val choices:List<String>,val source:String)
fun facts(game:Int,t:TranslateTV):List<Fact>{
 val cm="https://data.un.org/legacy/en/iso/cm.html"
 val au="https://www.au.int/en/cities/addis-ababa"
 val un="https://www.un.org/our-work/official-languages"
 val goals="https://www.un.org/development/desa/en/news/sustainable/un-adopts-new-global-goals.html"
 return when(game){
  7->listOf(
   Fact(t("Capitale du Cameroun ?","Capital of Cameroon?","ما عاصمة الكاميرون؟"),listOf(t("Yaoundé","Yaoundé","ياوندي"),t("Douala","Douala","دوالا"),t("Garoua","Garoua","غاروا")),cm),
   Fact(t("Code monétaire du Cameroun ?","Currency code for Cameroon?","ما رمز عملة الكاميرون؟"),listOf("XAF","XOF","GHS"),cm),
   Fact(t("Année d’admission du Cameroun à l’ONU ?","When did Cameroon join the UN?","في أي عام انضمت الكاميرون للأمم المتحدة؟"),listOf("1960","1963","1972"),cm),
   Fact(t("Dans quelle région se situe le Cameroun ?","Which region includes Cameroon?","في أي منطقة تقع الكاميرون؟"),listOf(t("Afrique centrale","Middle Africa","وسط أفريقيا"),t("Afrique du Nord","North Africa","شمال أفريقيا"),t("Afrique de l’Est","East Africa","شرق أفريقيا")),cm),
   Fact(t("Siège de l’Union africaine ?","African Union headquarters?","أين يقع مقر الاتحاد الأفريقي؟"),listOf(t("Addis-Abeba","Addis Ababa","أديس أبابا"),t("Dakar","Dakar","داكار"),t("Le Caire","Cairo","القاهرة")),au))
  6->listOf(
   Fact(t("Combien de langues officielles à l’ONU ?","How many official UN languages?","كم لغة رسمية للأمم المتحدة؟"),listOf("6","4","8"),un),
   Fact(t("Quelle langue est officielle à l’ONU ?","Which language is official at the UN?","أي لغة رسمية في الأمم المتحدة؟"),listOf(t("Arabe","Arabic","العربية"),t("Italien","Italian","الإيطالية"),t("Portugais","Portuguese","البرتغالية")),un),
   Fact(t("Combien d’objectifs de développement durable ?","How many Sustainable Development Goals?","كم عدد أهداف التنمية المستدامة؟"),listOf("17","12","21"),goals),
   Fact(t("Année d’adoption des ODD ?","When were the SDGs adopted?","متى اعتُمدت أهداف التنمية المستدامة؟"),listOf("2015","2000","2020"),goals),
   Fact(t("Année cible du programme de développement durable adopté en 2015 ?","Target year of the sustainable development agenda adopted in 2015?","ما السنة المستهدفة لخطة التنمية المستدامة المعتمدة عام 2015؟"),listOf("2030","2040","2050"),goals))
  else->error("Unknown quiz")
 }
}
@Composable fun EditorialQuiz(game:Int,t:TranslateTV){
 val seed=rememberSaveable(game){Random.nextInt()}
 val deck=facts(game,t).shuffled(Random(seed))
 var picks by rememberSaveable(game){mutableStateOf(intArrayOf())}
 val i=picks.size
 if(i==deck.size){
  Text(t("Résultat","Score","النتيجة")+" "+picks.count{it==0}+" / "+i,Modifier.semantics{liveRegion=LiveRegionMode.Polite})
  deck.forEachIndexed{n,q->
   Text(q.question,style=MaterialTheme.typography.titleMedium)
   Text(t("Votre réponse","Your answer","إجابتك")+" · "+q.choices[picks[n]])
   Text(t("Bonne réponse","Correct answer","الإجابة الصحيحة")+" · "+q.choices.first())
   Text("2026-12-25 · "+q.source,style=MaterialTheme.typography.bodySmall)
  }
 }else{
  Text(t("Solo · 1 point par bonne réponse · correction à la fin","Solo · 1 point per correct answer · review at the end","فردي · نقطة لكل إجابة صحيحة · التصحيح في النهاية"))
  val q=deck[i]
  Text("${i+1} / ${deck.size} · "+q.question,Modifier.semantics{liveRegion=LiveRegionMode.Polite})
  q.choices.indices.shuffled(Random(seed+i+1)).forEach{option->
   Button(onClick={if(picks.size==i)picks=picks+option}){Text(q.choices[option])}
  }
 }
}