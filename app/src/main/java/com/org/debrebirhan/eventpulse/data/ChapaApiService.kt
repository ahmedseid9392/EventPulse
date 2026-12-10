package com.org.debrebirhan.eventpulse.data

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

interface ChapaApiService {

    @POST("v1/transaction/initialize")
    suspend fun initializePayment(
        @Header("Authorization") authorizationToken: String,
        @Body request: ChapaInitRequest
    ): Response<ChapaInitResponse>

    @GET("v1/transaction/verify/{tx_ref}")
    suspend fun verifyPayment(
        @Header("Authorization") authorizationToken: String,
        @Path("tx_ref") txRef: String
    ): Response<ChapaVerifyResponse>
}
