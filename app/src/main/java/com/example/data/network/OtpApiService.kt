package com.example.data.network

import com.example.data.model.OtpVerifyRequest
import com.example.data.model.OtpVerifyResponse
import com.example.data.model.ServerHealthResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query

interface OtpApiService {

    @Headers(
        "Accept: application/json",
        "Content-Type: application/json"
    )
    @POST("verify.php")
    suspend fun verifyOtp(
        @Body request: OtpVerifyRequest
    ): Response<OtpVerifyResponse>

    @Headers("Accept: application/json")
    @GET("verify.php")
    suspend fun checkHealth(
        @Query("action") action: String = "health"
    ): Response<ServerHealthResponse>
}
