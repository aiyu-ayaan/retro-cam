package com.aiyu.retrocam.about

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import com.aiyu.retrocam.R
import com.aiyu.retrocam.core.update.Releases
import com.aiyu.retrocam.ui.Group
import com.aiyu.retrocam.ui.InfoRow
import com.aiyu.retrocam.ui.LinkRow
import com.aiyu.retrocam.ui.RetroPage
import com.aiyu.retrocam.ui.SectionTitle

private const val DEVELOPER = "aiyu-ayaan"
private const val GITHUB_URL = "https://github.com/aiyu-ayaan"
private const val PORTFOLIO_URL = "https://aiyu.co.in"
private const val SOURCE_URL = "https://github.com/${Releases.REPOSITORY}"

@Composable
fun AboutScreen(onBack: () -> Unit, onOpenUpdates: () -> Unit) {
    val context = LocalContext.current
    val open = { url: String -> context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    val info = remember(context) { runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull() }
    // Live from GitHub; the placeholder shows while offline or rate limited.
    val user by produceState<GitHubUser?>(null) { value = GitHubProfile.fetch(DEVELOPER) }
    val avatar by produceState<ImageBitmap?>(null, user?.avatarUrl) {
        value = user?.avatarUrl?.let { GitHubProfile.avatar(it) }?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
    }
    val c = MaterialTheme.colorScheme

    RetroPage(stringResource(R.string.about_title), stringResource(R.string.about_tagline), onBack) {
        SectionTitle(stringResource(R.string.about_app))
        Group {
            InfoRow(
                Icons.Rounded.Info, stringResource(R.string.brand),
                stringResource(R.string.about_version, info?.versionName ?: "?", info?.let(PackageInfoCompat::getLongVersionCode) ?: 0L),
            )
            LinkRow(Icons.Rounded.SystemUpdate, stringResource(R.string.update_title), stringResource(R.string.about_updates_desc), onClick = onOpenUpdates)
            InfoRow(Icons.Rounded.Lock, stringResource(R.string.about_privacy), stringResource(R.string.about_privacy_desc))
            InfoRow(Icons.Rounded.Warning, stringResource(R.string.about_disclaimer), stringResource(R.string.about_disclaimer_desc))
        }

        SectionTitle(stringResource(R.string.about_developer))
        Group {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(Modifier.size(96.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(c.primary), contentAlignment = Alignment.Center) {
                    val picture = avatar
                    if (picture != null) Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Text("A", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = c.onPrimary)
                }
                Text(user?.name ?: DEVELOPER, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
                if (user?.name != null) Text("@$DEVELOPER", style = MaterialTheme.typography.labelLarge, color = c.primary)
                Text(user?.bio ?: stringResource(R.string.about_built), style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
                user?.let { u ->
                    Text(
                        listOfNotNull(u.location, stringResource(R.string.about_followers, u.followers), stringResource(R.string.about_repos, u.publicRepos)).joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant, textAlign = TextAlign.Center,
                    )
                }
            }
            LinkRow(Icons.Rounded.Code, stringResource(R.string.about_github), GITHUB_URL.removePrefix("https://"), external = true) { open(GITHUB_URL) }
            LinkRow(Icons.Rounded.Language, stringResource(R.string.about_portfolio), PORTFOLIO_URL.removePrefix("https://"), external = true) { open(PORTFOLIO_URL) }
        }

        SectionTitle(stringResource(R.string.about_open_source))
        Group {
            LinkRow(Icons.Rounded.Code, stringResource(R.string.about_source), SOURCE_URL.removePrefix("https://"), external = true) { open(SOURCE_URL) }
        }
    }
}
