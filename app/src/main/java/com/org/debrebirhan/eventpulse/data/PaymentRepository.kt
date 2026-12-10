package com.org.debrebirhan.eventpulse.data

import com.org.debrebirhan.eventpulse.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class PaymentRepository {

    private val apiService: ChapaApiService by lazy {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl("https://api.chapa.co/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ChapaApiService::class.java)
    }

    private val authHeader: String
        get() {
            val key = BuildConfig.CHAPA_SECRET_KEY
            return if (key.startsWith("Bearer ")) key else "Bearer $key"
        }

    suspend fun initializePayment(
        amount: String,
        email: String,
        firstName: String,
        lastName: String,
        phoneNumber: String,
        txRef: String,
        title: String? = null,
        description: String? = null
    ): Result<String> {
        return try {
            val sanitizedAmount = amount.replace(Regex("[^0-9.]"), "")
            val numericAmount = sanitizedAmount.toDoubleOrNull()
            if (sanitizedAmount.isBlank() || numericAmount == null || numericAmount < 0.0) {
                return Result.failure(IllegalArgumentException("Invalid payment amount: $amount"))
            }

            if (numericAmount == 0.0) {
                return Result.success("FREE_TICKET")
            }

            val request = ChapaInitRequest(
                amount = sanitizedAmount,
                email = email.ifBlank { "guest@eventpulse.app" },
                firstName = firstName.ifBlank { "EventPulse" },
                lastName = lastName.ifBlank { "User" },
                phoneNumber = phoneNumber.ifBlank { "0900000000" },
                txRef = txRef,
                title = title,
                description = description
            )

            val response = apiService.initializePayment(authHeader, request)
            if (response.isSuccessful) {
                val body = response.body()
                val checkoutUrl: String? = body?.data?.checkoutUrl
                if (!checkoutUrl.isNullOrBlank()) {
                    Result.success(checkoutUrl)
                } else {
                    Result.failure(Exception(body?.message ?: "Chapa payment initialization failed."))
                }
            } else {
                val errorMsg = response.errorBody()?.string() ?: "HTTP ${response.code()}: ${response.message()}"
                Result.failure(Exception("Payment init error: $errorMsg"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyPayment(txRef: String): Result<ChapaVerifyData> {
        if (txRef.startsWith("EP-FREE-")) {
            return Result.success(ChapaVerifyData(status = "success", txRef = txRef))
        }
        return try {
            val response = apiService.verifyPayment(authHeader, txRef)
            if (response.isSuccessful) {
                val body = response.body()
                val verifyData: ChapaVerifyData? = body?.data
                val isStatusSuccess = body?.status.equals("success", ignoreCase = true) ||
                        verifyData?.status.equals("success", ignoreCase = true)

                if (isStatusSuccess && verifyData != null) {
                    Result.success(verifyData)
                } else {
                    val statusMsg = verifyData?.status ?: "unverified"
                    Result.failure(Exception("Transaction verification failed (Status: $statusMsg). Booking not confirmed."))
                }
            } else {
                val errorMsg = response.errorBody()?.string() ?: "HTTP ${response.code()}: ${response.message()}"
                Result.failure<ChapaVerifyData>(Exception("Verification API error: $errorMsg"))
            }
        } catch (e: Exception) {
            Result.failure<ChapaVerifyData>(e)
        }
    }
}
