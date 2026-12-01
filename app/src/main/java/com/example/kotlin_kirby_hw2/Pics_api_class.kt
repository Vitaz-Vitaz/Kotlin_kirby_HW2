package com.example.kotlin_kirby_hw2

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface Pics_api_class {

    @GET("v2/list")
    suspend fun getPictures(
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): List<Picture_Information>

    companion object {
        const val BASE_URL = "https://picsum.photos/"

        val instance: Pics_api_class by lazy {
            Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(Pics_api_class::class.java)
        }
    }
}