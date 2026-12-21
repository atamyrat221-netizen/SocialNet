package com.socialnet.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.socialnet.app.data.Comment
import com.socialnet.app.data.FirebaseRepository
import com.socialnet.app.data.FriendRequest
import com.socialnet.app.data.Post
import com.socialnet.app.data.UserProfile
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SocialUiState(
    val me: UserProfile? = null,
    val users: List<UserProfile> = emptyList(),
    val friends: Set<String> = emptySet(),
    val incoming: Map<String, FriendRequest> = emptyMap(),
    val outgoing: Set<String> = emptySet(),
    val posts: List<Post> = emptyList()
)

class SocialViewModel(
    private val repo: FirebaseRepository = FirebaseRepository()
) : ViewModel() {

    val authUser = repo.authUser

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val uiState: StateFlow<SocialUiState> = repo.authUser.flatMapLatest { user ->
        if (user == null) {
            flowOf(SocialUiState())
        } else {
            combine(
                repo.observeUsers(),
                repo.observeFriends(user.uid),
                repo.observeIncoming(user.uid),
                repo.observeOutgoing(user.uid),
                repo.observePosts()
            ) { users, friends, incoming, outgoing, posts ->
                SocialUiState(
                    me = users.firstOrNull { it.uid == user.uid },
                    users = users,
                    friends = friends,
                    incoming = incoming,
                    outgoing = outgoing,
                    posts = posts.filter { it.authorId == user.uid || friends.contains(it.authorId) }
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SocialUiState())

    /** Запускает операцию и показывает ошибку в виде всплывающего сообщения. */
    fun run(block: suspend () -> Unit) = viewModelScope.launch {
        try {
            block()
        } catch (e: Exception) {
            _events.tryEmit(e.localizedMessage ?: "Неизвестная ошибка")
        }
    }

    fun message(text: String) {
        _events.tryEmit(text)
    }

    // Авторизация
    fun signUp(name: String, email: String, password: String) =
        run { repo.signUp(name, email, password) }

    fun signIn(email: String, password: String) =
        run { repo.signIn(email, password) }

    fun resetPassword(email: String) = run {
        repo.resetPassword(email)
        _events.tryEmit("Письмо для сброса пароля отправлено")
    }

    fun signOut() = repo.signOut()

    // Профиль
    fun updateProfile(name: String, bio: String) = run {
        repo.updateProfile(name, bio)
        _events.tryEmit("Профиль обновлён")
    }

    fun uploadAvatar(uri: android.net.Uri) = run {
        val url = repo.uploadImage(uri, "avatars")
        repo.updateAvatar(url)
        _events.tryEmit("Аватар обновлён")
    }

    fun changePassword(current: String, newPassword: String) = run {
        repo.changePassword(current, newPassword)
        _events.tryEmit("Пароль изменён")
    }

    // Друзья
    fun sendFriendRequest(uid: String) = run { repo.sendFriendRequest(uid) }
    fun acceptFriend(uid: String) = run { repo.acceptFriend(uid) }
    fun declineFriend(uid: String) = run { repo.declineFriend(uid) }
    fun cancelRequest(uid: String) = run { repo.cancelRequest(uid) }
    fun removeFriend(uid: String) = run { repo.removeFriend(uid) }

    // Лента
    fun createPost(text: String, imageUri: android.net.Uri?) = run {
        repo.createPost(text, imageUri)
        _events.tryEmit("Пост опубликован")
    }

    fun deletePost(id: String) = run { repo.deletePost(id) }
    fun toggleLike(id: String) = run { repo.toggleLike(id) }
    fun addComment(postId: String, text: String) = run { repo.addComment(postId, text) }
    fun deleteComment(postId: String, comment: Comment) =
        run { repo.deleteComment(postId, comment.id) }
}
