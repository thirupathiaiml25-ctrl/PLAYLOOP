package com.example.data.remote.brevo

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.TimeUnit

class BrevoOtpManager {

    private val secureRandom = SecureRandom()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }
        )
        .build()

    private val apiService: BrevoApiService = Retrofit.Builder()
        .baseUrl("https://api.brevo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(BrevoApiService::class.java)

    // In-memory OTP storage
    private var pendingOtp: String? = null
    private var pendingEmail: String? = null
    private var otpCreatedAt: Long = 0L
    private val otpExpiryMs = 10 * 60 * 1000L // 10 minutes

    companion object {
        const val DEFAULT_SENDER_EMAIL = "tirupatiakashkumar@gmail.com"
        const val DEFAULT_SENDER_NAME = "PlayLoop Sports"
    }

    private fun resolveApiKey(): String {
        return runCatching { BuildConfig.BREVO_API_KEY }.getOrDefault("").trim()
    }

    private fun resolveSenderEmail(): String {
        return runCatching { BuildConfig.BREVO_SENDER_EMAIL }.getOrDefault("")
            .trim()
            .ifBlank { DEFAULT_SENDER_EMAIL }
    }

    private fun resolveSenderName(): String {
        return runCatching { BuildConfig.BREVO_SENDER_NAME }.getOrDefault("")
            .trim()
            .ifBlank { DEFAULT_SENDER_NAME }
    }

    /**
     * Generates a random 6-digit numeric OTP.
     */
    fun generate6DigitOtp(): String {
        val code = 100000 + secureRandom.nextInt(900000)
        return code.toString()
    }

    /**
     * Sends an authentic transactional email with a 6-digit OTP using the Brevo API.
     */
    suspend fun sendOtpEmail(email: String, recipientName: String? = null): Result<String> = withContext(Dispatchers.IO) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank() || !trimmedEmail.contains("@") || !trimmedEmail.contains(".")) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid email address"))
        }

        val apiKey = resolveApiKey()
        val senderEmail = resolveSenderEmail()
        val senderName = resolveSenderName()

        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Brevo API key is not configured. Please provide your BREVO_API_KEY.")
            )
        }
        if (senderEmail.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Brevo sender email is not configured. Please provide your verified BREVO_SENDER_EMAIL.")
            )
        }

        val code = generate6DigitOtp()

        val htmlBody = """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <title>PlayLoop Login Verification</title>
            </head>
            <body style="font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; background-color: #0A192F; margin: 0; padding: 24px; color: #E2E8F0;">
              <div style="max-width: 520px; margin: 0 auto; background-color: #172A45; border-radius: 16px; border: 1px solid #10B981; padding: 32px; box-shadow: 0 10px 25px rgba(0,0,0,0.5);">
                <div style="text-align: center; margin-bottom: 24px;">
                  <div style="display: inline-block; background-color: #10B981; color: #0A192F; font-size: 24px; font-weight: 800; padding: 12px 24px; border-radius: 12px; letter-spacing: 1px;">
                    PLAYLOOP
                  </div>
                  <p style="color: #94A3B8; font-size: 14px; margin-top: 8px;">Sports Turf & Arena Booking</p>
                </div>
                
                <h2 style="color: #FFFFFF; font-size: 20px; font-weight: 700; margin-bottom: 12px; text-align: center;">Your One-Time Login Code</h2>
                <p style="color: #CBD5E1; font-size: 14px; line-height: 1.6; text-align: center;">
                  Use the 6-digit code below to log in or register your PlayLoop account. This code is valid for <strong>10 minutes</strong>.
                </p>
                
                <div style="margin: 28px 0; text-align: center;">
                  <div style="display: inline-block; background-color: #0A192F; border: 2px dashed #10B981; border-radius: 12px; padding: 16px 36px; font-size: 34px; font-weight: 800; letter-spacing: 8px; color: #10B981;">
                    $code
                  </div>
                </div>
                
                <p style="color: #94A3B8; font-size: 12px; line-height: 1.5; text-align: center; margin-top: 24px; border-top: 1px solid #334155; padding-top: 16px;">
                  If you did not request this login code, you can safely ignore this email. Never share this code with anyone.
                </p>
              </div>
            </body>
            </html>
        """.trimIndent()

        val textBody = "Your PlayLoop one-time login code is $code. Valid for 10 minutes. Do not share this code."

        val request = SendSmtpEmailRequest(
            sender = BrevoEmailAddress(name = senderName, email = senderEmail),
            to = listOf(BrevoEmailAddress(name = recipientName ?: "PlayLoop Athlete", email = trimmedEmail)),
            subject = "PlayLoop Login Verification Code: $code",
            htmlContent = htmlBody,
            textContent = textBody
        )

        try {
            Log.d("BrevoOtpManager", "Sending transactional email via Brevo to $trimmedEmail from $senderEmail")
            val response = apiService.sendTransacEmail(apiKey, request)
            if (response.isSuccessful) {
                pendingOtp = code
                pendingEmail = trimmedEmail.lowercase(Locale.ROOT)
                otpCreatedAt = System.currentTimeMillis()
                val messageId = response.body()?.messageId ?: "success"
                Log.d("BrevoOtpManager", "Email dispatched successfully with Brevo messageId: $messageId")
                Result.success("Verification code sent to $trimmedEmail!")
            } else {
                val errorRaw = response.errorBody()?.string() ?: ""
                Log.e("BrevoOtpManager", "Email API returned error code ${response.code()}: $errorRaw")
                val friendlyMessage = when (response.code()) {
                    401 -> "Email verification is temporarily unavailable. Please try again later."
                    400 -> "Could not send verification email. Please verify your email address."
                    403 -> "Email verification service is temporarily unavailable."
                    else -> "Failed to send verification email. Please try again."
                }
                Result.failure(Exception(friendlyMessage))
            }
        } catch (e: Exception) {
            Log.e("BrevoOtpManager", "Network exception when sending email: ${e.message}", e)
            Result.failure(Exception("Unable to reach email verification service. Please check your connection."))
        }
    }

    /**
     * Verifies the user-entered 6-digit OTP code against the pending session.
     */
    fun verifyOtp(email: String, enteredOtp: String): Result<Unit> {
        val trimmedCode = enteredOtp.trim()
        val normalizedEmail = email.trim().lowercase(Locale.ROOT)

        if (pendingOtp == null || pendingEmail == null) {
            return Result.failure(IllegalStateException("No pending OTP found. Please click 'Send OTP' first."))
        }

        if (System.currentTimeMillis() - otpCreatedAt > otpExpiryMs) {
            pendingOtp = null
            pendingEmail = null
            return Result.failure(IllegalStateException("OTP has expired. Please request a new code."))
        }

        if (pendingEmail != normalizedEmail) {
            return Result.failure(IllegalArgumentException("Email does not match the one where OTP was sent."))
        }

        if (pendingOtp != trimmedCode) {
            return Result.failure(IllegalArgumentException("Invalid verification code. Please check your email and try again."))
        }

        // OTP verified successfully; consume it
        pendingOtp = null
        pendingEmail = null
        return Result.success(Unit)
    }

    fun hasPendingOtp(): Boolean {
        return pendingOtp != null && (System.currentTimeMillis() - otpCreatedAt <= otpExpiryMs)
    }
}
