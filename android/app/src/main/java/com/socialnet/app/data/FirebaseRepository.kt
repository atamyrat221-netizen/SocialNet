package com.socialnet.app.data

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Query
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Единая точка работы с Firebase: авторизация и Realtime Database (только текст, без фото).
 * Все операции приостанавливающие (suspend), чтобы UI не блокировался.
 */
class FirebaseRepository {

    private val auth = FirebaseAuth.getInstance()
    private val db: DatabaseReference = FirebaseDatabase.getInstance().reference

    private val _authUser = MutableStateFlow<FirebaseUser?>(auth.currentUser)
    val authUser: StateFlow<FirebaseUser?> = _authUser

    private val _errors = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val errors: SharedFlow<String> = _errors.asSharedFlow()

    init {
        auth.addAuthStateListener { _authUser.value = it.currentUser }
    }

    // ------------------------------------------------------------------
    // Потоки данных из Realtime Database
    // ------------------------------------------------------------------

    private fun <T> refFlow(ref: Query, mapper: (DataSnapshot) -> T): Flow<T> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(mapper(snapshot))
            }

            override fun onCancelled(error: DatabaseError) {
                // Не обрываем поток: иначе combine в ViewModel перестанет обновлять весь экран.
                _errors.tryEmit("Ошибка базы: ${error.message}")
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    private fun userFrom(s: DataSnapshot): UserProfile? {
        val uid = s.key ?: return null
        return UserProfile(
            uid = uid,
            name = s.child("name").getValue(String::class.java).orEmpty(),
            email = s.child("email").getValue(String::class.java).orEmpty(),
            bio = s.child("bio").getValue(String::class.java).orEmpty(),
            avatarUrl = s.child("avatarUrl").getValue(String::class.java).orEmpty(),
            searchName = s.child("searchName").getValue(String::class.java).orEmpty(),
            createdAt = s.child("createdAt").getValue(Long::class.java) ?: 0L
        )
    }

    private fun postFrom(s: DataSnapshot): Post? {
        val id = s.key ?: return null
        val likes = s.child("likes").children.associate { like ->
            (like.key ?: "") to (like.getValue(Boolean::class.java) ?: false)
        }
        val comments = s.child("comments").children.mapNotNull { c ->
            val commentId = c.key ?: return@mapNotNull null
            commentId to Comment(
                id = commentId,
                authorId = c.child("authorId").getValue(String::class.java).orEmpty(),
                authorName = c.child("authorName").getValue(String::class.java).orEmpty(),
                text = c.child("text").getValue(String::class.java).orEmpty(),
                createdAt = c.child("createdAt").getValue(Long::class.java) ?: 0L
            )
        }.toMap()
        return Post(
            id = id,
            authorId = s.child("authorId").getValue(String::class.java).orEmpty(),
            authorName = s.child("authorName").getValue(String::class.java).orEmpty(),
            authorAvatar = s.child("authorAvatar").getValue(String::class.java).orEmpty(),
            text = s.child("text").getValue(String::class.java).orEmpty(),
            imageUrl = s.child("imageUrl").getValue(String::class.java).orEmpty(),
            createdAt = s.child("createdAt").getValue(Long::class.java) ?: 0L,
            likes = likes,
            comments = comments
        )
    }

    fun observeUsers(): Flow<List<UserProfile>> =
        refFlow(db.child("users")) { snap -> snap.children.mapNotNull(::userFrom) }

    fun observePosts(): Flow<List<Post>> =
        refFlow(db.child("posts").orderByChild("createdAt").limitToLast(100)) { snap ->
            snap.children.mapNotNull(::postFrom).sortedByDescending { it.createdAt }
        }

    fun observeFriends(uid: String): Flow<Set<String>> =
        refFlow(db.child("friends").child(uid)) { snap ->
            snap.children.filter { it.getValue(Boolean::class.java) == true }
                .mapNotNull { it.key }.toSet()
        }

    fun observeIncoming(uid: String): Flow<Map<String, FriendRequest>> =
        refFlow(db.child("friendRequests").child(uid)) { snap ->
            snap.children.mapNotNull { child ->
                val fromUid = child.key ?: return@mapNotNull null
                fromUid to FriendRequest(
                    fromUid = fromUid,
                    fromName = child.child("fromName").getValue(String::class.java).orEmpty(),
                    createdAt = child.child("createdAt").getValue(Long::class.java) ?: 0L
                )
            }.toMap()
        }

    fun observeOutgoing(uid: String): Flow<Set<String>> =
        refFlow(db.child("outgoingRequests").child(uid)) { snap ->
            snap.children.filter { it.getValue(Boolean::class.java) == true }
                .mapNotNull { it.key }.toSet()
        }

    // ------------------------------------------------------------------
    // Авторизация и профиль
    // ------------------------------------------------------------------

    suspend fun signUp(name: String, email: String, password: String) {
        val cleanEmail = email.trim()
        val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
        val uid = result.user?.uid ?: error("Не удалось создать аккаунт")
        val cleanName = name.trim().ifBlank { cleanEmail.substringBefore('@') }
        db.child("users").child(uid).updateChildren(
            mapOf(
                "uid" to uid,
                "name" to cleanName,
                "email" to cleanEmail,
                "searchName" to cleanName.lowercase(),
                "bio" to "",
                "avatarUrl" to "",
                "createdAt" to System.currentTimeMillis()
            )
        ).await()
    }

    suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email.trim(), password).await()
    }

    suspend fun resetPassword(email: String) {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    fun signOut() = auth.signOut()

    suspend fun changePassword(current: String, newPassword: String) {
        val user = auth.currentUser ?: error("Не выполнен вход")
        val email = user.email ?: error("У аккаунта нет email")
        user.reauthenticate(EmailAuthProvider.getCredential(email, current)).await()
        user.updatePassword(newPassword).await()
    }

    private suspend fun myProfile(): UserProfile? {
        val uid = auth.currentUser?.uid ?: return null
        return db.child("users").child(uid).get().await().let(::userFrom)
    }

    /** Если запись профиля в базе пропала — создаём её заново при входе. */
    suspend fun ensureProfile() {
        val user = auth.currentUser ?: return
        val ref = db.child("users").child(user.uid)
        if (ref.get().await().exists()) return
        val name = user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore('@')?.takeIf { it.isNotBlank() }
            ?: "Пользователь"
        ref.updateChildren(
            mapOf(
                "uid" to user.uid,
                "name" to name,
                "email" to user.email.orEmpty(),
                "searchName" to name.lowercase(),
                "bio" to "",
                "avatarUrl" to "",
                "createdAt" to System.currentTimeMillis()
            )
        ).await()
    }

    suspend fun updateProfile(name: String, bio: String) {
        val uid = auth.currentUser?.uid ?: error("Не выполнен вход")
        val cleanName = name.trim().ifBlank { "Пользователь" }
        db.child("users").child(uid).updateChildren(
            mapOf(
                "name" to cleanName,
                "searchName" to cleanName.lowercase(),
                "bio" to bio.trim()
            )
        ).await()
    }

    // ------------------------------------------------------------------
    // Друзья
    // ------------------------------------------------------------------

    suspend fun sendFriendRequest(toUid: String) {
        val me = auth.currentUser ?: error("Не выполнен вход")
        if (me.uid == toUid) return
        val name = myProfile()?.name ?: me.email.orEmpty()
        val updates = mapOf<String, Any>(
            "friendRequests/$toUid/${me.uid}/fromUid" to me.uid,
            "friendRequests/$toUid/${me.uid}/fromName" to name,
            "friendRequests/$toUid/${me.uid}/createdAt" to System.currentTimeMillis(),
            "outgoingRequests/${me.uid}/$toUid" to true
        )
        db.updateChildren(updates).await()
    }

    suspend fun acceptFriend(fromUid: String) {
        val me = auth.currentUser?.uid ?: error("Не выполнен вход")
        val updates = mapOf<String, Any>(
            "friends/$me/$fromUid" to true,
            "friends/$fromUid/$me" to true
        )
        db.updateChildren(updates).await()
        db.child("friendRequests/$me/$fromUid").removeValue().await()
        db.child("outgoingRequests/$fromUid/$me").removeValue().await()
    }

    suspend fun declineFriend(fromUid: String) {
        val me = auth.currentUser?.uid ?: error("Не выполнен вход")
        db.child("friendRequests/$me/$fromUid").removeValue().await()
        db.child("outgoingRequests/$fromUid/$me").removeValue().await()
    }

    suspend fun cancelRequest(toUid: String) {
        val me = auth.currentUser?.uid ?: error("Не выполнен вход")
        val updates = mapOf<String, Any?>(
            "friendRequests/$toUid/$me" to null,
            "outgoingRequests/$me/$toUid" to null
        )
        db.updateChildren(updates).await()
    }

    suspend fun removeFriend(uid: String) {
        val me = auth.currentUser?.uid ?: error("Не выполнен вход")
        val updates = mapOf<String, Any?>(
            "friends/$me/$uid" to null,
            "friends/$uid/$me" to null
        )
        db.updateChildren(updates).await()
    }

    // ------------------------------------------------------------------
    // Посты, лайки, комментарии
    // ------------------------------------------------------------------

    suspend fun createPost(text: String) {
        val me = auth.currentUser ?: error("Не выполнен вход")
        val key = db.child("posts").push().key ?: error("Не удалось создать пост")
        val profile = myProfile()
        val data = mapOf<String, Any>(
            "id" to key,
            "authorId" to me.uid,
            "authorName" to (profile?.name ?: me.email.orEmpty()),
            "text" to text.trim(),
            "createdAt" to System.currentTimeMillis()
        )
        db.child("posts").child(key).setValue(data).await()
    }

    suspend fun deletePost(postId: String) {
        val me = auth.currentUser?.uid ?: error("Не выполнен вход")
        val author = db.child("posts").child(postId).child("authorId").get().await()
            .getValue(String::class.java)
        if (author != me) error("Удалять можно только свои посты")
        db.child("posts").child(postId).removeValue().await()
    }

    suspend fun toggleLike(postId: String) {
        val uid = auth.currentUser?.uid ?: error("Не выполнен вход")
        val node = db.child("posts").child(postId).child("likes").child(uid)
        suspendCancellableCoroutine<Unit> { cont ->
            node.runTransaction(object : Transaction.Handler {
                override fun doTransaction(current: MutableData): Transaction.Result {
                    val liked = current.getValue(Boolean::class.java) == true
                    current.value = if (liked) null else true
                    return Transaction.success(current)
                }

                override fun onComplete(error: DatabaseError?, committed: Boolean, current: DataSnapshot?) {
                    if (!cont.isActive) return
                    if (error != null) cont.resumeWithException(error.toException()) else cont.resume(Unit)
                }
            })
        }
    }

    suspend fun addComment(postId: String, text: String) {
        val me = auth.currentUser ?: error("Не выполнен вход")
        val key = db.child("posts").child(postId).child("comments").push().key
            ?: error("Не удалось добавить комментарий")
        val data = mapOf<String, Any>(
            "id" to key,
            "authorId" to me.uid,
            "authorName" to (myProfile()?.name ?: me.email.orEmpty()),
            "text" to text.trim(),
            "createdAt" to System.currentTimeMillis()
        )
        db.child("posts").child(postId).child("comments").child(key).setValue(data).await()
    }

    suspend fun deleteComment(postId: String, commentId: String) {
        val me = auth.currentUser?.uid ?: error("Не выполнен вход")
        val author = db.child("posts").child(postId).child("comments").child(commentId)
            .child("authorId").get().await().getValue(String::class.java)
        if (author != me) error("Удалять можно только свои комментарии")
        db.child("posts").child(postId).child("comments").child(commentId).removeValue().await()
    }
}
