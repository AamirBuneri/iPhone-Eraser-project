package com.example.data.network

import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object NetworkClient {

    const val BASE_URL = "https://www.aamirbuneri.com/erase/"
    const val VERIFY_ENDPOINT_DISPLAY = "https://www.aamirbuneri.com/erase/verify.php"
    const val WHATSAPP_PHONE_E164 = "+923288633540"
    const val WHATSAPP_PHONE_DIGITS = "923288633540"

    val moshi: Moshi = Moshi.Builder().build()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        // Never log request/response bodies so OTP codes and session tokens stay private
        level = HttpLoggingInterceptor.Level.NONE
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "ABiPhoneEraser-Android/1.0")
                .header("X-Requested-With", "com.aistudio.abiphoneeraser")
                .build()
            chain.proceed(request)
        }
        .addInterceptor(loggingInterceptor)
        .build()

    val otpApiService: OtpApiService = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OtpApiService::class.java)
}
