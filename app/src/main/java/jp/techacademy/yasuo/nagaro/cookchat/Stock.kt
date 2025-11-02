package jp.techacademy.yasuo.nagaro.cookchat

import java.util.Date

data class Stock(
    val id: String = "",
    val name: String = "",
    val quantity: String = "",
    val expiryDate: Date? = null,
    val unit: String = ""
)