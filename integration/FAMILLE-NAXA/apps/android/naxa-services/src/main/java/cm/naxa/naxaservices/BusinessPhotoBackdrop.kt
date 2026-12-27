package cm.naxa.naxaservices

import android.graphics.BitmapFactory
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

internal fun commercialPhotoPaths(activity:String?,login:Boolean=false):List<String> = when {
    login -> listOf("media/office.jpg","media/workspace.jpg","media/printing.jpg","media/teamwork.jpg")
    activity=="impression" -> listOf("media/printing.jpg","media/stationery.jpg")
    activity=="menuiserie" -> listOf("media/wood-stock.jpg","media/furniture.jpg")
    activity=="domicile" -> listOf("media/painting.jpg","media/teamwork.jpg")
    else -> listOf("media/office.jpg","media/workspace.jpg")
}

@Composable
internal fun BusinessPhotoBackdrop(activity:String?=null,login:Boolean=false,modifier:Modifier=Modifier) {
    val context=LocalContext.current
    val paths=remember(activity,login){commercialPhotoPaths(activity,login)}
    val photo by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, paths, context) {
        value=null
        value=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            paths.firstNotNullOfOrNull { path ->
                runCatching { context.assets.open(path).use { BitmapFactory.decodeStream(it) } }.getOrNull()?.asImageBitmap()
            }
        }
    }
    Box(modifier.background(Color(0xFF221E1E)).testTag("business-photo-backdrop")) {
        photo?.let { Image(it,contentDescription=null,modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Crop) }
        Box(Modifier.fillMaxSize().background(if (login) Color(0x18000000) else Color(0x50000000)))
    }
}

@Composable
internal fun LoginBusinessBanner(locale:String){
    val height = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * .245f).coerceIn(128f, 244f)
    Box(Modifier.fillMaxWidth().heightIn(min = height.dp).clip(MaterialTheme.shapes.large)) {
        BusinessPhotoBackdrop(login=true,modifier=Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            listOf(Color.Transparent, Color(0xC5000000)))))
        Text(androidx.compose.ui.res.stringResource(R.string.login_title),
            color = Color.White, style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.BottomStart).padding(20.dp))
    }
}
