package com.aiyu.retrocam

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.aiyu.retrocam.camera.CameraScreen
import com.aiyu.retrocam.filter.Filters
import com.aiyu.retrocam.onboarding.LandingScreen
import com.aiyu.retrocam.onboarding.PermissionScreen
import com.aiyu.retrocam.ui.motion.LocalSharedTransitionScope
import com.aiyu.retrocam.ui.motion.NavScreen
import kotlinx.serialization.Serializable
import android.content.ContentUris
import android.net.Uri
import androidx.navigation.toRoute
import com.aiyu.retrocam.edit.EditScreen
import com.aiyu.retrocam.gallery.GalleryScreen
import com.aiyu.retrocam.gallery.ViewerScreen

sealed interface Route {
    @Serializable data object Landing : Route
    @Serializable data object Permission : Route
    @Serializable data object Camera : Route
    @Serializable data object Print : Route
    @Serializable data object Gallery : Route
    @Serializable data object Settings : Route
    @Serializable data object Updates : Route
    @Serializable data object About : Route
    @Serializable data class Viewer(val photoId: Long) : Route
    @Serializable data class Editor(val uri: String) : Route
}

/** Shared-element keys. The lens flies Landing -> Permission -> Camera, where it grows into the viewfinder. */
object SharedKeys {
    const val LENS = "lens"
    const val BRAND = "brand"
}

@Composable
fun RetroCamNavHost(start: Route) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    // Two colours per look, in picker order: the lens ring shows every installed filter.
    val filters = remember { Filters.all }
    val swatches = remember { filters.flatMap { listOf(Color(it.stock.swatch.first), Color(it.stock.swatch.second)) } }

    fun openCamera() = nav.navigate(Route.Camera) {
        popUpTo(nav.graph.id) { inclusive = true } // back from the camera leaves the app, not onboarding
        launchSingleTop = true
    }

    // Silent launch check (at most hourly); a newer release opens the offer sheet.
    LaunchedEffect(Unit) { com.aiyu.retrocam.core.update.AppUpdater.get(context).check() }
    com.aiyu.retrocam.update.UpdateHost()

    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            NavHost(
                navController = nav,
                startDestination = start,
                // Shared axis X: forward slides in from the end, back from the start. The shared lens carries the eye.
                enterTransition = { slideInHorizontally(spatial) { it / 4 } + fadeIn(effects) },
                exitTransition = { slideOutHorizontally(spatial) { -it / 8 } + fadeOut(effects) },
                popEnterTransition = { slideInHorizontally(spatial) { -it / 8 } + fadeIn(effects) },
                popExitTransition = { slideOutHorizontally(spatial) { it / 4 } + fadeOut(effects) },
            ) {
                composable<Route.Landing> {
                    NavScreen(this) {
                        LandingScreen(swatches, onStart = {
                            Prefs.setOnboarded(context)
                            val granted = context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                            if (granted) openCamera() else nav.navigate(Route.Permission) { launchSingleTop = true }
                        })
                    }
                }
                composable<Route.Permission> {
                    NavScreen(this) { PermissionScreen(swatches, onGranted = ::openCamera) }
                }
                // Container transform into the viewfinder: the screen itself only fades.
                composable<Route.Camera>(enterTransition = { fadeIn(effects) }) {
                    NavScreen(this) {
                        CameraScreen(
                            filters,
                            onOpenPrint = { nav.navigate(Route.Print) },
                            onOpenSettings = { nav.navigate(Route.Settings) },
                            onOpenPhoto = { id -> nav.navigate(if (id != null) Route.Viewer(id) else Route.Gallery) },
                        )
                    }
                }
                composable<Route.Gallery> {
                    NavScreen(this) {
                        GalleryScreen(
                            onBack = { nav.popBackStack() },
                            onOpen = { nav.navigate(Route.Viewer(it.id)) },
                        )
                    }
                }
                composable<Route.Viewer> { entry ->
                    val route = entry.toRoute<Route.Viewer>()
                    NavScreen(this) {
                        ViewerScreen(
                            route.photoId,
                            onBack = { nav.popBackStack() },
                            onGrid = {
                                // The grid sits under the viewer: go back to it if it is there, else open it.
                                if (!nav.popBackStack<Route.Gallery>(inclusive = false)) {
                                    nav.navigate(Route.Gallery) { popUpTo<Route.Viewer> { inclusive = true } }
                                }
                            },
                            onEdit = { nav.navigate(Route.Editor(it.uri.toString())) },
                        )
                    }
                }
                composable<Route.Editor> { entry ->
                    val route = entry.toRoute<Route.Editor>()
                    NavScreen(this) {
                        EditScreen(
                            Uri.parse(route.uri), filters,
                            onClose = { nav.popBackStack() },
                            // Show the new photo: replace the viewer that opened the editor.
                            onSaved = { saved ->
                                nav.navigate(Route.Viewer(ContentUris.parseId(saved))) { popUpTo<Route.Viewer> { inclusive = true } }
                            },
                        )
                    }
                }
                composable<Route.Settings> {
                    NavScreen(this) {
                        com.aiyu.retrocam.settings.SettingsScreen(
                            onBack = { nav.popBackStack() },
                            onOpenUpdates = { nav.navigate(Route.Updates) },
                            onOpenAbout = { nav.navigate(Route.About) },
                        )
                    }
                }
                composable<Route.Updates> {
                    NavScreen(this) { com.aiyu.retrocam.update.UpdateScreen(onBack = { nav.popBackStack() }) }
                }
                composable<Route.About> {
                    NavScreen(this) {
                        com.aiyu.retrocam.about.AboutScreen(
                            onBack = { nav.popBackStack() },
                            onOpenUpdates = { nav.navigate(Route.Updates) },
                        )
                    }
                }
                composable<Route.Print> {
                    NavScreen(this) { com.aiyu.retrocam.camera.PrintScreen(onBack = { nav.popBackStack() }) }
                }
            }
        }
    }
}
