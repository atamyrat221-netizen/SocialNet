package com.socialnet.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.socialnet.app.data.Comment
import com.socialnet.app.data.FirebaseRepository
import com.socialnet.app.data.FriendRequest
import com.socialnet.app.data.Post
import com.socialnet.app.data.UserProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    init {
        viewModelScope.launch {
            repo.errors.collect { _events.emit(it) }
        }
        viewModelScope.launch {
            repo.authUser.filterNotNull().map { it.uid }.distinctUntilChanged().collect {
                launchAction { repo.ensureProfile() }
            }
        }
    }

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

    /** Запускает операцию и показывает понятную ошибку, если что-то пошло не так. */
    fun launchAction(onResult: (Boolean) -> Unit = {}, block: suspend () -> Unit): Job = viewModelScope.launch {
        _busy.value = true
        val ok = try {
            block()
            true
        } catch (e: Exception) {
            val raw = e.localizedMessage ?: e.javaClass.simpleName
            val hint = when {
                raw.contains("PERMISSION_DENIED", ignoreCase = true) ||
                    raw.contains("permission denied", ignoreCase = true) ->
                    "Нет доступа. Проверь правила базы в Firebase"
                raw.contains("network", ignoreCase = true) ||
                    raw.contains("unavailable", ignoreCase = true) ->
                    "Нет связи с интернетом, попробуй ещё раз"
                else -> raw
            }
            _events.tryEmit("Ошибка: $hint")
            false
        } finally {
            _busy.value = false
        }
        onResult(ok)
    }

    fun message(text: String) {
        _events.tryEmit(text)
    }

    // Авторизация
    fun signUp(name: String, email: String, password: String) =
        launchAction { repo.signUp(name, email, password) }

    fun signIn(email: String, password: String) =
        launchAction { repo.signIn(email, password) }

    fun resetPassword(email: String) = launchAction {
        repo.resetPassword(email)
        _events.tryEmit("Письмо для сброса пароля отправлено")
    }

    fun signOut() = repo.signOut()

    // Профиль
    fun updateProfile(name: String, bio: String) = launchAction {
        repo.updateProfile(name, bio)
        _events.tryEmit("Профиль обновлён")
    }

    fun changePassword(current: String, newPassword: String) = launchAction {
        repo.changePassword(current, newPassword)
        _events.tryEmit("Пароль изменён")
    }

    // Друзья
    fun sendFriendRequest(uid: String) = launchAction { repo.sendFriendRequest(uid) }
    fun acceptFriend(uid: String) = launchAction { repo.acceptFriend(uid) }
    fun declineFriend(uid: String) = launchAction { repo.declineFriend(uid) }
    fun cancelRequest(uid: String) = launchAction { repo.cancelRequest(uid) }
    fun removeFriend(uid: String) = launchAction { repo.removeFriend(uid) }

    // Лента
    fun createPost(
        text: String,
        onDone: (Boolean) -> Unit = {}
    ): Job = launchAction(
        block = {
            repo.ensureProfile()
            repo.createPost(text)
            _events.tryEmit("Пост опубликован")
        },
        onResult = onDone
    )

    fun deletePost(id: String) = launchAction { repo.deletePost(id) }
    fun toggleLike(id: String) = launchAction { repo.toggleLike(id) }
    fun addComment(postId: String, text: String) = launchAction { repo.addComment(postId, text) }
    fun deleteComment(postId: String, comment: Comment) =
        launchAction { repo.deleteComment(postId, comment.id) }
}
