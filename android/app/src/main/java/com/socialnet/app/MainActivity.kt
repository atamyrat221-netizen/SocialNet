package com.socialnet.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
                LaunchedEffect(Unit) {
                    vm.events.collect { message ->
                        Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()
                    }
                }
                Box(Modifier.fillMaxSize()) {
                    val user by vm.authUser.collectAsState()
                    if (user == null) AuthScreen(vm) else MainScreen(vm)
                }
            }
        }
    }
}
