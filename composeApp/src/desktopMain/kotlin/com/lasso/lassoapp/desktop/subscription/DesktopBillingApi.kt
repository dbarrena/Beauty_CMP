package com.lasso.lassoapp.desktop.subscription

import com.lasso.lassoapp.data.remote.LASSO_API_URL
import com.lasso.lassoapp.data.remote.bodyOrThrow
import com.lasso.lassoapp.data.remote.endpoints.SalesUsage
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class DesktopBillingStatus(
    val provider: String? = null,
    val status: String = "none",
    @SerialName("cancel_at_period_end") val cancelAtPeriodEnd: Boolean = false,
)

@Serializable
internal data class BillingLink(val url: String)

internal interface DesktopBillingApi {
    suspend fun usage(): SalesUsage
    suspend fun status(): DesktopBillingStatus
    suspend fun checkout(): BillingLink
    suspend fun portal(): BillingLink
}

// Uses the existing authenticated client; account identity and prices stay on the server.
internal class KtorDesktopBillingApi(private val client: HttpClient, private val base: String = LASSO_API_URL) : DesktopBillingApi {
    override suspend fun usage(): SalesUsage = client.get(base + "sales/usage").bodyOrThrow()
    override suspend fun status(): DesktopBillingStatus = client.get(base + "billing/subscription").bodyOrThrow()
    override suspend fun checkout(): BillingLink = client.post(base + "billing/checkout-session").bodyOrThrow()
    override suspend fun portal(): BillingLink = client.post(base + "billing/portal-session").bodyOrThrow()
}
