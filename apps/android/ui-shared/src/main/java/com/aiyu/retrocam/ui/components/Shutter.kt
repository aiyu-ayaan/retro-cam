package com.aiyu.retrocam.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Phone-camera shutter: a ring with a gap around a solid amber disc that shrinks while pressed. */
@Composable
fun Shutter(onClick: () -> Unit, busy: Boolean, description: String, modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed || busy) 0.86f else 1f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "shutter")
    val face = MaterialTheme.colorScheme.primary
    val ring = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    Box(
        modifier
            .size(80.dp)
            .border(4.dp, ring, CircleShape)
            .clickable(source, indication = null, enabled = !busy, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.padding(8.dp).size(64.dp).graphicsLayer { scaleX = scale; scaleY = scale }.background(face, CircleShape))
        if (busy) LoadingIndicator(Modifier.size(48.dp), color = MaterialTheme.colorScheme.onPrimary)
    }
}
