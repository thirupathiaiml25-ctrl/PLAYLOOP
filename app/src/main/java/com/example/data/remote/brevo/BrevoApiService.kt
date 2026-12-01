package com.example.data.remote.brevo

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST

interface BrevoApiService {

    @Headers(
        "Accept: application/json",
        "Content-Type: application/json"
    )
    @POST("v3/smtp/email")
    suspend fun sendTransacEmail(
        @Header("api-key") apiKey: String,
        @Body request: SendSmtpEmailRequest
    ): Response<SendSmtpEmailResponse>
}
