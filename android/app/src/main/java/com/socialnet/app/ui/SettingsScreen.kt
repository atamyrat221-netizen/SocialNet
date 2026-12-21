package com.socialnet.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(vm: SocialViewModel, padding: PaddingValues) {
    val state by vm.uiState.collectAsState()
    val me = state.me
    var showEdit by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }
    val pickAvatar = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.uploadAvatar(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Аккаунт", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(me?.avatarUrl, me?.name ?: "?", size = 56.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(me?.name.orEmpty(), style = MaterialTheme.typography.titleMedium)
                        Text(me?.email.orEmpty(), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Button(onClick = { showEdit = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Изменить имя и описание")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { pickAvatar.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Загрузить новый аватар") }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showPassword = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Сменить пароль") }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Сессия", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Посты, друзья и запросы хранятся в Firebase и обновляются в реальном времени.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = { vm.signOut() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Выйти из аккаунта") }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("О приложении", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("SocialNet 1.0 — соцсеть на Android + Firebase",
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
    }

    if (showEdit && me != null) {
        EditProfileDialog(
            initialName = me.name,
            initialBio = me.bio,
            onDismiss = { showEdit = false },
            onSave = { name, bio -> vm.updateProfile(name, bio) }
        )
    }
    if (showPassword) {
        ChangePasswordDialog(
            onDismiss = { showPassword = false },
            onSave = { current, newPassword -> vm.changePassword(current, newPassword) }
        )
    }
}
