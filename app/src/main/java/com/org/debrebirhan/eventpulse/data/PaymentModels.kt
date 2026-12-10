package com.org.debrebirhan.eventpulse.data

import com.google.gson.annotations.SerializedName

enum class PaymentType {
    ATTENDEE_BOOKING,
    ORGANIZER_SUBSCRIPTION
}

data class ChapaInitRequest(
    @SerializedName("amount") val amount: String,
    @SerializedName("currency") val currency: String = "ETB",
    @SerializedName("email") val email: String,
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("phone_number") val phoneNumber: String,
    @SerializedName("tx_ref") val txRef: String,
    @SerializedName("callback_url") val callbackUrl: String = "https://checkout.chapa.co/dev/null",
    @SerializedName("return_url") val returnUrl: String = "https://eventpulse.app/chapa-return",
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null
)

data class ChapaInitData(
    @SerializedName("checkout_url") val checkoutUrl: String? = null
)

data class ChapaInitResponse(
    @SerializedName("message") val message: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("data") val data: ChapaInitData? = null
)

data class ChapaVerifyData(
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("currency") val currency: String? = null,
    @SerializedName("amount") val amount: Any? = null,
    @SerializedName("charge") val charge: Any? = null,
    @SerializedName("mode") val mode: String? = null,
    @SerializedName("method") val method: String? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("reference") val reference: String? = null,
    @SerializedName("tx_ref") val txRef: String? = null
)

data class ChapaVerifyResponse(
    @SerializedName("message") val message: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("data") val data: ChapaVerifyData? = null
)

sealed class PaymentUiState {
    object Idle : PaymentUiState()
    object Initializing : PaymentUiState()
    data class ReadyForCheckout(val checkoutUrl: String, val txRef: String) : PaymentUiState()
    object Verifying : PaymentUiState()
    data class Success(val txRef: String) : PaymentUiState()
    data class Error(val message: String) : PaymentUiState()
}
