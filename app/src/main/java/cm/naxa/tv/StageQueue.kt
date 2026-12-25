package cm.naxa.tv

data class StageEntry(val state:String,val invited:Boolean,val confirmed:Boolean,val video:Boolean,val muted:Boolean){
 val canAccept get()=state=="waiting" && invited && !confirmed
 val accepted get()=(state=="waiting" || state=="live") && invited && confirmed
}
enum class StageAction { REQUEST, WITHDRAW, ACCEPT_AUDIO, ACCEPT_VIDEO }

// Reread the viewer's queue even after an interrupted write. Never replay a mutation on timeout.
fun reconcileStage(room:String,action:StageAction,mutate:()->Unit,read:()->Map<String,StageEntry>):Pair<Map<String,StageEntry>,Boolean>{
 try { mutate() }
 catch(e:java.util.concurrent.CancellationException){throw e}
 catch(_:Exception){ /* The server may already have committed the change. */ }
 val fresh=read()
 val current=fresh[room]
 val matches=when(action){
  StageAction.REQUEST->current?.state=="waiting" && !current.confirmed
  StageAction.WITHDRAW->current==null
  StageAction.ACCEPT_VIDEO->current?.accepted==true && current.video
  StageAction.ACCEPT_AUDIO->current?.accepted==true && !current.video
 }
 return fresh to matches
}
