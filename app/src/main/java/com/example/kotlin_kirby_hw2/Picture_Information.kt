package com.example.kotlin_kirby_hw2

import kotlin.math.roundToInt

// Описание одной картинки из ответа сервера.
data class Picture_Information(
    val id: String,
    val width: Int,
    val height: Int,
) {

    fun imageUrl(targetWidth: Int): String {
        val targetHeight = (targetWidth.toDouble() * height / width).roundToInt().coerceAtLeast(1)
        return "${Pics_api_class.BASE_URL}id/$id/$targetWidth/$targetHeight"
    }
}