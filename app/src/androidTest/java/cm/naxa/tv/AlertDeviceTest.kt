package cm.naxa.tv
import android.app.NotificationManager
import android.app.job.JobScheduler
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
class AlertDeviceTest{
 @Test fun release(){
  val ctx=InstrumentationRegistry.getInstrumentation().targetContext
  val manager=ctx.getSystemService(NotificationManager::class.java)
  val prefs=ctx.getSharedPreferences("display",0)
  val job=ctx.getSystemService(JobScheduler::class.java)
  val msg=Release(BuildConfig.VERSION_CODE+1,"9","",123L,"",listOf("Guide","Live","Chat"))
  fun found()=manager.activeNotifications.firstOrNull{it.id==204}
  fun awaitState(present:Boolean){
   repeat(50){if((found()!=null)==present)return;Thread.sleep(100)}
   assertEquals(present,found()!=null)
  }
  try{
   prefs.edit().remove("seen").putBoolean("alerts",true).commit()
   configureReleaseJob(ctx,true,"fr")
   assertTrue(job.getPendingJob(204)!!.isPeriodic)
   assertTrue(job.getPendingJob(204)!!.isPersisted)
   publishRelease(ctx,msg,"fr");awaitState(true)
   assertEquals(2,found()!!.notification.actions.size)
   assertEquals("NAXA TV 9 · 123 octets",found()!!.notification.extras.getCharSequence("android.title").toString())
   found()!!.notification.actions[1].actionIntent.send()
   awaitState(false)
   publishRelease(ctx,msg,"fr");Thread.sleep(500);awaitState(false)
   publishRelease(ctx,msg.copy(code=msg.code+1),"ar");awaitState(true)
   publishRelease(ctx,null,"ar");awaitState(false)
  }finally{
   configureReleaseJob(ctx,false,"fr")
   prefs.edit().remove("seen").remove("alerts").commit()
  }
  assertNull(job.getPendingJob(204))
 }
}