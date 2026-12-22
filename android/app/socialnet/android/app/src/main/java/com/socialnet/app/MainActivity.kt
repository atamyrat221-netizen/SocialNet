package com.socialnet.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.socialnet.app.ui.AuthScreen
import com.socialnet.app.ui.MainScreen
import com.socialnet.app.ui.SocialTheme
import com.socialnet.app.ui.SocialViewModel

class MainActivity : ComponentActivity() {

    private val vm: SocialViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SocialTheme {
                val snackbar = remember { SnackbarHostState() }
                LaunchedEffect(Unit) {
                    vm.events.collect { snackbar.showSnackbar(it) }
                }
                Box(Modifier.fillMaxSize()) {
                    val user by vm.authUser.collectAsState()
                    if (user == null) AuthScreen(vm) else MainScreen(vm)
                    SnackbarHost(
                        hostState = snackbar,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}
