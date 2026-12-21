package com.socialnet.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

@Composable
fun MainScreen(vm: SocialViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }

    val titles = listOf("Лента", "Друзья", "Профиль", "Настройки")
    val icons = listOf(
        Icons.Default.Home,
        Icons.Default.People,
        Icons.Default.Person,
        Icons.Default.Settings
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                titles.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Icon(icons[index], contentDescription = title) },
                        label = { Text(title) },
                        alwaysShowLabel = true
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { padding ->
        when (tab) {
            0 -> FeedScreen(vm, padding)
            1 -> FriendsScreen(vm, padding)
            2 -> ProfileScreen(vm, padding)
            3 -> SettingsScreen(vm, padding)
        }
    }
}
