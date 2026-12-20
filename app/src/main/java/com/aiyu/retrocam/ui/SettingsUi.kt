package com.aiyu.retrocam.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.aiyu.retrocam.R

/** The frame of Settings, Updates and About: amber backdrop, top bar with a round back control, one scrolling column. */
@Composable
fun RetroPage(title: String, subtitle: String?, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().retroBackground().safeDrawingPadding()) {
        RetroTopBar(
            brand = stringResource(R.string.brand), title = title, subtitle = subtitle,
            navigation = { RoundIcon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), onBack) },
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) { content() }
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 2.dp),
    )
}

/** A rounded tonal card holding list rows. */
@Composable
fun Group(content: @Composable () -> Unit) {
    Surface(shape = Chrome.CardShape, color = MaterialTheme.colorScheme.surfaceContainer) { Column { content() } }
}

@Composable
private fun rowColors() = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer)

@Composable
fun SwitchRow(icon: ImageVector, title: String, body: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(body) },
        leadingContent = { Icon(icon, null) },
        trailingContent = { Switch(checked, onCheckedChange = null) },
        colors = rowColors(),
        modifier = Modifier.clickable(role = Role.Switch) { onChange(!checked) },
    )
}

/** A row that opens another screen ([external] false) or a web page ([external] true). */
@Composable
fun LinkRow(icon: ImageVector?, title: String, body: String?, external: Boolean = false, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = body?.let { { Text(it) } },
        leadingContent = icon?.let { { Icon(it, null) } },
        trailingContent = {
            Icon(if (external) Icons.AutoMirrored.Rounded.OpenInNew else Icons.AutoMirrored.Rounded.KeyboardArrowRight, null)
        },
        colors = rowColors(),
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
    )
}

/** A row that only informs. */
@Composable
fun InfoRow(icon: ImageVector, title: String, body: String) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(body) },
        leadingContent = { Icon(icon, null) },
        colors = rowColors(),
    )
}
