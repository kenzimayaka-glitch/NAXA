package cm.naxa.tv
import android.app.job.JobScheduler
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.Assert.*
class BootTest{
 private val ctx=InstrumentationRegistry.getInstrumentation().targetContext
 @Test fun prepare(){configureReleaseJob(ctx,true,"ar")}
 @Test fun checkAfterBoot(){
  val job=ctx.getSystemService(JobScheduler::class.java).getPendingJob(204)!!
  assertTrue(job.isPersisted)
  assertEquals("ar",job.extras.getString("locale"))
  configureReleaseJob(ctx,false,"ar")
 }
}