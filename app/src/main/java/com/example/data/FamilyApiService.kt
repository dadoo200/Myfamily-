package com.example.data

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

interface FamilyApiService {

    @GET
    suspend fun syncData(
        @Url url: String,
        @Query("action") action: String = "sync"
    ): SyncResponse

    @POST
    suspend fun postAction(
        @Url url: String,
        @Body payload: GenericPayload
    ): ActionResponse

    companion object {
        private val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        private val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(loggingInterceptor)
            .build()

        // نستخدم رابطاً أساسياً وهمياً لأننا سنقوم بتمرير الرابط الكامل ديناميكياً باستخدام @Url
        val instance: FamilyApiService by lazy {
            Retrofit.Builder()
                .baseUrl("https://script.google.com/")
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(FamilyApiService::class.java)
        }
    }
}
