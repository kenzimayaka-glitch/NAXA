package cm.naxa.campus237

import android.content.Intent
import android.content.res.Configuration
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

internal enum class AccessPage { Login, Help, Profiles, Recovery }

// One form tree. Only the clipped overlay reads the per-frame animation value.
@Composable private fun LiquidPanel(page:AccessPage,modifier:Modifier,content:@Composable (AccessPage)->Unit) {
    val progress=remember { Animatable(1f) }
    var shown by remember { mutableStateOf(page) }
    var reverse by remember { mutableStateOf(false) }
    val reader=LocalContext.current.getSystemService(AccessibilityManager::class.java)
    val rtl=LocalLayoutDirection.current==LayoutDirection.Rtl
    LaunchedEffect(page) {
        if(shown==page || !ValueAnimator.areAnimatorsEnabled() || reader?.isTouchExplorationEnabled==true) {
            shown=page
            progress.snapTo(1f)
        } else {
            reverse=(page==AccessPage.Login) xor rtl
            progress.snapTo(0f)
            progress.animateTo(.5f,tween(185,easing=CubicBezierEasing(.4f,0f,.6f,1f)))
            shown=page
            progress.animateTo(1f,tween(245,easing=CubicBezierEasing(.4f,0f,.6f,1f)))
        }
    }
    Box(modifier.clip(RoundedCornerShape(topStart=32.dp,topEnd=32.dp))
        .background(MaterialTheme.colorScheme.surface).testTag("auth-panel")){
        // Never keep a revoked profile or editable secret alive during a transition.
        val current=if(page==AccessPage.Profiles || shown==AccessPage.Profiles || page==AccessPage.Recovery || shown==AccessPage.Recovery)page else shown
        content(current)
        Canvas(Modifier.matchParentSize()) {
            val f=progress.value
            if(f>0f && f<1f) {
                val w=size.width
                val h=size.height
                val edge=if(f<=.5f)f*2f else 2f*(1f-f)
                val right=reverse xor (f>.5f)
                fun x(a:Float)=if(right) w*(1f-a) else w*a
                val t=edge*1.44f-.22f
                val crest=.34f*kotlin.math.sin(edge*Math.PI).toFloat()
                val curve=Path().apply{
                    moveTo(x(-.4f),0f);lineTo(x(t),0f)
                    cubicTo(x(t-crest),h*.34f,x(t+crest*1.5f),h*.51f,x(t+.26f*crest),h)
                    lineTo(x(-.4f),h);close()
                }
                drawPath(curve,Brush.linearGradient(listOf(Color(0xff123363),Color(0xff185995),Color(0xff118d89))))
                drawCircle(Color(0xfff5c841),crest*48.dp.toPx(),Offset(x(t-.075f),h*.64f))
            }
        }
    }
}

@Composable private fun AuthIcon(tag:String,label:String,click:()->Unit,body:@Composable ()->Unit){
    IconButton(onClick=click,modifier=Modifier.size(48.dp).testTag(tag)
        .semantics{contentDescription=label}.background(Color.White.copy(alpha=.95f),CircleShape)){
        CompositionLocalProvider(LocalContentColor provides Color(0xff102d54)){body()}
    }
}

@Composable internal fun AuthFrame(page:AccessPage,content:@Composable (AccessPage)->Unit) {
    val base=LocalContext.current
    val prefs=remember(base){base.getSharedPreferences("edu_auth_display",0)}
    val defaults=CampusAppearance.language(base).takeIf{it in listOf("fr","en","ar","ff")}?:"fr"
    var code by remember {mutableStateOf(prefs.getString("lang",defaults)?:defaults)}
    val inherited=MaterialTheme.colorScheme.surface.luminance()<.5f
    var dark by remember {mutableStateOf(prefs.getBoolean("dark",inherited))}
    val config=LocalConfiguration.current
    val localized=remember(base,code,config){
        val locale=Locale.forLanguageTag(code)
        base.createConfigurationContext(Configuration(config).apply{setLocale(locale);setLayoutDirection(locale)})
    }
    val focus=LocalFocusManager.current
    var languageMenu by remember { mutableStateOf(false) }
    var settingsError by remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalContext provides localized, LocalConfiguration provides localized.resources.configuration,
        LocalLayoutDirection provides if(code=="ar") LayoutDirection.Rtl else LayoutDirection.Ltr) {
        CampusTheme(dark) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface){
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).testTag("auth-frame")){
                    Image(painterResource(R.drawable.edu_auth_photo),null,Modifier.matchParentSize().testTag("auth-photo"),
                        alignment=Alignment.TopCenter,contentScale=ContentScale.Crop)
                    Box(Modifier.fillMaxWidth().height(112.dp).background(Brush.verticalGradient(
                        listOf(if(inherited)Color(0xcc061a32) else Color(0xbbffffff),Color.Transparent))))
                    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Top)).imePadding()){
                        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=6.dp).testTag("auth-controls"),
                            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                            Image(painterResource(R.drawable.edu_mark),"NAXA Edu",Modifier.size(54.dp).testTag("auth-logo"))
                            Spacer(Modifier.weight(1f))
                            Box{
                                AuthIcon("auth-language",stringResource(R.string.edu18_language),{languageMenu=true}){
                                    Text(code.uppercase(Locale.ROOT),fontSize=15.sp,maxLines=1)
                                }
                                DropdownMenu(expanded=languageMenu,onDismissRequest={languageMenu=false}){
                                    for((id,name) in listOf("fr" to "Français","en" to "English","ff" to "Fulfulde","ar" to "العربية")){
                                        DropdownMenuItem(text={Text(name)},modifier=Modifier.testTag("auth-lang-"+id)
                                            .semantics{selected=code==id},onClick={
                                                focus.clearFocus();languageMenu=false;code=id
                                                prefs.edit().putString("lang",id).apply()
                                            })
                                    }
                                }
                            }
                            AuthIcon("auth-theme",stringResource(if(dark)R.string.edu18_light else R.string.edu18_dark),{
                                dark=!dark;prefs.edit().putBoolean("dark",dark).apply()
                            }){
                                Canvas(Modifier.size(22.dp)){
                                    drawCircle(Color(0xff102d54),size.width*.46f,style=androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
                                    drawArc(Color(0xff102d54),90f,180f,true)
                                }
                            }
                            AuthIcon("auth-talkback",stringResource(R.string.edu_auth_reader),{
                                focus.clearFocus()
                                try {base.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}
                                catch(_:Exception){settingsError=true}
                            }){
                                Canvas(Modifier.size(24.dp)){
                                    val ink=Color(0xff102d54)
                                    fun line(a:Float,b:Float,c:Float,d:Float)=drawLine(ink,Offset(a*size.width,b*size.height),Offset(c*size.width,d*size.height),2.dp.toPx(),StrokeCap.Round)
                                    drawCircle(ink,size.width*.11f,Offset(center.x,size.height*.14f))
                                    line(.12f,.30f,.5f,.4f);line(.5f,.4f,.88f,.30f);line(.5f,.4f,.5f,.62f)
                                    line(.5f,.62f,.29f,.94f);line(.5f,.62f,.71f,.94f)
                                }
                            }
                        }
                        if(settingsError)Surface{Text(stringResource(R.string.edu_auth_reader),color=MaterialTheme.colorScheme.error)}
                        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.BottomCenter){
                            val bottom=WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                            val target=if(page==AccessPage.Recovery)584.dp else 440.dp
                            val height=minOf(maxHeight,target*LocalDensity.current.fontScale.coerceIn(1f,1.35f)+bottom)
                            LiquidPanel(page,Modifier.widthIn(max=580.dp).fillMaxWidth().height(height)){
                                Box(Modifier.fillMaxSize().navigationBarsPadding()){content(it)}
                            }
                        }
                    }
                }
            }
        }
    }
}
