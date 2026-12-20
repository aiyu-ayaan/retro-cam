package com.aiyu.retrocam.settings

import android.content.Intent
import android.Manifest
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.aiyu.retrocam.Prefs
import com.aiyu.retrocam.R
import com.aiyu.retrocam.core.camera.LastLocation
import com.aiyu.retrocam.ui.Group
import com.aiyu.retrocam.ui.InfoRow
import com.aiyu.retrocam.ui.LinkRow
import com.aiyu.retrocam.ui.RetroPage
import com.aiyu.retrocam.ui.SectionTitle
import com.aiyu.retrocam.ui.SwitchRow

@Composable
fun SettingsScreen(onBack: () -> Unit, onOpenUpdates: () -> Unit, onOpenAbout: () -> Unit) {
    val context = LocalContext.current
    var geotag by remember { mutableStateOf(Prefs.geotag(context) && LastLocation.granted(context)) }
    var haptics by remember { mutableStateOf(Prefs.haptics(context)) }
    var tipsReset by remember { mutableStateOf(false) }
    // The permission can be revoked in system settings while this screen is away.
    LifecycleResumeEffect(Unit) {
        if (geotag && !LastLocation.granted(context)) { geotag = false; Prefs.setGeotag(context, false) }
        onPauseOrDispose { }
    }
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        geotag = LastLocation.granted(context)
        Prefs.setGeotag(context, geotag)
    }

    RetroPage(stringResource(R.string.settings_title), stringResource(R.string.settings_subtitle), onBack) {
        SectionTitle(stringResource(R.string.settings_photos))
        Group {
            SwitchRow(
                Icons.Rounded.LocationOn, stringResource(R.string.settings_geotag), stringResource(R.string.settings_geotag_body), geotag,
            ) { on ->
                if (!on) { geotag = false; Prefs.setGeotag(context, false) }
                else if (LastLocation.granted(context)) { geotag = true; Prefs.setGeotag(context, true) }
                else askLocation.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
            }
            InfoRow(Icons.Rounded.Folder, stringResource(R.string.settings_folder), "Pictures/RetroCam")
            InfoRow(Icons.Rounded.HighQuality, stringResource(R.string.settings_quality), stringResource(R.string.settings_quality_body))
        }

        SectionTitle(stringResource(R.string.settings_camera))
        Group {
            SwitchRow(
                Icons.Rounded.Vibration, stringResource(R.string.settings_haptics), stringResource(R.string.settings_haptics_body), haptics,
            ) { haptics = it; Prefs.setHaptics(context, it) }
            LinkRow(
                Icons.Rounded.Lightbulb, stringResource(R.string.settings_tips),
                stringResource(if (tipsReset) R.string.settings_tips_done else R.string.settings_tips_body),
            ) { Prefs.resetTips(context); tipsReset = true }
        }

        SectionTitle(stringResource(R.string.settings_privacy))
        Group {
            LinkRow(Icons.Rounded.Security, stringResource(R.string.settings_permissions), stringResource(R.string.settings_permissions_body), external = true) {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }

        SectionTitle(stringResource(R.string.settings_app))
        Group {
            LinkRow(Icons.Rounded.SystemUpdate, stringResource(R.string.update_title), stringResource(R.string.settings_updates_body), onClick = onOpenUpdates)
            LinkRow(Icons.Rounded.Info, stringResource(R.string.about_title), stringResource(R.string.settings_about_body), onClick = onOpenAbout)
        }
    }
}
