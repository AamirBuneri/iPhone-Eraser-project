package com.example.data.repository

import com.example.data.model.OtpVerifyRequest
import com.example.data.model.OtpVerifyResponse
import com.example.data.model.ServerHealthState
import com.example.data.model.VerifiedSession
import com.example.data.network.NetworkClient
import com.example.data.network.OtpApiService
import com.example.data.preferences.SessionPreferences
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonEncodingException
import kotlinx.coroutines.flow.Flow
import java.io.IOException
import java.net.UnknownHostException

sealed interface OtpVerificationOutcome {
    data class Success(val session: VerifiedSession, val serverMessage: String) : OtpVerificationOutcome
    data class Failure(val errorMessage: String, val isServerNotDeployed: Boolean = false) : OtpVerificationOutcome
}

class EraserRepository(
    private val preferences: SessionPreferences,
    private val apiService: OtpApiService = NetworkClient.otpApiService
) {
    val sessionFlow: Flow<VerifiedSession?> = preferences.sessionFlow

    suspend fun getDeviceId(): String = preferences.getOrCreateDeviceId()

    suspend fun clearSession() = preferences.clearSession()

    suspend fun checkServerHealth(): ServerHealthState {
        val startMs = System.currentTimeMillis()
        return try {
            val response = apiService.checkHealth()
            val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.success) {
                    ServerHealthState.Online(
                        latencyMs = latency,
                        serverVersion = body.version.ifBlank { "1.0" }
                    )
                } else {
                    ServerHealthState.Offline("Endpoint responded with unexpected payload")
                }
            } else if (response.code() == 404) {
                ServerHealthState.Offline("Verification service temporarily unavailable")
            } else {
                ServerHealthState.Offline("Server returned HTTP ${response.code()}")
            }
        } catch (_: UnknownHostException) {
            ServerHealthState.Offline("No internet connection")
        } catch (_: JsonDataException) {
            ServerHealthState.Offline("Verification server unavailable")
        } catch (_: JsonEncodingException) {
            ServerHealthState.Offline("Verification server unavailable")
        } catch (e: IOException) {
            ServerHealthState.Offline("Connection timed out")
        } catch (_: Exception) {
            ServerHealthState.Offline("Unable to reach server")
        }
    }

    suspend fun verifyOtpWithServer(rawOtp: String, deviceId: String): OtpVerificationOutcome {
        val cleanOtp = rawOtp.filter { it.isDigit() }
        if (cleanOtp.length != 6) {
            return OtpVerificationOutcome.Failure("Please enter a valid 6-digit OTP code.")
        }

        return try {
            val response = apiService.verifyOtp(
                OtpVerifyRequest(
                    otp = cleanOtp,
                    deviceId = deviceId,
                    appVersion = "1.0"
                )
            )

            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.success && !body.token.isNullOrBlank()) {
                    val nowSec = System.currentTimeMillis() / 1000L
                    val expiresSec = body.expiresAt ?: (nowSec + 86400L)
                    val masked = "•••${cleanOtp.takeLast(3)}"
                    val session = VerifiedSession(
                        token = body.token,
                        plan = body.plan?.ifBlank { "PRO" } ?: "PRO",
                        expiresAtEpochSec = expiresSec,
                        verifiedAtEpochSec = nowSec,
                        maskedOtp = masked
                    )
                    preferences.saveSession(session)
                    OtpVerificationOutcome.Success(
                        session = session,
                        serverMessage = body.message.ifBlank { "OTP verified by server." }
                    )
                } else {
                    val msg = body?.message?.takeIf { it.isNotBlank() }
                        ?: "Invalid or expired OTP code. Tap Get OTP on WhatsApp."
                    OtpVerificationOutcome.Failure(msg)
                }
            } else {
                val parsedError = parseErrorBody(response.errorBody()?.string())
                when (response.code()) {
                    404 -> OtpVerificationOutcome.Failure(
                        errorMessage = "Verification server is currently unavailable. Please try again later.",
                        isServerNotDeployed = true
                    )
                    429 -> OtpVerificationOutcome.Failure(
                        errorMessage = parsedError ?: "Too many attempts. Please wait a few minutes and try again."
                    )
                    401, 403 -> OtpVerificationOutcome.Failure(
                        errorMessage = parsedError ?: "OTP rejected by server. Request a fresh OTP via WhatsApp."
                    )
                    else -> OtpVerificationOutcome.Failure(
                        errorMessage = parsedError ?: "Server error (HTTP ${response.code()}). Please try again."
                    )
                }
            }
        } catch (_: UnknownHostException) {
            OtpVerificationOutcome.Failure("No internet connection. Check your network and retry.")
        } catch (_: JsonDataException) {
            OtpVerificationOutcome.Failure(
                errorMessage = "Verification server is currently unavailable. Please try again shortly.",
                isServerNotDeployed = true
            )
        } catch (_: JsonEncodingException) {
            OtpVerificationOutcome.Failure(
                errorMessage = "Verification server is currently unavailable. Please try again shortly.",
                isServerNotDeployed = true
            )
        } catch (_: IOException) {
            OtpVerificationOutcome.Failure("Connection timed out. Please check your internet and retry.")
        } catch (_: Exception) {
            OtpVerificationOutcome.Failure("Unexpected error while verifying OTP.")
        }
    }

    private fun parseErrorBody(rawBody: String?): String? {
        if (rawBody.isNullOrBlank()) return null
        return try {
            val adapter = NetworkClient.moshi.adapter(OtpVerifyResponse::class.java)
            adapter.fromJson(rawBody)?.message?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }
}
