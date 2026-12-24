package com.adesk.app.core.network

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

fun createHttpClient(): OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(30, TimeUnit.SECONDS)
    .readTimeout(120, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .retryOnConnectionFailure(false)
    .build()
