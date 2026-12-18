package com.lasso.lassoapp.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.lasso.lassoapp.screens.admin.AdminScreen
import com.lasso.lassoapp.screens.cash_closure.create.CashClosureScreen
import com.lasso.lassoapp.screens.cash_closure.records.CashClosureRecordsScreen
import com.lasso.lassoapp.screens.clients.ClientsScreen
import com.lasso.lassoapp.screens.clients.inactive.InactiveClientsScreen
import com.lasso.lassoapp.screens.commissions.CommissionsScreen
import com.lasso.lassoapp.screens.configuration.ConfigurationScreen
import com.lasso.lassoapp.screens.configuration.ConfigurationScreenRoutes
import com.lasso.lassoapp.screens.employees.EmployeesScreen
import com.lasso.lassoapp.screens.product_catalog.ProductCatalogScreen
import com.lasso.lassoapp.screens.profile.ProfileScreen
import com.lasso.lassoapp.screens.reports.sales_by_product_category.SalesByProductCategoryScreen
import com.lasso.lassoapp.ui.theme.LassoPageBackground
import com.lasso.lassoapp.ui.theme.LassoPrimary

private const val MORE_ROOT = "more"

/** Shared Más screens with their own back stack inside the persistent desktop rail. */
@Composable
internal fun DesktopMoreRoute(
    canViewClients: Boolean,
    onLoggedOut: () -> Unit,
    onBranchChanged: () -> Unit,
) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = MORE_ROOT,
        modifier = Modifier.fillMaxSize(),
    ) {
        composable(MORE_ROOT) {
            ConfigurationScreen(
                onLoggedOut = onLoggedOut,
                onConfigurationNavigation = { navController.navigate(it.name) { launchSingleTop = true } },
            )
        }
        ConfigurationScreenRoutes.entries.forEach { route ->
            composable(route.name) {
                DesktopMoreScreen(route, onBack = { navController.popBackStack() }) {
                    when (route) {
                        ConfigurationScreenRoutes.PROFILE -> ProfileScreen(onBranchChanged = onBranchChanged)
                        ConfigurationScreenRoutes.ADMIN -> AdminScreen()
                        ConfigurationScreenRoutes.EMPLOYEES -> EmployeesScreen()
                        ConfigurationScreenRoutes.CLIENTS -> if (canViewClients) ClientsScreen()
                        ConfigurationScreenRoutes.INACTIVE_CLIENTS -> if (canViewClients) InactiveClientsScreen()
                        ConfigurationScreenRoutes.PRODUCT_CATALOG -> ProductCatalogScreen()
                        ConfigurationScreenRoutes.COMMISSIONS -> CommissionsScreen()
                        ConfigurationScreenRoutes.CASH_CLOSURE -> CashClosureScreen()
                        ConfigurationScreenRoutes.CASH_CLOSURE_RECORDS -> CashClosureRecordsScreen()
                        ConfigurationScreenRoutes.SALES_BY_PRODUCT_CATEGORIES -> SalesByProductCategoryScreen()
                    }
                }
            }
        }
    }
}

/** Reserve a small gutter beside the shared screen's existing title for desktop navigation. */
@Composable
private fun DesktopMoreScreen(
    route: ConfigurationScreenRoutes,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    val chevronTop = when (route) {
        ConfigurationScreenRoutes.PRODUCT_CATALOG, ConfigurationScreenRoutes.COMMISSIONS -> 4.dp
        else -> 8.dp
    }
    Box(Modifier.fillMaxSize().background(LassoPageBackground)) {
        Box(Modifier.fillMaxSize().padding(start = 40.dp)) { content() }
        IconButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.TopStart).padding(top = chevronTop).size(48.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Volver a Más",
                tint = LassoPrimary,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}
