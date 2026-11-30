package com.myiptv.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val session = Session(this)
        setContent { App(session) }
    }
}

sealed interface Route {
    object Home : Route
    data class Play(val url: String) : Route
    data class SeriesDetail(val item: Item) : Route
}

@Composable
fun App(session: Session) {
    var client by remember { mutableStateOf(session.client()) }
    val stack = remember { mutableStateListOf<Route>(Route.Home) }
    val c = client

    Box(Modifier.fillMaxSize().background(BG)) {
        if (c == null) {
            LoginScreen(session) {
                stack.clear()
                stack.add(Route.Home)
                client = it
            }
        } else {
            when (val r = stack.last()) {
                is Route.Home -> HomeScreen(
                    c,
                    onPlay = { stack.add(Route.Play(it)) },
                    onSeries = { stack.add(Route.SeriesDetail(it)) },
                    onLogout = { session.clear(); UiState.reset(); client = null }
                )
                is Route.Play -> PlayerScreen(r.url) { stack.removeAt(stack.lastIndex) }
                is Route.SeriesDetail -> SeriesScreen(
                    c, r.item,
                    onPlay = { stack.add(Route.Play(it)) },
                    onBack = { stack.removeAt(stack.lastIndex) }
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(url: String, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    var err by remember { mutableStateOf<String?>(null) }
    val player = remember {
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent("VLC/3.0.18 LibVLC/3.0.18")
            .setAllowCrossProtocolRedirects(true)
        ExoPlayer.Builder(ctx)
            .setMediaSourceFactory(DefaultMediaSourceFactory(ctx).setDataSourceFactory(http))
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(url))
                prepare()
                playWhenReady = true
            }
    }
    DisposableEffect(player) {
        val l = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                err = "Cannot play this stream (${error.errorCodeName})"
            }
        }
        player.addListener(l)
        onDispose {
            player.removeListener(l)
            player.release()
        }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { context ->
                PlayerView(context).apply {
                    this.player = player
                    keepScreenOn = true
                    isFocusable = true
                    post { requestFocus() }
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        err?.let {
            Text(
                it, color = Color.White,
                modifier = Modifier.align(Alignment.Center).background(Color(0xCC000000)).padding(16.dp)
            )
        }
    }
}
