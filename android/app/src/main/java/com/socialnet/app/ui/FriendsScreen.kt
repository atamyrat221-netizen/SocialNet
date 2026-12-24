package com.socialnet.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun FriendsScreen(vm: SocialViewModel, padding: PaddingValues) {
    val state by vm.uiState.collectAsState()
    val myUid = state.me?.uid.orEmpty()
    var query by rememberSaveable { mutableStateOf("") }

    val q = query.trim()
    val people = state.users.filter { user ->
        user.uid != myUid &&
            (user.name.contains(q, ignoreCase = true) ||
                user.email.contains(q, ignoreCase = true) ||
                user.searchName.contains(q, ignoreCase = true))
    }
    val incoming = state.incoming.values.sortedByDescending { it.createdAt }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(padding),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Поиск людей по имени или email") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (incoming.isNotEmpty()) {
            item { SectionHeader("Запросы в друзья: ${incoming.size}") }
            items(incoming, key = { it.fromUid }) { request ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Avatar("", request.fromName)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(request.fromName, style = MaterialTheme.typography.titleMedium)
                            Text("хочет добавиться в друзья", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(onClick = { vm.acceptFriend(request.fromUid) }) { Text("Принять") }
                        Spacer(Modifier.width(6.dp))
                        OutlinedButton(onClick = { vm.declineFriend(request.fromUid) }) { Text("Нет") }
                    }
                }
            }
        }

        item { SectionHeader("Люди: ${people.size}") }
        if (people.isEmpty()) {
            item { EmptyHint("Никого не найдено. Пригласи друга — и он появится здесь.") }
        }
        items(people, key = { it.uid }) { user ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(user.avatarUrl, user.name)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(user.name, style = MaterialTheme.typography.titleMedium)
                        Text(user.email, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val status = when {
                            state.friends.contains(user.uid) -> "У вас в друзьях"
                            state.outgoing.contains(user.uid) -> "Запрос отправлен"
                            state.incoming.containsKey(user.uid) -> "Входящий запрос"
                            else -> "Не в друзьях"
                        }
                        Text(status, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary)
                    }
                    when {
                        state.friends.contains(user.uid) ->
                            OutlinedButton(onClick = { vm.removeFriend(user.uid) }) { Text("Удалить") }
                        state.outgoing.contains(user.uid) ->
                            OutlinedButton(onClick = { vm.cancelRequest(user.uid) }) { Text("Отменить") }
                        state.incoming.containsKey(user.uid) ->
                            Button(onClick = { vm.acceptFriend(user.uid) }) { Text("Принять") }
                        else ->
                            Button(onClick = { vm.sendFriendRequest(user.uid) }) { Text("Добавить") }
                    }
                }
            }
        }
    }
}
