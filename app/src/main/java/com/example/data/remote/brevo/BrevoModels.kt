package com.example.data.remote.brevo

import com.squareup.moshi.Json

data class BrevoEmailAddress(
    @param:Json(name = "name")
    val name: String? = null,
    @param:Json(name = "email")
    val email: String
)

data class SendSmtpEmailRequest(
    @param:Json(name = "sender")
    val sender: BrevoEmailAddress,
    @param:Json(name = "to")
    val to: List<BrevoEmailAddress>,
    @param:Json(name = "subject")
    val subject: String,
    @param:Json(name = "htmlContent")
    val htmlContent: String,
    @param:Json(name = "textContent")
    val textContent: String? = null
)

data class SendSmtpEmailResponse(
    @param:Json(name = "messageId")
    val messageId: String? = null
)

data class BrevoErrorResponse(
    @param:Json(name = "code")
    val code: String? = null,
    @param:Json(name = "message")
    val message: String? = null
)
