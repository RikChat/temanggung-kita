package com.rikchat.temanggungkita

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.rikchat.temanggungkita.notifications.NotificationHelper
import com.rikchat.temanggungkita.notifications.NotifyScheduler
import com.rikchat.temanggungkita.presentation.MainViewModel
import com.rikchat.temanggungkita.presentation.TemanggungKitaRoot
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        // Periksa kabar baru sekali saat aplikasi dibuka (selain jadwal berkala).
        NotifyScheduler.checkNow(this)
        setContent { TemanggungKitaRoot(viewModel) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        viewModel.handleNotificationIntent(
            intent?.getStringExtra(NotificationHelper.EXTRA_POST_ID),
            intent?.getStringExtra(NotificationHelper.EXTRA_TAB)
        )
    }
}
