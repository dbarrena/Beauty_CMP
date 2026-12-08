package com.lasso.lassoapp.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.lasso.lassoapp.MainNavigationBar
import com.lasso.lassoapp.MainTab
import com.lasso.lassoapp.screens.home.v2.HomeScreenV2
import com.lasso.lassoapp.screens.home.HomeScreenViewModel
import com.lasso.lassoapp.data.local.dao.SessionDao
import com.lasso.lassoapp.data.local.session.SessionRepository
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.model.Home
import com.lasso.lassoapp.model.room.Session
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.lang.reflect.Proxy
import com.lasso.lassoapp.screens.home.v2.HomeQuickActionsRow
import org.junit.Rule
import org.junit.Test

class SalesVisibilityUiTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun desktopSalesNavigationRequiresPermissionAndCanBeSelected() {
        val enabled = mutableStateOf(false)
        val selected = mutableStateOf(DesktopDestination.Calendar)
        compose.setContent { MaterialTheme {
            DesktopNavigationRail(selected.value, canViewSales = enabled.value, onSelect = { selected.value = it })
        } }
        compose.onNodeWithContentDescription("Ventas").assertDoesNotExist()
        compose.runOnIdle { enabled.value = true }
        compose.onNodeWithContentDescription("Ventas").assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("Ventas").assertIsSelected()
        compose.runOnIdle { enabled.value = false }
        compose.onNodeWithContentDescription("Ventas").assertDoesNotExist()
    }

    @Test
    fun salesNavigationIsHiddenUntilPermissionIsEnabled() {
        val enabled = mutableStateOf(false)
        compose.setContent { MaterialTheme {
            MainNavigationBar(MainTab.Home, canViewSales = enabled.value) {}
        } }
        compose.onNodeWithContentDescription("Ventas").assertDoesNotExist()
        compose.runOnIdle { enabled.value = true }
        compose.onNodeWithContentDescription("Ventas").assertExists()
    }

    @Test
    fun employeeSalesQuickActionRequiresPermissionAndDoesNotGrantAdminActions() {
        val enabled = mutableStateOf(false)
        compose.setContent { MaterialTheme { Box(Modifier.requiredSize(1000.dp, 500.dp)) {
            HomeQuickActionsRow({}, {}, {}, {}, {}, isAdmin = false, canViewSales = enabled.value)
        } } }
        compose.onNodeWithText("Ventas").assertDoesNotExist()
        compose.onNodeWithText("Nueva venta").assertExists()
        compose.runOnIdle { enabled.value = true }
        compose.onNodeWithText("Ventas").assertExists()
        compose.onNodeWithText("Comisiones").assertDoesNotExist()
    }

    @Test
    fun employeeHomeStaysAppointmentsOnlyWhenSalesViewingIsEnabled() {
        val session = Session(partnerId = 7, employeeId = 8, partnerName = "Studio", employeeName = "Ana",
            employeeRole = "empleado", token = "token", canSeeSales = true)
        val dao = object : SessionDao {
            override suspend fun getSession() = session
            override suspend fun getSessions() = listOf(session)
            override suspend fun insert(session: Session): Long = error("Unexpected")
            override suspend fun deleteAll(): Int = error("Unexpected")
        }
        val api = Proxy.newProxyInstance(LassoApi::class.java.classLoader, arrayOf(LassoApi::class.java)) { _, method, _ ->
            when (method.name) {
                "getHome" -> Home(10, "$100.00", 10, 5, 5, todayEarnings = "$20.00", weekEarnings = "$100.00")
                else -> error("Unexpected call: " + method.name)
            }
        } as LassoApi
        val app = koinApplication { modules(module {
            single { SessionRepository(dao) }
            single<LassoApi> { api }
            factory { HomeScreenViewModel(get(), get()) }
        }) }
        val owner = object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() }
        try {
            compose.setContent { CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { KoinIsolatedContext(app) { MaterialTheme { Box(Modifier.requiredSize(1000.dp, 900.dp)) {
                HomeScreenV2({}, {}, {}, {}, {})
            } } } } }
            compose.onNodeWithText("Studio").assertExists()
            compose.onNodeWithText("Agenda de hoy").assertExists()
            compose.onNodeWithText("Ventas").assertExists()
            compose.onNodeWithText("Ventas hoy").assertDoesNotExist()
            compose.onNodeWithText("Transacciones").assertDoesNotExist()
            compose.onNodeWithText("Semana").assertDoesNotExist()
            compose.onNodeWithText("$20.00").assertDoesNotExist()
            compose.onNodeWithText("$100.00").assertDoesNotExist()
        } finally { owner.viewModelStore.clear(); app.close() }
    }
}
