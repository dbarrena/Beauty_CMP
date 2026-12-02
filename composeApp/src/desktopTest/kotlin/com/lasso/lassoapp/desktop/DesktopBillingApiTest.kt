package com.lasso.lassoapp.desktop

import com.lasso.lassoapp.data.remote.LassoApiException
import com.lasso.lassoapp.desktop.subscription.KtorDesktopBillingApi
import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Test
import java.net.InetSocketAddress
import kotlin.test.*

class DesktopBillingApiTest {
    @Test fun billingContractUsesAuthenticatedAccountRoutesAndPropagatesErrors() = runBlocking {
        val requests = mutableListOf<String>()
        var denied = false
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/lasso/api/") { exchange ->
            requests += "${exchange.requestMethod} ${exchange.requestURI}"
            val response = if (denied) """{"error":"Pagos no configurados"}""" else when (exchange.requestURI.path.substringAfter("/lasso/api/")) {
                "sales/usage" -> """{"used":90,"limit":100,"remaining":10,"can_create_sale":true}"""
                "billing/subscription" -> """{"provider":"stripe","status":"active","cancel_at_period_end":true,"current_period_end":1800000000000}"""
                else -> """{"url":"https://checkout.stripe.com/test"}"""
            }
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(if (denied) 503 else 200, response.toByteArray().size.toLong())
            exchange.responseBody.use { it.write(response.toByteArray()) }
        }
        server.start()
        val client = HttpClient(OkHttp) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            val api =
                KtorDesktopBillingApi(client, "http://127.0.0.1:${server.address.port}/lasso/api/")
            assertEquals(100, api.usage().limit)
            assertTrue(api.status().cancelAtPeriodEnd)
            assertEquals("https://checkout.stripe.com/test", api.checkout().url)
            api.portal()
            assertEquals(listOf("GET /lasso/api/sales/usage", "GET /lasso/api/billing/subscription",
                "POST /lasso/api/billing/checkout-session", "POST /lasso/api/billing/portal-session"), requests)
            denied = true
            val error = assertFailsWith<LassoApiException> { api.checkout() }
            assertEquals(503, error.statusCode)
            assertEquals("Pagos no configurados", error.message)
        } finally { client.close(); server.stop(0) }
    }
}
