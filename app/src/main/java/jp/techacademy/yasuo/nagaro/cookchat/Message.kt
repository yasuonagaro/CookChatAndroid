package jp.techacademy.yasuo.nagaro.cookchat

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Message(
    val id: String = "",
    val text: String = "",
    val senderId: String = "",
    val senderName: String = "",
    @ServerTimestamp val timestamp: Date? = null,
    val reactions: Long = 0
)