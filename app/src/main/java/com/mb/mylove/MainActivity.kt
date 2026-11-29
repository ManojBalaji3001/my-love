package com.mb.mylove

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mb.mylove.services.Routes
import com.mb.mylove.ui.AppRoot
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    /** The screen a tapped notification asked for; cleared once the app has gone there. */
    private var pendingRoute by mutableStateOf<String?>(null)

    /** True while the app is showing because a notification was tapped; no app open ad then. */
    private var openedFromNotification by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) pendingRoute = intent?.getStringExtra(Routes.EXTRA_ROUTE)
        openedFromNotification = pendingRoute != null
        setContent {
            AppRoot(pendingRoute = pendingRoute, openedFromNotification = openedFromNotification, onRouteConsumed = { pendingRoute = null })
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(Routes.EXTRA_ROUTE)?.let {
            pendingRoute = it
            openedFromNotification = true
        }
    }

    override fun onStop() {
        super.onStop()
        openedFromNotification = false
    }
}
