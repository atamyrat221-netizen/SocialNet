package com.socialnet.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun ProfileScreen(vm: SocialViewModel, padding: PaddingValues) {
    val state by vm.uiState.collectAsState()
    val me = state.me
    var showEdit by remember { mutableStateOf(false) }
    val avatars = state.users.associate { it.uid to it.avatarUrl }

    if (me == null) {
        EmptyHint("Загрузка профиля…", Modifier.fillMaxWidth().padding(padding))
        return
    }

    val myPosts = state.posts.filter { it.authorId == me.uid }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(padding),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Avatar(me.avatarUrl, me.name, size = 88.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(me.name, style = MaterialTheme.typography.headlineSmall)
                    Text(me.email, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (me.bio.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(me.bio, style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Text("Посты: ${myPosts.size}")
                        Text("Друзья: ${state.friends.size}")
                    }
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(onClick = { showEdit = true }) { Text("Редактировать профиль") }
                }
            }
        }

        item { SectionHeader("Мои посты: ${myPosts.size}") }
        if (myPosts.isEmpty()) {
            item { EmptyHint("Вы ещё не публиковали посты.") }
        }
        items(myPosts, key = { it.id }) { post ->
            PostCard(post = post, meId = me.uid, avatars = avatars, vm = vm)
        }
    }

    if (showEdit) {
        EditProfileDialog(
            initialName = me.name,
            initialBio = me.bio,
            onDismiss = { showEdit = false },
            onSave = { name, bio -> vm.updateProfile(name, bio) }
        )
    }
}
