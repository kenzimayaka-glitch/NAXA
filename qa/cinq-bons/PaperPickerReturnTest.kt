package cm.naxa.bootik

import android.accessibilityservice.AccessibilityServiceInfo
import android.view.accessibility.AccessibilityWindowInfo
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Rect
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Base64
import android.view.InputDevice
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
class PaperPickerReturnTest {
 @get:Rule val rule=createComposeRule()
 private val instrumentation=InstrumentationRegistry.getInstrumentation()
 private fun id()=UUID.randomUUID().toString()
 private val stem="bk"+id().take(7)

 // Only the system file chooser may select the file. Never inject an activity
 // result, pass the URI to BOOTIK or substitute a DocumentsProvider.
 private fun find(node:AccessibilityNodeInfo,match:(AccessibilityNodeInfo)->Boolean):AccessibilityNodeInfo?{
  if(node.isVisibleToUser&&match(node))return node
  for(i in 0 until node.childCount){
   val child=node.getChild(i)?:continue
   find(child,match)?.let{return it}
  }
  return null
 }
 private fun tap(node:AccessibilityNodeInfo){
  val bounds=Rect()
  node.getBoundsInScreen(bounds)
  check(!bounds.isEmpty)
  val start=SystemClock.uptimeMillis()
  for(action in listOf(MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP)){
   val event=MotionEvent.obtain(start,SystemClock.uptimeMillis(),action,bounds.exactCenterX(),bounds.exactCenterY(),0)
   try{
    event.source=InputDevice.SOURCE_TOUCHSCREEN
    check(instrumentation.uiAutomation.injectInputEvent(event,true))
   }finally{event.recycle()}
   SystemClock.sleep(75)
  }
 }
 private val automation by lazy { instrumentation.uiAutomation }

 private fun observeWindows(){
  val info=automation.serviceInfo
  info.flags=info.flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
   AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
  automation.serviceInfo=info
 }
 private fun documentsPackage(name:String):Boolean =
  name.endsWith(".documentsui",true) || name.endsWith(".documentsui.module",true)

 private fun chooseLocalPng(){
  val start=SystemClock.uptimeMillis()
  val seen=linkedSetOf<String>()
  var chooser=false
  var tapped=false
  var drawer=false
  var downloads=false
  var opened=false
  var attempts=0
  var listRequested=false
  var appearedAt=0L
  val diagnostics=linkedSetOf<String>()
  var selectedAt=0L
  var lastNav=0L
  var lastIds=emptyList<String>()
  while(SystemClock.uptimeMillis()-start<45000){
   SystemClock.sleep(300)
   val now=SystemClock.uptimeMillis()
   if(tapped){
    var resumed=false
    instrumentation.runOnMainSync{
     resumed=ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
      .any{it.packageName=="cm.naxa.bootik"&&it.hasWindowFocus()}
    }
    if(resumed)return
   }
   // On API 35 the active accessibility root can still refer to BOOTIK, an
   // overlay or the system chooser. Track every visible application window.
   val windows=automation.windows
   val roots=(windows.mapNotNull{it.root}+listOfNotNull(automation.rootInActiveWindow)).distinctBy{it.windowId}
   roots.mapNotNullTo(seen){it.packageName?.toString()}
   // Capture only file chooser and system dialog labels on this disposable emulator.
   val foreground=windows.firstOrNull{it.isFocused}?.root?:automation.rootInActiveWindow
   if(foreground!=null&&now-lastNav>900){
    val pkg=foreground.packageName?.toString().orEmpty()
    if(pkg=="android"||documentsPackage(pkg)){
     find(foreground){
      val label=it.text?.toString()?:it.contentDescription?.toString()
      if(label!=null&&diagnostics.size<60)diagnostics.add(pkg+":"+label.take(55))
      false
     }
    }
    if(pkg=="android"){
     // Only dismiss a benign first-use hint or wait for a slow process.
     val hint=find(foreground){it.isEnabled&&it.text?.toString()?.lowercase() in
      listOf("got it","compris")}
     if(hint!=null){tap(hint);lastNav=now;continue}
    }
   }
   val root=roots.firstOrNull{documentsPackage(it.packageName?.toString().orEmpty())}?:continue
   chooser=true
   if(now-lastNav<900)continue
   // The centre of an image tile may be the preview. Prefer the name column in list mode.
   if(!listRequested&&foreground?.windowId==root.windowId){
    val list=find(root){it.contentDescription?.toString()=="List view"&&it.isEnabled}
    if(list!=null){
     if(!list.performAction(AccessibilityNodeInfo.ACTION_CLICK))tap(list)
     listRequested=true;lastNav=now;appearedAt=0L;continue
    }
   }
   val ids=linkedSetOf<String>()
   val own=find(root){
    it.viewIdResourceName?.let{res->ids.add(res.substringAfter(":id/"))}
    it.text?.toString()=="$stem.png"||it.contentDescription?.toString()?.substringBefore(",")=="$stem.png"
   }
   lastIds=ids.take(40)
   if(tapped&&now-selectedAt>1100){
    val confirm=roots.firstNotNullOfOrNull{window->
     if(!documentsPackage(window.packageName?.toString().orEmpty()))null
     else find(window){it.isEnabled&&(it.text?.toString()?.lowercase() in listOf("open","select","ouvrir","sélectionner")||
       it.viewIdResourceName?.endsWith(":id/button_select")==true)}
    }
    if(confirm!=null){if(!confirm.performAction(AccessibilityNodeInfo.ACTION_CLICK))tap(confirm);opened=true;lastNav=now;continue}
   }
   if(!tapped||now-selectedAt>4200){
    if(own!=null&&attempts<5){
     if(appearedAt==0L)appearedAt=now
     if(now-appearedAt<1800||foreground?.windowId!=root.windowId)continue
     val bounds=Rect()
     own.getBoundsInScreen(bounds)
     check(!bounds.isEmpty)
     val x=bounds.left+bounds.width()*2/5
     val y=bounds.centerY()
     diagnostics.add("item=$bounds id="+own.viewIdResourceName+" mode="+attempts+" enabled="+own.isEnabled+" focusable="+own.isFocusable+" selected="+own.isSelected)
     // Use real shell input events within the row identified by its exact name.
     // Different DocumentsUI variants expose a non-clickable RecyclerView cell.
     fun input(event:String){
      val fd=automation.executeShellCommand("input $event")
      android.os.ParcelFileDescriptor.AutoCloseInputStream(fd).use{it.readBytes()}
     }
     when(attempts){
      0->input("tap $x $y")
      1->{
       val focused=own.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
       diagnostics.add("focus=$focused")
       if(focused)input("keyevent KEYCODE_ENTER")
       else input("tap $x "+(bounds.top+bounds.height()/3))
      }
      2->{
       input("tap $x $y")
       input("tap $x $y")
      }
      3->{
       input("swipe $x $y $x $y 800")
      }
      4->{
       val selected=own.performAction(AccessibilityNodeInfo.ACTION_SELECT)
       diagnostics.add("selected=$selected")
       if(selected||own.isFocused)input("keyevent KEYCODE_DPAD_CENTER")
       else input("tap "+bounds.centerX()+" $y")
      }
     }
     attempts++
     tapped=true
     selectedAt=now
     continue
    }
    // Files can be published to Downloads before Recents refreshes.
    if(now-start>4000&&!downloads){
     val folder=find(root){it.text?.toString() in listOf("Downloads","Téléchargements")&&it.isEnabled}
     if(folder!=null){tap(folder);downloads=true;lastNav=now;continue}
     if(!drawer){
      val menu=find(root){
       it.contentDescription?.toString() in listOf("Show roots","Show navigation drawer","Open navigation drawer","Navigate up")
      }
      if(menu!=null){tap(menu);drawer=true;lastNav=now}
     }
    }
   }
  }
  error("DocumentsUI timeout: windows=$seen, ids=$lastIds, chooser=$chooser, Downloads=$downloads, file tapped=$tapped, Open=$opened, attempts=$attempts, labels=$diagnostics")
 }

 @Test fun localFileReturnsToBootikBeforeConfirmationAndCanBeRead(){
  val resolver=instrumentation.targetContext.contentResolver
  val column=MediaStore.MediaColumns.DISPLAY_NAME
  val uri=requireNotNull(resolver.insert(MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),ContentValues().apply{
   put(column,"$stem.png")
   put(MediaStore.MediaColumns.MIME_TYPE,"image/png")
   put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS)
   put(MediaStore.MediaColumns.IS_PENDING,1)
  }))
  try{
   val png=Bitmap.createBitmap(320,180,Bitmap.Config.ARGB_8888)
   try{
    png.eraseColor(Color.WHITE)
    for(y in 55..75)for(x in 60..200)png.setPixel(x,y,Color.BLUE)
    requireNotNull(resolver.openOutputStream(uri)).use{check(png.compress(Bitmap.CompressFormat.PNG,100,it))}
   }finally{png.recycle()}
   check(resolver.update(uri,ContentValues().apply{put(MediaStore.MediaColumns.IS_PENDING,0)},null,null)==1)
   val site=id()
   val activity=id()
   val order=id()
   val no=id()
   val session=BootikSession("disposable",id(),id(),"promoteur",listOf(BootikSite(site,"Test")),Long.MAX_VALUE)
   val doc=JSONObject().put("order_id",order).put("document_no",no).put("document_type","br")
    .put("can_upload_paper",true).put("fiscal",false)
   val current=mutableStateOf(doc)
   val uploads=AtomicInteger()
   val reads=AtomicInteger()
   var stored=""
   var metadata=JSONObject()
   val client=BootikApi("https://unused.invalid",fixtureRequest={path,body,token->
    assertEquals("operation",path)
    assertEquals(session.token,token)
    assertEquals("network-delivery-document",body.getString("action"))
    assertEquals(site,body.getString("site_id"))
    val request=body.getJSONObject("payload")
    assertEquals(activity,request.getString("activity_id"))
    assertEquals(order,request.getString("order_id"))
    assertEquals(no,request.getString("document_no"))
    val result=when(request.getString("kind")){
     "logistics-paper-upload"->{
      assertEquals(1,uploads.incrementAndGet())
      stored=request.getString("image_base64")
      val bytes=Base64.decode(stored,Base64.DEFAULT)
      val bitmap=requireNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size))
      try{
       assertEquals(320,bitmap.width)
       assertEquals(180,bitmap.height)
       assertEquals(Color.BLUE,bitmap.getPixel(100,65))
       assertEquals(Color.WHITE,bitmap.getPixel(12,12))
      }finally{bitmap.recycle()}
      val hash=MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it.toInt() and 255)}
      metadata=JSONObject().put("sha256",hash).put("deposited_at","2026-12-25")
      JSONObject(doc.toString()).put("can_upload_paper",false).put("paper_copy",metadata)
     }
     "logistics-paper-read"->{
      assertEquals(1,reads.incrementAndGet())
      JSONObject(doc.toString()).put("paper_copy",metadata).put("image_base64",stored)
     }
     else->error("Unexpected request")
    }
    JSONObject().put("app_id","BOOTIK").put("organization_id",session.organization).put("member_id",session.member)
     .put("site_id",site).put("action","network-delivery-document").put("state","acknowledged").put("result",result)
   })
   rule.setContent{BootikTheme{Column{
    BootikPaperEvidence(client,session,site,activity,current.value,true){current.value=it}
   }}}
   fun waitFor(tag:String){
    rule.waitUntil(15000){rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size==1}
    rule.onNodeWithTag(tag).assertIsDisplayed()
   }
   fun click(tag:String){rule.onNodeWithTag(tag).assertIsEnabled().performClick()}
   observeWindows()
   waitFor("bootik-paper-pick")
   rule.onNodeWithTag("bootik-paper-pick").assertIsEnabled().performTouchInput { click() }
   chooseLocalPng()
   waitFor("bootik-paper-upload")
   assertEquals(0,uploads.get())
   click("bootik-paper-upload")
   waitFor("bootik-paper-confirm")
   assertEquals(0,uploads.get())
   click("bootik-paper-confirm")
   waitFor("bootik-paper-received")
   rule.onNodeWithTag("bootik-paper-pick").assertDoesNotExist()
   click("bootik-paper-read")
   waitFor("bootik-paper-image")
   assertEquals(1,uploads.get())
   assertEquals(1,reads.get())
  }finally{resolver.delete(uri,null,null)}
 }
}
