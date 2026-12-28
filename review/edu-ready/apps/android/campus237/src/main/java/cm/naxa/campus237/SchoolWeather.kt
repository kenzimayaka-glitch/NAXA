package cm.naxa.campus237

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

// No licensed commercial forecast feed has been configured. The link is
// public and constant. No school, pupil, coordinates, tokens or query string.
internal const val NATIONAL_BULLETINS="https://meteocameroon.gov.cm/produits-services-meteorologie-nationale/bulletins-meteorologiques/"
internal fun nationalBulletinIntent()=Intent(Intent.ACTION_VIEW,Uri.parse(NATIONAL_BULLETINS))
    .addCategory(Intent.CATEGORY_BROWSABLE)

@Composable internal fun SchoolWeather() {
    val context=LocalContext.current
    var failed by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().testTag("edu-weather-official")) {
        Text(stringResource(R.string.edu_private_unavailable),style=MaterialTheme.typography.titleMedium)
        TextButton(onClick={
            failed=try { context.startActivity(nationalBulletinIntent()); false }
                   catch (_:android.content.ActivityNotFoundException){true}
                   catch (_:SecurityException){true}
        },modifier=Modifier.heightIn(min=48.dp).testTag("edu-weather-link")){
            Text(stringResource(R.string.edu_private_national))
        }
        if(failed)Text(stringResource(R.string.edu_private_failed),color=MaterialTheme.colorScheme.error,
            modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
    }
}
