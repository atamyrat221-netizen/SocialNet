package com.socialnet.app.data

/** Профиль пользователя. Значения по умолчанию нужны Firebase для десериализации. */
data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val searchName: String = "",
    val createdAt: Long = 0L
)

/** Запись в ленте. Лайки и комментарии хранятся внутри поста. */
data class Post(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatar: String = "",
    val text: String = "",
    val imageUrl: String = "",
    val createdAt: Long = 0L,
    val likes: Map<String, Boolean> = emptyMap(),
    val comments: Map<String, Comment> = emptyMap()
)

data class Comment(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    val createdAt: Long = 0L
)

/** Входящий запрос в друзья: friendRequests/{кому}/{от кого}. */
data class FriendRequest(
    val fromUid: String = "",
    val fromName: String = "",
    val createdAt: Long = 0L
)
