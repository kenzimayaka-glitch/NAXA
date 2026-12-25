package cm.naxa.tv

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.selection.SelectionContainer
import kotlinx.coroutines.*
import org.json.JSONObject

@Composable fun QuizDuel(token:String,t:TranslateTV,request:(JSONObject)->JSONObject={args->
 JSONObject(Api.request("/rest/v1/rpc/tv_quiz",args,token))
}){
 var open by rememberSaveable{mutableStateOf(false)}
 var code by rememberSaveable{mutableStateOf("")}
 var room by rememberSaveable{mutableStateOf("")}
 var state by remember(token,room){mutableStateOf<JSONObject?>(null)}
 var busy by remember{mutableStateOf(false)}
 var error by remember{mutableStateOf(false)}
 val scope=rememberCoroutineScope()
 fun send(action:String,game:Int=6,choice:Int?=null){
  if(busy)return
  busy=true
  val args=JSONObject().put("p_action",action).put("p_game",game)
  if(action!="create")args.put("p_room",if(action=="join")code.trim() else room)
  if(choice!=null)args.put("p_pick",choice).put("p_round",state!!.getInt("round"))
  scope.launch{
   try{
    val result=withContext(Dispatchers.IO){request(args)}
    val id=result.getString("id")
    if(room==id)state=result else room=id
    error=false
   }catch(e:CancellationException){throw e}
   catch(_:Exception){error=true}
   finally{busy=false}
  }
 }
 LaunchedEffect(open,room){
  if(open&&room.isNotEmpty())while(isActive){
   if(state?.optBoolean("done")!=true&&!error)send("read")
   delay(1500)
  }
 }
 TextButton(onClick={open=!open}){Text(t("Duel quiz privé","Private quiz duel","تحدي خاص"))}
 if(!open)return
 Column{
  if(error)Text(t("Action refusée ou réseau indisponible","Action refused or offline","تعذر تنفيذ الطلب"))
  if(room.isEmpty()){
   Text(t("Deux joueurs · 5 questions · 20 s par question · 1 point par bonne réponse · égalité possible","Two players · 5 questions · 20 s each · 1 point per correct answer · ties allowed","لاعبان · ٥ أسئلة · ٢٠ ثانية للسؤال · نقطة للصواب · التعادل ممكن"))
   for(g in 6..7)Button(enabled=!busy,onClick={send("create",g)}){Text(gameLabels(t)[g])}
   OutlinedTextField(code,{code=it.take(36)},label={Text(t("Code privé","Private code","الرمز الخاص"))})
   Button(enabled=!busy&&code.length==36,onClick={send("join")}){Text(t("Rejoindre","Join","انضمام"))}
  }else{
   SelectionContainer{Text(room)}
   val s=state
   if(s!=null){
    when{
     s.getBoolean("done")->{
      Text(t("Score · vous / adversaire","Score · you / opponent","النتيجة · أنت / الخصم")+" "+s.getInt("mine")+" / "+s.getInt("other"))
      val lang=t("0","1","2").toInt()
      val review=s.optJSONArray("review")
      if(review!=null)for(i in 0 until review.length()){
       val item=review.getJSONObject(i)
       Text("${i+1}. "+item.getJSONArray("prompt").getString(lang))
       Text(t("Votre réponse","Your answer","إجابتك")+" · "+(item.optJSONArray("picked")?.getString(lang)?:t("Sans réponse","No answer","بدون إجابة")))
       Text(t("Bonne réponse","Correct answer","الإجابة الصحيحة")+" · "+item.getJSONArray("answer").getString(lang))
      }
     }
     s.getBoolean("waiting")->Text(t("En attente du second joueur","Waiting for challenger","بانتظار اللاعب الثاني"))
     else->{
      val lang=t("0","1","2").toInt()
      Text(s.getInt("round").toString()+"/5 · "+s.getInt("seconds")+" s")
      Text(s.getJSONArray("prompt").getString(lang))
      for(i in 0..2)Button(enabled=!busy&&!s.getBoolean("answered"),onClick={send("answer",choice=i)}){Text(s.getJSONArray("options").getJSONArray(i).getString(lang))}
      if(s.getBoolean("answered"))Text(t("Réponse enregistrée","Answer saved","تم حفظ الإجابة"))
     }
    }
   }
   if(error)TextButton(enabled=!busy,onClick={send("read")}){Text(t("Réessayer","Retry","إعادة المحاولة"))}
   TextButton(enabled=!busy,onClick={room="";code="";error=false}){Text(t("Fermer le duel","Close duel","إغلاق التحدي"))}
  }
 }
}