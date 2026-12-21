package com.socialnet.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.socialnet.app.data.Post

@Composable
fun FeedScreen(vm: SocialViewModel, padding: PaddingValues) {
    val state by vm.uiState.collectAsState()
    val meId = state.me?.uid.orEmpty()
    val avatars = state.users.associate { it.uid to it.avatarUrl }

    var showCreate by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        imageUri = uri
    }

    Box(Modifier.fillMaxWidth().padding(padding)) {
        if (state.posts.isEmpty()) {
            EmptyHint(
                text = "В ленте пока пусто. Добавь друга или напиши первый пост!",
                modifier = Modifier.matchParentSize()
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(state.posts, key = { it.id }) { post ->
                    PostCard(post = post, meId = meId, avatars = avatars, vm = vm)
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreate = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Новый пост")
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Новый пост") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = { Text("О чём думаете?") },
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { pickImage.launch("image/*") }) {
                            Icon(Icons.Default.Image, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (imageUri == null) "Прикрепить фото" else "Заменить фото")
                        }
                        if (imageUri != null) {
                            Text(
                                text = "Фото выбрано",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = draft.isNotBlank() || imageUri != null,
                    onClick = {
                        vm.createPost(draft, imageUri)
                        draft = ""
                        imageUri = null
                        showCreate = false
                    }
                ) { Text("Опубликовать") }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
fun PostCard(
    post: Post,
    meId: String,
    avatars: Map<String, String> = emptyMap(),
    vm: SocialViewModel,
    modifier: Modifier = Modifier
) {
    var showComments by remember { mutableStateOf(false) }
    var commentText by remember { mutableStateOf("") }
    val liked = post.likes[meId] == true
    val likeCount = post.likes.count { it.value }
    val comments = post.comments.values.sortedBy { it.createdAt }

    Card(
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(post.authorAvatar, post.authorName)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(post.authorName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = formatTime(post.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (post.authorId == meId) {
                    IconButton(onClick = { vm.deletePost(post.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Удалить пост")
                    }
                }
            }

            if (post.text.isNotBlank()) {
                Spacer(Modifier.size(12.dp))
                Text(post.text, style = MaterialTheme.typography.bodyLarge)
            }
            if (post.imageUrl.isNotBlank()) {
                Spacer(Modifier.size(12.dp))
                AsyncImage(
                    model = post.imageUrl,
                    contentDescription = "Фото из поста",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            Spacer(Modifier.size(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { vm.toggleLike(post.id) }) {
                    Icon(
                        imageVector = if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Нравится",
                        tint = if (liked) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("$likeCount")
                }
                TextButton(onClick = { showComments = !showComments }) {
                    Icon(
                        Icons.Default.Comment,
                        contentDescription = "Комментарии",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("${comments.size}")
                }
            }

            if (showComments) {
                HorizontalDivider()
                Spacer(Modifier.size(8.dp))
                comments.forEach { comment ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Avatar(avatars[comment.authorId].orEmpty(), comment.authorName, size = 32.dp)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(comment.authorName, style = MaterialTheme.typography.labelLarge)
                            Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (comment.authorId == meId) {
                            IconButton(onClick = { vm.deleteComment(post.id, comment) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Удалить комментарий",
                                    modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.size(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        label = { Text("Написать комментарий") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        enabled = commentText.isNotBlank(),
                        onClick = {
                            vm.addComment(post.id, commentText)
                            commentText = ""
                        }
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Отправить")
                    }
                }
            }
        }
    }
}
