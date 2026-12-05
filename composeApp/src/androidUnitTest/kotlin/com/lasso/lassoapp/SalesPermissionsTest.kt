package com.lasso.lassoapp

import androidx.lifecycle.ViewModelStore
import com.lasso.lassoapp.data.local.dao.SessionDao
import com.lasso.lassoapp.data.local.session.SessionRepository
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.model.room.Session
import com.lasso.lassoapp.screens.sales.v2.SalesPeriodFilter
import com.lasso.lassoapp.screens.sales.v2.SalesScreenViewModelV2
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import java.lang.reflect.Proxy
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class SalesPermissionsTest {
    private fun accessTest(role: String, enabled: Boolean, verify: suspend TestScope.(SalesScreenViewModelV2, MutableList<Pair<Long, Long>>) -> Unit) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val session = Session(partnerId = 7, employeeId = 8, partnerName = "Studio", employeeName = "Ana",
                employeeRole = role, token = "token", canSeeSales = enabled)
            val repository = SessionRepository(object : SessionDao {
                override suspend fun getSession() = session
                override suspend fun getSessions() = listOf(session)
                override suspend fun insert(session: Session): Long = error("Unexpected write")
                override suspend fun deleteAll(): Int = error("Unexpected logout")
            })
            val requests = mutableListOf<Pair<Long, Long>>()
            val api = Proxy.newProxyInstance(LassoApi::class.java.classLoader, arrayOf(LassoApi::class.java)) { _, method, args ->
                when (method.name) {
                    "getSalesBetweenDates" -> { requests += (args[0] as Long) to (args[1] as Long); emptyList<Any>() }
                    else -> error("Unexpected API call: " + method.name)
                }
            } as LassoApi
            val model = SalesScreenViewModelV2(api, repository)
            store.put("sales", model)
            runCurrent()
            verify(model, requests)
        } finally { store.clear(); Dispatchers.resetMain() }
    }

    @Test
    fun disabledEmployeeCannotFetchSalesThroughAnyPeriodOrReload() = accessTest("empleado", false) { model, requests ->
        assertTrue(model.state.value.permissionsLoaded)
        assertFalse(model.state.value.canViewSales)
        SalesPeriodFilter.entries.forEach(model::loadForPeriod)
        model.applyCustomDateRange(0, 1)
        model.reloadSales()
        model.deleteSale(1)
        runCurrent()
        assertTrue(requests.isEmpty())
    }

    @Test
    fun enabledEmployeeFetchesLocalTodayButCannotChooseHistoryOrModifySales() = accessTest("empleado", true) { model, requests ->
        assertTrue(model.state.value.canViewSales)
        assertFalse(model.state.value.isAdmin)
        assertEquals(1, requests.size)
        val range = requests.single()
        val zone = TimeZone.currentSystemDefault()
        val dayStart = Instant.fromEpochMilliseconds(range.first).toLocalDateTime(zone)
        assertEquals(0, dayStart.hour)
        assertEquals(0, dayStart.minute)
        val nextDayStart = Instant.fromEpochMilliseconds(range.second).toLocalDateTime(zone)
        assertEquals(0, nextDayStart.hour)
        assertEquals(0, nextDayStart.minute)
        for (period in listOf(SalesPeriodFilter.ThisWeek, SalesPeriodFilter.ThisMonth, SalesPeriodFilter.Custom)) model.loadForPeriod(period)
        model.applyCustomDateRange(0, 1)
        model.deleteSale(1)
        runCurrent()
        assertEquals(1, requests.size)
        assertEquals(SalesPeriodFilter.Today, model.state.value.periodFilter)
        model.reloadSales()
        runCurrent()
        assertEquals(2, requests.size)
    }

    @Test
    fun adminCanFetchAllPeriodsWithSalesToggleDisabled() = accessTest("administrador", false) { model, requests ->
        assertTrue(model.state.value.canViewSales)
        assertTrue(model.state.value.isAdmin)
        model.loadForPeriod(SalesPeriodFilter.ThisWeek)
        runCurrent()
        model.loadForPeriod(SalesPeriodFilter.ThisMonth)
        runCurrent()
        model.applyCustomDateRange(1_700_000_000_000, 1_700_086_400_000)
        runCurrent()
        assertEquals(4, requests.size)
        assertEquals(SalesPeriodFilter.Custom, model.state.value.periodFilter)
    }
}
