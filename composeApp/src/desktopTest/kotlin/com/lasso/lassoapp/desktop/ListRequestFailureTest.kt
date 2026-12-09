package com.lasso.lassoapp.desktop

import com.lasso.lassoapp.data.remote.LassoApiException
import com.lasso.lassoapp.data.remote.endpoints.KtorCashClosureApi
import com.lasso.lassoapp.data.remote.endpoints.KtorCatalogApi
import com.lasso.lassoapp.data.remote.endpoints.KtorEmployeesApi
import com.lasso.lassoapp.data.remote.endpoints.KtorReportsApi
import com.lasso.lassoapp.data.remote.endpoints.KtorSalesApi
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.plugin
import kotlinx.coroutines.runBlocking
import org.junit.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class ListRequestFailureTest {
    @Test
    fun failedListsPropagateTheRequestError() = runBlocking {
        val failure = LassoApiException("Servicio no disponible", 503)
        val client = HttpClient(OkHttp).apply { plugin(HttpSend).intercept { throw failure } }
        try {
            val catalog = KtorCatalogApi(client)
            val requests = listOf<suspend () -> List<*>>(
                catalog::getProducts,
                catalog::getServices,
                catalog::getProductCategories,
                KtorEmployeesApi(client)::getEmployees,
                KtorCashClosureApi(client)::getCashClosureRecords,
                { KtorReportsApi(client).calculateCommissions(1, 1, 2) },
                { KtorSalesApi(client).getSalesBetweenDates(1, 2) },
            )
            for (request in requests) {
                assertSame(failure, assertFailsWith<LassoApiException> { request() })
            }
        } finally {
            client.close()
        }
    }
}
