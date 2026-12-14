package com.fitness.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import android.view.WindowManager
import com.fitness.tv.ui.theme.FitnessTVTheme

class MainActivity : ComponentActivity() {
    private var interaction by mutableLongStateOf(0L)
    private var foreground by mutableStateOf(false)
    override fun onUserInteraction(){super.onUserInteraction(); interaction=android.os.SystemClock.elapsedRealtime()}
    override fun onResume(){super.onResume(); foreground=true}
    override fun onPause(){foreground=false;super.onPause()}
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val catalog=Catalog(this)
        val owner=Owner(this)
        setContent {
            FitnessTVTheme {
                MemberFeed(foreground, leave = { finish() }) { feed, ended, signOut ->
                    GymApp(catalog, owner, interaction, foreground, feed, ended, signOut,
                        openStudio = intent.action == "com.fitness.tv.OPEN_STUDIO")
                }
            }
        }
    }
}

