package cm.naxa.naxaservices

import cm.naxa.naxaservices.auth.*
import cm.naxa.naxaservices.data.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.*
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],application=android.app.Application::class,qualifiers="w360dp-h740dp")
class AccessRegressionTest {
 @get:Rule val screen=createComposeRule()
 @Test fun pendingAndRefusal(){
    var busy by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)
    var submitted=""
    screen.setContent {
        NaxaServicesTheme(light=true){
            LoginScreen(busy,message,"fr",{_,value,_->submitted=value;busy=true},{},{},true,{})
        }
    }
    val pass=screen.onNodeWithTag("login-password")
    val submit=screen.onNodeWithTag("login-submit")
    screen.onNodeWithTag("login-identifier").performScrollTo().performTextInput("ns-test01")
    pass.performScrollTo().performTextInput("sample1")
    submit.performScrollTo().performClick()
    screen.runOnIdle { Assert.assertEquals("sample1",submitted) }
    submit.assertIsNotEnabled()
    screen.runOnIdle { busy=false;message="Refus test" }
    screen.onNodeWithText("Refus test").performScrollTo().assertIsDisplayed()
    pass.performScrollTo().performTextInput("x")
    submit.performScrollTo().performClick()
    screen.runOnIdle { Assert.assertEquals("sample1x",submitted) }
 }
 @Test fun oneTimeSecretHiddenByDefault(){
    screen.setContent { NaxaServicesTheme(light=false){ Column { TemporaryCredential("ephemeral") } } }
    val reveal=screen.onNode(hasClickAction())
    screen.onNodeWithText("ephemeral").assertDoesNotExist()
    reveal.performClick()
    screen.onNodeWithText("ephemeral").assertIsDisplayed()
    reveal.performClick()
    screen.onNodeWithText("ephemeral").assertDoesNotExist()
 }
 @Test fun largeTextAndLanguage(){
    screen.setContent {
        val density=LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density,1.3f)){
            NaxaServicesTheme(light=false){ Box(Modifier.width(320.dp).height(580.dp)) {
                LoginScreen(false,null,"fr",{_,_,_->},{},{},false,{})
            } }
        }
    }
    for(tag in listOf("login-theme-toggle","locale-fr","locale-en","locale-ff","login-identifier","login-password","login-submit"))
        screen.onNodeWithTag(tag).performScrollTo().assertIsDisplayed()
    screen.onNodeWithTag("locale-fr").assertIsSelected()
    screen.onNodeWithTag("locale-ff").assertContentDescriptionContains("Fulfulde")
 }
 @Test fun rotationAndMask(){
    screen.setContent { NaxaServicesTheme(light=true){ChangePasswordScreen(false,null){_,_->}} }
    for(tag in listOf("current","new","confirm")){
        val field=screen.onNodeWithTag("ns-password-"+tag)
        field.performScrollTo().assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        field.performTextInput("Demo8")
        fun rendered()=field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        Assert.assertEquals("•••••",rendered())
        val button=screen.onNode(hasAnyAncestor(hasTestTag("ns-password-"+tag)) and hasClickAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription),useUnmergedTree=true)
        button.performClick()
        Assert.assertEquals("Demo8",rendered())
        button.performClick()
        Assert.assertEquals("•••••",rendered())
        field.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
    }
 }

 @Test fun accountDraftOnly(){
    for(tag in listOf("fr","en","ar","ff-CM")){
        val uri=servicesAccountUri(tag)
        Assert.assertEquals("https",uri.scheme)
        Assert.assertEquals("wa.me",uri.host)
        Assert.assertEquals("/237681972237",uri.path)
        Assert.assertEquals(setOf("text"),uri.queryParameterNames)
        Assert.assertTrue(uri.getQueryParameter("text")!!.contains("NAXA Services"))
    }
 }
 @Test fun readerIdentityAndIntent(){
    Assert.assertTrue(talkBackComponent("com.google.android.marvin.talkback","com.google.android.marvin.talkback.TalkBackService"))
    Assert.assertFalse(talkBackComponent("other","x.TalkBackService"))
    Assert.assertFalse(talkBackComponent("com.google.android.marvin.talkback","x.OtherService"))
    val intent=talkBackSettings()
    Assert.assertEquals(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS,intent.action)
    Assert.assertNull(intent.extras)
    Assert.assertNull(intent.data)
 }
 @Test fun recoveryReader(){
    screen.setContent { NaxaServicesTheme(light=false){ RecoveryScreen(false,null,false,{_,_->},{}) } }
    screen.onNodeWithTag("services-accessibility").performScrollTo().performClick()
    screen.onNodeWithTag("reader-status").assertIsDisplayed()
    screen.onNodeWithTag("reader-close").performScrollTo().performClick()
    screen.onNodeWithTag("reader-status").assertDoesNotExist()
 }
 @Test fun activationPath(){
    val generated=java.security.SecureRandom().nextInt(100000).toString().padStart(6,'0')
    val api=AuthApi(org.robolectric.RuntimeEnvironment.getApplication())
    var calls=0
    screen.setContent {
        NaxaServicesTheme(light=true){
            LoginScreen(false,null,"fr",{_,_,_->error("unexpected login")},{},{},true,{}) {id,code,personal,alias->
                val payload=api.servicesActivationPayload(id,code,personal,alias)
                check(payload.length()==6 && payload.getString("app_code")=="naxa-services")
                check(payload.getString("action")=="activate_promoter" && payload.getString("identifier")==id)
                check(payload.get("activation_code") is String && payload.getString("activation_code")==generated && generated.first()=='0')
                check(payload.getString("personal_login")==alias && payload.getString("new_password")==personal)
                calls++
                check(alias=="amina.douala" && id=="NS-ABCDEF012345" && code==generated && personal=="Sample8x")
            }
        }
    }
    screen.onNodeWithTag("login-identifier").performTextInput("ns-abcdef012345")
    screen.onNodeWithTag("activation-open").performScrollTo().performClick()
    screen.onNodeWithTag("login-password").assertDoesNotExist()
    screen.onNodeWithTag("personal-login").performScrollTo().performTextInput("amina.douala")
    screen.onNodeWithTag("activation-code").performScrollTo().assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)).performTextInput(generated)
    screen.onNodeWithTag("activation-personal").performScrollTo().performTextInput("Sample8x")
    screen.onNodeWithTag("activation-submit").performScrollTo().performClick()
    screen.runOnIdle { Assert.assertEquals(0,calls) }
    screen.onNodeWithTag("activation-confirm").performScrollTo().performTextInput("Sample8x")
    screen.onNodeWithTag("activation-submit").performScrollTo().performClick()
    screen.runOnIdle { Assert.assertEquals(1,calls) }
    screen.onNodeWithTag("activation-code").assertDoesNotExist()
    screen.onNodeWithTag("login-password").assertExists()
 }
 @Test fun readerChart(){
    val points=listOf(PerformancePoint("2026-12-01",17L,0L,17L,null),PerformancePoint("2026-12-02",29L,0L,29L,null))
    screen.setContent { NaxaServicesTheme(light=false){ Column { RevenueTrend(points,false,false) } } }
    val period=screen.onNodeWithTag("revenue-period")
    fun navigate(){
        val actions=period.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.CustomActions]
        screen.runOnIdle { Assert.assertTrue(actions.single().action()) }
    }
    period.assertTextContains("29 FCFA",substring=true)
    navigate()
    period.assertTextContains("17 FCFA",substring=true)
    navigate()
    period.assertTextContains("29 FCFA",substring=true)
 }
 @Config(sdk=[26,35])
 @Test fun launcherBrand(){
    val ctx=org.robolectric.RuntimeEnvironment.getApplication()
    Assert.assertEquals(R.mipmap.ic_services,ctx.applicationInfo.icon)
    val launcher=requireNotNull(ctx.packageManager.getLaunchIntentForPackage(ctx.packageName))
    val activity=ctx.packageManager.getActivityInfo(requireNotNull(launcher.component),0)
    Assert.assertEquals(R.mipmap.ic_services,activity.iconResource)
    val drawable=ctx.resources.getDrawable(R.mipmap.ic_services,ctx.theme) as android.graphics.drawable.AdaptiveIconDrawable
    Assert.assertNotNull(drawable.background)
    Assert.assertNotNull(drawable.foreground)
    if(android.os.Build.VERSION.SDK_INT>=33)Assert.assertNotNull(drawable.monochrome)
    val mark=android.graphics.Bitmap.createBitmap(216,216,android.graphics.Bitmap.Config.ARGB_8888)
    val fg=drawable.foreground
    fg.setBounds(0,0,216,216)
    fg.draw(android.graphics.Canvas(mark))
    Assert.assertEquals(android.graphics.Color.rgb(221,58,51),mark.getPixel(108,108))
    Assert.assertEquals(0,android.graphics.Color.alpha(mark.getPixel(10,10)))
    Assert.assertNotEquals(R.drawable.services_brand,R.mipmap.ic_services)
    val icon=android.graphics.BitmapFactory.decodeResource(ctx.resources,R.drawable.services_launcher)
    Assert.assertEquals(icon.width,icon.height)
    Assert.assertTrue(icon.width>0)
    Assert.assertNotEquals(R.drawable.services_brand,R.drawable.services_launcher)
 }
 @Config(sdk=[26,35],qualifiers="w320dp-h560dp")
 @Test fun compactInputConnection(){
    lateinit var view:android.view.View
    var small by mutableStateOf(true)
    var light by mutableStateOf(false)
    var posted=""
    val input="Xy7!"+java.util.UUID.randomUUID().toString().replace("-","")+"w".repeat(16)
    screen.setContent {
        view=androidx.compose.ui.platform.LocalView.current
        NaxaServicesTheme(light=light){
            Box(Modifier.width(320.dp).height(if(small) 268.dp else 560.dp)){
                LoginScreen(false,null,"fr",{_,pw,_->posted=pw},{},{},light,{})
            }
        }
    }
    screen.onNodeWithTag("login-identifier").performScrollTo().performTextInput("NS-TEST01")
    val field=screen.onNodeWithTag("login-password").performScrollTo().performClick()
    screen.waitForIdle()
    screen.runOnIdle {
        val info=android.view.inputmethod.EditorInfo()
        val ic=checkNotNull(view.onCreateInputConnection(info))
        check(info.inputType and android.text.InputType.TYPE_MASK_VARIATION==android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD)
        check(ic.commitText(input,1))
    }
    screen.waitForIdle()
    field.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
    screen.runOnIdle { light=true; small=false }
    screen.onNodeWithTag("login-submit").performScrollTo().performClick()
    screen.runOnIdle { check(posted==input) }
    val ctx=org.robolectric.RuntimeEnvironment.getApplication()
    val ai=ctx.packageManager.getActivityInfo(android.content.ComponentName(ctx,MainActivity::class.java),0)
    Assert.assertEquals(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE,ai.softInputMode and android.view.WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST)
 }
 @Test fun optionalPinGate(){
    Assert.assertTrue(onlineWithoutPin(false,false,false,101L,100L))
    Assert.assertFalse(onlineWithoutPin(true,false,false,101L,100L))
    Assert.assertFalse(onlineWithoutPin(false,true,false,101L,100L))
    Assert.assertFalse(onlineWithoutPin(false,false,true,101L,100L))
    Assert.assertFalse(onlineWithoutPin(false,false,false,100L,100L))
    Assert.assertFalse(onlineWithoutPin(false,false,false,0L,100L))
 }
 @Test fun jsonNullIsNoActivity(){
    val j=org.json.JSONObject().put("activity_profile",org.json.JSONObject.NULL)
    Assert.assertNull(cm.naxa.naxaservices.auth.serverActivity(j))
    Assert.assertNull(cm.naxa.naxaservices.auth.serverActivity(j.put("activity_profile","null")))
    Assert.assertEquals("impression",cm.naxa.naxaservices.auth.serverActivity(j.put("activity_profile","impression")))
 }
 @Config(sdk=[26,35])
 @Test fun exitDiscovery(){
    var done by mutableStateOf(false)
    var attempts=0
    screen.setContent {
        NaxaServicesTheme(light=true){
            if(!done)DiscoveryExit("fr","test",save={if(++attempts==1)throw java.io.IOException()}){done=true}
            else androidx.compose.material3.Text("Arrivée")
        }
    }
    screen.onNodeWithText("Passer").performClick()
    screen.onNodeWithTag("discovery-error").assertIsDisplayed()
    repeat(3){screen.onNodeWithText("Suivant").performClick();screen.waitForIdle()}
    screen.onNodeWithText("Commencer").performClick()
    screen.onNodeWithText("Arrivée").assertIsDisplayed()
    screen.runOnIdle{Assert.assertEquals(2,attempts)}
 }
 @Test fun documentReturn(){
    screen.setContent{NaxaServicesTheme(light=false){LoginScreen(false,null,"ar",{_,_,_->},{},{},false,{})}}
    screen.onNodeWithTag("login-identifier").performTextInput("ns-test")
    for(i in 0..1){
        screen.onNodeWithTag("access-doc-"+i).performScrollTo().performClick()
        screen.onNodeWithTag("access-document").assertTextContains("سجل الإصدارات",substring=true)
        screen.onNodeWithTag("access-doc-close").performClick()
        screen.onNodeWithTag("login-identifier").assertTextContains("NS-TEST")
    }
 }
 @Config(sdk=[26,35])
 @Test fun unassignedSiteArrival()=dashboardArrival(false)
 @Config(sdk=[26,35])
 @Test fun siteArrival()=dashboardArrival(true)
 private fun dashboardArrival(hasSite:Boolean){
    val ctx=org.robolectric.RuntimeEnvironment.getApplication()
    val queries=java.util.concurrent.Executors.newSingleThreadExecutor()
    val db=androidx.room.Room.inMemoryDatabaseBuilder(ctx,NsServicesDatabase::class.java)
        .setQueryExecutor(queries).setTransactionExecutor(queries).build()
    val site=AuthSite("site-fixture","A","Atelier","","")
    val account=AuthAccount("member-fixture","Atelier test","promoter","org-fixture","Atelier test",
        "single_site_multi_workstation","fr",if(hasSite)listOf(site.id) else emptyList(),if(hasSite)listOf(site) else emptyList(),"pressing",
        setOf("terms:"+TERMS_VERSION,"privacy:"+PRIVACY_VERSION))
    val session=AuthSession("","",3600,false,account,"device-fixture")
    val repo=NaxaServicesLocalRepository(db,LocalQueueOwner(account.organizationId,account.memberId,session.deviceId))
    val prefs=NaxaServicesPreferences(ctx)
    val api=AuthApi(ctx)
    var mounted by mutableStateOf(true)
    lateinit var root:android.view.View
    var route by mutableStateOf(AppRoute.DISCOVERY)
    var calls=0
    screen.setContent {
        val base=androidx.compose.ui.platform.LocalContext.current
        val cfg=remember { android.content.res.Configuration(base.resources.configuration).apply {
            setLocale(java.util.Locale.FRENCH)
            setLayoutDirection(java.util.Locale.FRENCH)
        }}
        val localized=remember { workspaceContext(base,cfg) }
        CompositionLocalProvider(androidx.compose.ui.platform.LocalContext provides localized,
            androidx.compose.ui.platform.LocalConfiguration provides cfg,
            androidx.compose.ui.platform.LocalLayoutDirection provides LayoutDirection.Ltr) {
        NaxaServicesTheme(true){
            root=androidx.compose.ui.platform.LocalView.current
            if(!mounted) Spacer(Modifier.fillMaxSize()) else if(route==AppRoute.DISCOVERY) DiscoveryExit("fr","isolated",save={calls++}){route=AppRoute.DASHBOARD}
            else ErpScreen(true,route,api,session,repo,account.displayName,account.roleCode,true,{},{route=it},{},null,{},prefs,"fr",{},{},account.activityProfile,{},false,0,{},{})
        }
        }
    }
    if(hasSite){
        repeat(3){screen.onNodeWithText("Suivant").performClick();screen.waitForIdle()}
        screen.onNodeWithText("Commencer").performClick()
    }else screen.onNodeWithText("Passer").performClick()
    screen.onNodeWithTag("services-brand").assertIsDisplayed().assertContentDescriptionEquals("NAXA Services")
    screen.onNodeWithTag("ns-header-drawer").assertIsDisplayed()
    screen.onNodeWithText("Activité du jour").assertExists()
    screen.onNodeWithTag("ns-nav-DASHBOARD").assertTextContains("Accueil")
    if(!hasSite)screen.onNodeWithText("Aucun site actif").assertIsDisplayed()
    screen.runOnIdle { Assert.assertEquals(AppRoute.DASHBOARD,route);Assert.assertEquals(1,calls) }
    screen.runOnIdle {
        val frame=android.graphics.Bitmap.createBitmap(root.width,root.height,android.graphics.Bitmap.Config.ARGB_8888)
        root.draw(android.graphics.Canvas(frame))
        java.io.File(System.getenv("RUNNER_TEMP"),"access-home-"+hasSite+"-"+android.os.Build.VERSION.SDK_INT+".png").outputStream().use {
            check(frame.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))
        }
        mounted=false
    }
    screen.waitForIdle()
    screen.onNodeWithTag("services-brand").assertDoesNotExist()
    queries.submit { db.close() }.get(15,java.util.concurrent.TimeUnit.SECONDS)
    queries.shutdown()
    check(queries.awaitTermination(15,java.util.concurrent.TimeUnit.SECONDS))
 }
 @Config(sdk=[26,35],qualifiers="fr-rFR-w360dp-h740dp")
 @Test fun coldArabicOnFrenchDevice(){
    val ctx=org.robolectric.RuntimeEnvironment.getApplication()
    Assert.assertEquals("fr",ctx.resources.configuration.locales[0].language)
    NaxaServicesPreferences(ctx).saveAccessLanguage("ar")
    val local=ctx.servicesContext()
    val prefs=NaxaServicesPreferences(local)
    val lang=prefs.displayLanguage("fr")
    val cfg=local.resources.configuration
    Assert.assertEquals("ar",lang)
    Assert.assertEquals("ar",cfg.locales[0].language)
    Assert.assertEquals(android.view.View.LAYOUT_DIRECTION_RTL,cfg.layoutDirection)
    Assert.assertEquals("معرّف NAXA Services",local.getString(R.string.login_identifier))
    Assert.assertTrue(notificationNotice(lang).startsWith("لديك"))
    Assert.assertTrue(localizedXaf(1234L,lang).contains("فرنك"))
    Assert.assertTrue(paymentEvidence("confirmed","mobile_money",false,true).contains("دون تحقّق"))
    Assert.assertTrue(paymentEvidence("pending","mobile_money",false,true).contains("لا يؤكد"))
    Assert.assertTrue(java.text.SimpleDateFormat("MMMM",cfg.locales[0]).format(java.util.Date(0L)).any{it in 'ء'..'ي'})
    Assert.assertEquals("my.alias","my.\u2066alias\u2069".cleanLogin())
    val refusal=IllegalArgumentException().uiFailure(lang,UiFailure.LOGIN)
    Assert.assertTrue(refusal.startsWith("تعذّر"))

    val queries=java.util.concurrent.Executors.newSingleThreadExecutor()
    val db=androidx.room.Room.inMemoryDatabaseBuilder(ctx,NsServicesDatabase::class.java)
        .setQueryExecutor(queries).setTransactionExecutor(queries).build()
    val site=AuthSite("site-fixture","A","Atelier","","")
    val account=AuthAccount("member-fixture","Atelier test","promoter","org-fixture","Atelier test",
        "single_site_multi_workstation","fr",emptyList(),emptyList(),"pressing",
        setOf("terms:"+TERMS_VERSION,"privacy:"+PRIVACY_VERSION))
    val session=AuthSession("","",3600,false,account,"device-fixture")
    val repo=NaxaServicesLocalRepository(db,LocalQueueOwner(account.organizationId,account.memberId,session.deviceId))
    val api=AuthApi(ctx)
    var mounted by mutableStateOf(true)
    lateinit var root:android.view.View

    var home by mutableStateOf(false)
    var notice by mutableStateOf<String?>(null)
    var submitted=""
    screen.setContent {
        val base=androidx.compose.ui.platform.LocalContext.current
        val localized=remember(base,cfg){workspaceContext(base,cfg)}
        CompositionLocalProvider(androidx.compose.ui.platform.LocalContext provides localized,
            androidx.compose.ui.platform.LocalConfiguration provides cfg,
            androidx.compose.ui.platform.LocalLayoutDirection provides LayoutDirection.Rtl){
            NaxaServicesTheme(true){
                root=androidx.compose.ui.platform.LocalView.current
                if(!mounted) Spacer(Modifier.fillMaxSize())
                else if(!home) LoginScreen(false,notice,lang,{id,_,_->submitted=id;notice=refusal},{},{},true,{})
                else ErpScreen(true,AppRoute.DASHBOARD,api,session.copy(account=account.copy(defaultLocale=lang)),repo,account.displayName,account.roleCode,true,{},{},{},null,{},prefs,lang,{},{},account.activityProfile,{},false,0,{},{})
            }
        }
    }
    screen.onNodeWithTag("locale-ar").assertIsSelected()
    screen.onNodeWithTag("services-accessibility").performScrollTo().performClick()
    screen.onNodeWithTag("reader-status").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
    screen.onNodeWithTag("reader-close").performScrollTo().performClick()
    screen.onNodeWithTag("login-identifier").performScrollTo().performTextInput("ns-\u200fabc123")
    screen.onNodeWithTag("login-password").performScrollTo().performTextInput("fixture1")
    screen.onNodeWithTag("login-submit").performScrollTo().performClick()
    screen.onNodeWithText(refusal).performScrollTo().assertIsDisplayed()
    screen.runOnIdle { Assert.assertEquals("NS-ABC123",submitted);home=true }
    screen.onNodeWithTag("services-brand").assertIsDisplayed().assertContentDescriptionEquals("NAXA Services")
    screen.onNodeWithText("لا يوجد موقع نشط").assertIsDisplayed().assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
    screen.onNodeWithTag("ns-header-drawer").assertIsDisplayed()
    screen.onNodeWithTag("ns-nav-DASHBOARD").assertTextContains("الرئيسية")
    screen.onNodeWithTag("ns-nav-AGENDA").assertTextContains("المواعيد")
    screen.onNodeWithText("Agenda").assertDoesNotExist()
    Assert.assertEquals("fr",ctx.resources.configuration.locales[0].language)
    screen.runOnIdle {
        val frame=android.graphics.Bitmap.createBitmap(root.width,root.height,android.graphics.Bitmap.Config.ARGB_8888)
        root.draw(android.graphics.Canvas(frame))
        java.io.File(System.getenv("RUNNER_TEMP"),"access-home-ar"+"-"+android.os.Build.VERSION.SDK_INT+".png").outputStream().use {
            check(frame.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))
        }
        mounted=false
    }
    screen.waitForIdle()
    screen.onNodeWithTag("services-brand").assertDoesNotExist()
    queries.submit { db.close() }.get(15,java.util.concurrent.TimeUnit.SECONDS)
    queries.shutdown()
    check(queries.awaitTermination(15,java.util.concurrent.TimeUnit.SECONDS))
 }
 @Test fun dayFrench()=render("fr",true,1f,"Besoin d’un compte ?")
 @Test fun nightEnglish()=render("en",false,1f,"Need an account?")
 @Test fun dayArabic()=render("ar",true,1f,"هل تحتاج إلى حساب؟")
 @Test fun nightArabicLarge()=render("ar",false,2f,"هل تحتاج إلى حساب؟")
 private fun render(tag:String,light:Boolean,scale:Float,label:String){
    var forgot=false
    lateinit var view:android.view.View
    screen.setContent {
        val ctx=androidx.compose.ui.platform.LocalContext.current
        val cfg=remember { android.content.res.Configuration(ctx.resources.configuration).apply{setLocale(java.util.Locale.forLanguageTag(tag))} }
        val local=remember {ctx.createConfigurationContext(cfg)}
        view=androidx.compose.ui.platform.LocalView.current
        CompositionLocalProvider(androidx.compose.ui.platform.LocalContext provides local,
            androidx.compose.ui.platform.LocalConfiguration provides cfg,
            androidx.compose.ui.platform.LocalLayoutDirection provides if(tag=="ar") LayoutDirection.Rtl else LayoutDirection.Ltr,
            LocalDensity provides Density(LocalDensity.current.density,scale)) {
            NaxaServicesTheme(light=light){
                LoginScreen(false,null,tag,{_,_,_->},{forgot=true},{},light,{})
            }
        }
    }
    screen.onNodeWithTag("locale-"+tag).assertIsSelected()
    screen.onNodeWithTag("access-account").assertTextContains(label).assertHasClickAction()
    screen.onNodeWithTag("login-theme-toggle").assertIsDisplayed()
    screen.onNodeWithTag("business-photo-backdrop").assertIsDisplayed()
    screen.onNodeWithTag("services-brand").assertIsDisplayed().assertContentDescriptionEquals("NAXA Services")
    screen.waitForIdle()
    screen.runOnIdle {
        val bitmap=android.graphics.Bitmap.createBitmap(view.width,view.height,android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        val output=java.io.File(System.getenv("RUNNER_TEMP"),"access-"+tag+"-"+light+".png")
        output.outputStream().use { check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)) }
    }
    val access=screen.onNodeWithTag("services-accessibility").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    access.performClick()
    screen.onNodeWithTag("reader-status").performScrollTo().assertIsDisplayed().assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
    screen.onNodeWithTag("reader-settings").performScrollTo().assertIsDisplayed().assertHasClickAction().assertHeightIsAtLeast(48.dp)
    screen.onNodeWithTag("reader-close").performScrollTo().performClick()
    screen.onNodeWithTag("access-account").performScrollTo().assertIsDisplayed()
    val recover=screen.onNodeWithTag("access-recover").performScrollTo().assertIsDisplayed()
    val a=screen.onNodeWithTag("access-stay").fetchSemanticsNode().boundsInRoot
    val b=recover.fetchSemanticsNode().boundsInRoot
    if(scale==1f){
        Assert.assertTrue(if(tag=="ar") b.right<=a.left else a.right<=b.left)
        Assert.assertTrue(a.top<b.bottom && b.top<a.bottom)
    }
    recover.performClick()
    screen.runOnIdle { Assert.assertTrue(forgot) }
 }
}
