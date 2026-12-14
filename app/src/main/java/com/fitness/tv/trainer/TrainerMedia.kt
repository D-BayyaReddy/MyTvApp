package com.fitness.tv.trainer

import android.net.Uri
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.airbnb.lottie.compose.*
import com.fitness.tv.Action

@Composable fun StudioMedia(url: String, exercise: Boolean, active: Boolean, back: () -> Unit) {
    val ctx=LocalContext.current
    val path=Uri.parse(url).path.orEmpty().lowercase()
    var failed by remember(url){mutableStateOf(false)}
    Box(Modifier.fillMaxSize().background(Color.Black)){
        if(active && !failed) when {
            exercise && path.endsWith(".json")->{
                val result=rememberLottieComposition(LottieCompositionSpec.Url(url))
                LaunchedEffect(result.isFailure){if(result.isFailure)failed=true}
                LottieAnimation(result.value,iterations=LottieConstants.IterateForever,modifier=Modifier.fillMaxSize())
            }
            exercise && listOf(".gif",".webp",".jpg",".png").any(path::endsWith)->{
                AndroidView(factory={ android.webkit.WebView(it).apply {
                    setBackgroundColor(android.graphics.Color.BLACK)
                    settings.allowFileAccess=false
                    settings.allowContentAccess=false
                    loadDataWithBaseURL(null,"<meta name='viewport' content='width=device-width'><body style='margin:0;background:black'><img style='width:100%;height:100%;object-fit:contain' src='"+android.text.TextUtils.htmlEncode(url)+"'></body>", "text/html","utf-8",null)
                } },modifier=Modifier.fillMaxSize(),onRelease={it.destroy()})
            }
            else->{
                val player=remember(url){ExoPlayer.Builder(ctx).build()}
                DisposableEffect(player){
                    player.addListener(object:Player.Listener{
                        override fun onPlayerError(error:PlaybackException){failed=true}
                    })
                    player.setMediaItem(MediaItem.fromUri(url));player.prepare();player.play()
                    onDispose{player.release()}
                }
                AndroidView(factory={PlayerView(it)},update={it.player=player},modifier=Modifier.fillMaxSize())
            }
        }
        Row(Modifier.align(Alignment.TopStart).padding(16.dp)){
            Action("Back to feed",click=back)
            if(failed)Action("Open in installed viewer"){runCatching {ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}}
        }
    }
}

