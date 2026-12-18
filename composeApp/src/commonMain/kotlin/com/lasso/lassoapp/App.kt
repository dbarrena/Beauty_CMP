package com.lasso.lassoapp

import com.lasso.lassoapp.screens.pos.AppointmentPosDraft

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lasso.lassoapp.screens.calendar.CalendarScreen
import com.lasso.lassoapp.screens.calendar.CalendarScreenViewModel
import com.lasso.lassoapp.screens.commissions.CommissionsScreen
import com.lasso.lassoapp.screens.cash_closure.create.CashClosureScreen
import com.lasso.lassoapp.screens.cash_closure.records.CashClosureRecordsScreen
import com.lasso.lassoapp.screens.clients.ClientsScreen
import com.lasso.lassoapp.screens.clients.inactive.InactiveClientsScreen
import com.lasso.lassoapp.screens.configuration.ConfigurationScreen
import com.lasso.lassoapp.screens.configuration.ConfigurationScreenRoutes
import com.lasso.lassoapp.screens.home.v2.HomeScreenV2
import com.lasso.lassoapp.screens.login.LoginScreen
import com.lasso.lassoapp.screens.register.RegisterScreen
import com.lasso.lassoapp.screens.profile.ProfileScreen
import com.lasso.lassoapp.screens.pos.v2.PosScreenV2
import com.lasso.lassoapp.screens.product_catalog.ProductCatalogScreen
import com.lasso.lassoapp.screens.reports.sales_by_product_category.SalesByProductCategoryScreen
import com.lasso.lassoapp.screens.sales.v2.SalesScreenV2
import com.lasso.lassoapp.ui.theme.LightLassoColorScheme
import com.lasso.lassoapp.ui.theme.lassoTypography
import kotlinx.serialization.Serializable
import lassoapp.composeapp.generated.resources.Res
import lassoapp.composeapp.generated.resources.bell_icon
import lassoapp.composeapp.generated.resources.lasso_icon_full_cropped_title_only
import org.jetbrains.compose.resources.InternalResourceApi
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel

@Serializable
object HomeDestination

@Serializable
object PosDestination

@Serializable
object SalesDestination

@Serializable
object ConfigurationDestination

@Serializable
object ProfileDestination

@Serializable
data class DetailDestination(val objectId: Int)

@Serializable
object LoginDestination

@Serializable
object RegisterDestination

@Serializable
object CalendarDestination

@Serializable
object CashClosureDestination

@Serializable
object CashClosureRecordsDestination

@Serializable
object ProductCatalogDestination

@Serializable
object SalesByProductCategoriesDestination

@Serializable
object EmployeesDestination

@Serializable
object AdminDestination

@Serializable
object ClientsDestination

@Serializable
object InactiveClientsDestination

@Serializable
object CommissionsDestination

@OptIn(ExperimentalMaterial3Api::class, InternalResourceApi::class)
@Composable
fun App() {
    val viewModel = koinViewModel<AppViewModel>()
    val state by viewModel.state.collectAsState()
    key(state.isLoggedIn, state.session?.accessKey) {
        val owner = remember { object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() } }
        DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
        CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
            AppContent(viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, InternalResourceApi::class)
@Composable
private fun AppContent(viewModel: AppViewModel) {
    MaterialTheme(
        colorScheme = LightLassoColorScheme,
        typography = lassoTypography(),
    ) {
        val navController: NavHostController = rememberNavController()
        var appointmentPosDraft by remember { mutableStateOf<AppointmentPosDraft?>(null) }
        val openAppointmentPos: (AppointmentPosDraft) -> Unit = { draft ->
            appointmentPosDraft = draft
            navController.navigate(PosDestination) { launchSingleTop = true }
        }
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination

        val state = viewModel.state.collectAsState()

        val showBottomNav = isRootDestination(currentDestination)
        val showMainTopBar = isRootDestination(currentDestination)

        val onBackNavigation: () -> Unit = { navController.popBackStack() }

        val titleText: String = when {
            currentDestination?.hasRoute<HomeDestination>() == true -> "Inicio"
            currentDestination?.hasRoute<PosDestination>() == true -> "Punto de Venta"
            currentDestination?.hasRoute<SalesDestination>() == true -> "Ventas"
            currentDestination?.hasRoute<ConfigurationDestination>() == true -> "Herramientas"
            currentDestination?.hasRoute<DetailDestination>() == true -> "Detalle"
            currentDestination?.hasRoute<CalendarDestination>() == true -> "Calendario de citas"
            currentDestination?.hasRoute<CashClosureDestination>() == true -> "Corte de caja"
            currentDestination?.hasRoute<CashClosureRecordsDestination>() == true -> "Registro cortes de caja"
            currentDestination?.hasRoute<ProductCatalogDestination>() == true -> "Productos y Servicios"
            currentDestination?.hasRoute<SalesByProductCategoriesDestination>() == true -> "Ventas por Categoria"
            currentDestination?.hasRoute<EmployeesDestination>() == true -> "Empleados"
            currentDestination?.hasRoute<AdminDestination>() == true -> "Administracion Lasso"
            currentDestination?.hasRoute<ClientsDestination>() == true -> "Clientes"
            currentDestination?.hasRoute<InactiveClientsDestination>() == true -> "Clientes inactivos"
            currentDestination?.hasRoute<CommissionsDestination>() == true -> "Comisiones"
            currentDestination?.hasRoute<ProfileDestination>() == true -> "Perfil"
            else -> ""
        }

        state.value.isLoggedIn?.let { isLoggedIn ->
            println("isLoggedIn: $isLoggedIn")
            val startDestination = if (isLoggedIn) HomeDestination else LoginDestination

            Scaffold(
                topBar = {
                    AnimatedVisibility(visible = isLoggedIn) {
                        Surface(shadowElevation = 3.dp) {
                            TopAppBar(
                                title = {
                                    /*AnimatedContent(
                                        targetState = titleText,
                                        transitionSpec = {
                                            slideIn() togetherWith(fadeOut())
                                        }
                                    ) { targetTitle ->
                                        Text(text = targetTitle)
                                    }*/

                                    //Crossfade(targetState = titleText) { targetTitle ->
                                    Box(modifier = Modifier.padding(0.dp)) {
                                        Image(
                                            painter = painterResource(Res.drawable.lasso_icon_full_cropped_title_only),
                                            contentDescription = titleText.ifBlank { "LassoApp" },
                                            modifier = Modifier.height(20.dp),
                                        )
                                    }
                                    //}
                                },
                                navigationIcon = {
                                    if (!showMainTopBar) {
                                        IconButton(
                                            onClick = onBackNavigation
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Back",
                                                tint = MaterialTheme.colorScheme.primary,

                                                )
                                        }
                                    }
                                },
                                actions = {
                                    if (currentDestination?.hasRoute<CalendarDestination>() == true) {
                                        navBackStackEntry?.let { calendarEntry ->
                                            val calendarViewModel = koinViewModel<CalendarScreenViewModel>(
                                                viewModelStoreOwner = calendarEntry,
                                            )
                                            val calendarState by calendarViewModel.state.collectAsState()
                                            IconButton(
                                                onClick = calendarViewModel::retry,
                                                enabled = !calendarState.isLoading,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Refresh,
                                                    contentDescription = "Actualizar calendario",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                            IconButton(onClick = calendarViewModel::showDateDialog) {
                                                Icon(
                                                    imageVector = Icons.Default.CalendarMonth,
                                                    contentDescription = "Seleccionar fecha",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                        }
                                    ) {
                                        Icon(
                                            modifier = Modifier.size(20.dp),
                                            painter = painterResource(Res.drawable.bell_icon),
                                            contentDescription = "Profile",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    titleContentColor = MaterialTheme.colorScheme.onSurface
                                ),
                            )
                        }
                    }
                },
                bottomBar = {
                    if (showBottomNav && isLoggedIn) {
                        val selectedTab = when {
                            currentDestination?.hasRoute<CalendarDestination>() == true -> MainTab.Calendar
                            currentDestination?.hasRoute<PosDestination>() == true -> MainTab.Pos
                            currentDestination?.hasRoute<SalesDestination>() == true -> MainTab.Sales
                            currentDestination?.hasRoute<ConfigurationDestination>() == true -> MainTab.Configuration
                            else -> MainTab.Home
                        }
                        MainNavigationBar(selectedTab, canViewSales = state.value.session?.canViewSales == true) { tab ->
                            when (tab) {
                                MainTab.Home -> navController.navigate(HomeDestination)
                                MainTab.Calendar -> navController.navigate(CalendarDestination)
                                MainTab.Pos -> navController.navigate(PosDestination)
                                MainTab.Sales -> navController.navigate(SalesDestination)
                                MainTab.Configuration -> navController.navigate(ConfigurationDestination)
                            }
                        }
                    }
                },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
                    enterTransition = {
                        fadeIn()
                    },
                    exitTransition = {
                        fadeOut()
                    }
                ) {
                    composable<HomeDestination> {
                        HomeScreenV2(
                            onNavigateToPos = { navController.navigate(PosDestination) },
                            onOpenAppointmentPos = openAppointmentPos,
                            onNavigateToCalendar = { navController.navigate(CalendarDestination) },
                            onNavigateToSales = { navController.navigate(SalesDestination) },
                            onNavigateToCashClosure = { navController.navigate(CashClosureDestination) },
                            onNavigateToCommissions = { navController.navigate(CommissionsDestination) },
                        )
                    }
                    composable<PosDestination> {
                        PosScreenV2(appointmentPosDraft, onAppointmentLoaded = { appointmentPosDraft = null })
                    }
                    composable<SalesDestination> {
                        SalesScreenV2(
                            onBack = {
                                navController.navigate(HomeDestination) {
                                    launchSingleTop = true
                                }
                            },
                        )
                    }
                    composable<ConfigurationDestination> {
                        ConfigurationScreen(
                            onLoggedOut = {
                                viewModel.setLoggedOut()
                                navController.navigate(LoginDestination)
                            }
                        ) { destination ->
                            when (destination) {
                                ConfigurationScreenRoutes.ADMIN -> navController.navigate(AdminDestination)
                                ConfigurationScreenRoutes.PROFILE -> {
                                    navController.navigate(ProfileDestination)
                                }
                                ConfigurationScreenRoutes.CASH_CLOSURE -> {
                                    navController.navigate(CashClosureDestination)
                                }

                                ConfigurationScreenRoutes.CASH_CLOSURE_RECORDS -> {
                                    navController.navigate(CashClosureRecordsDestination)
                                }

                                ConfigurationScreenRoutes.SALES_BY_PRODUCT_CATEGORIES -> {
                                    navController.navigate(SalesByProductCategoriesDestination)
                                }

                                ConfigurationScreenRoutes.EMPLOYEES -> {
                                    navController.navigate(EmployeesDestination)
                                }

                                ConfigurationScreenRoutes.CLIENTS -> {
                                    navController.navigate(ClientsDestination)
                                }

                                ConfigurationScreenRoutes.INACTIVE_CLIENTS -> {
                                    navController.navigate(InactiveClientsDestination)
                                }

                                ConfigurationScreenRoutes.COMMISSIONS -> {
                                    navController.navigate(CommissionsDestination)
                                }

                                ConfigurationScreenRoutes.PRODUCT_CATALOG -> {
                                    navController.navigate(ProductCatalogDestination)
                                }
                            }
                        }
                    }
                    composable<LoginDestination> {
                        LoginScreen(onRegister = {
                            navController.navigate(RegisterDestination) { launchSingleTop = true }
                        }) {
                            viewModel.setLoggedIn()
                            navController.navigate(HomeDestination)
                        }
                    }
                    composable<RegisterDestination> {
                        RegisterScreen(onLogin = { navController.popBackStack() })
                    }
                    composable<ProfileDestination> {
                        ProfileScreen(onBranchChanged = {
                            viewModel.setLoggedIn()
                            navController.navigate(HomeDestination) {
                                popUpTo(navController.graph.id) { inclusive = true }
                                launchSingleTop = true
                            }
                        })
                    }
                    composable<CalendarDestination> {
                        CalendarScreen(onOpenPos = openAppointmentPos)
                    }
                    composable<CashClosureDestination> {
                        CashClosureScreen()
                    }
                    composable<CashClosureRecordsDestination> {
                        CashClosureRecordsScreen()
                    }
                    composable<ProductCatalogDestination> {
                        ProductCatalogScreen()
                    }
                    composable<SalesByProductCategoriesDestination> {
                        SalesByProductCategoryScreen()
                    }
                    composable<EmployeesDestination> {
                        com.lasso.lassoapp.screens.employees.EmployeesScreen()
                    }
                    composable<AdminDestination> {
                        com.lasso.lassoapp.screens.admin.AdminScreen()
                    }
                    composable<ClientsDestination> {
                        if (state.value.session?.canViewClients == true) ClientsScreen()
                    }
                    composable<InactiveClientsDestination> {
                        if (state.value.session?.canViewClients == true) InactiveClientsScreen()
                    }
                    composable<CommissionsDestination> {
                        CommissionsScreen()
                    }
                }
            }
        }
    }
}

fun isRootDestination(destination: NavDestination?): Boolean {
    return destination?.hasRoute<HomeDestination>() == true ||
            destination?.hasRoute<PosDestination>() == true ||
            destination?.hasRoute<SalesDestination>() == true ||
            destination?.hasRoute<ConfigurationDestination>() == true ||
            destination?.hasRoute<CalendarDestination>() == true
}
