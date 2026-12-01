package com.example.kotlin_kirby_hw2

import android.content.Context
import com.google.gson.Gson

// Единое место, откуда ViewModel берёт данные: сеть и локальный кэш.
class Picture_rep(context: Context) {

    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    // Запрос страницы с сервера.
    suspend fun loadPage(page: Int, pageSize: Int): List<PictureInfo> {
        return Pics_api_class.instance.getPictures(page, pageSize)
    }

    // Запоминаем всё, что уже загрузили, чтобы показать при запуске без интернета.
    fun saveCache(pictures: List<PictureInfo>) {
        preferences.edit().putString(KEY_PICTURES, gson.toJson(pictures)).apply()
    }

    fun readCache(): List<PictureInfo> {
        val json = preferences.getString(KEY_PICTURES, null) ?: return emptyList()
        return try {
            gson.fromJson(json, Array<PictureInfo>::class.java).toList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private companion object {
        const val PREFERENCES_NAME = "picture_cache"
        const val KEY_PICTURES = "pictures"
    }
}