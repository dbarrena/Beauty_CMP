package com.lasso.lassoapp.di

import com.lasso.lassoapp.AppViewModel
import com.lasso.lassoapp.screens.admin.AdminViewModel
import com.lasso.lassoapp.config.LassoDatabase
import com.lasso.lassoapp.data.local.dao.SessionDao
import com.lasso.lassoapp.data.local.session.SessionRepository
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.data.remote.KtorLassoApi
import com.lasso.lassoapp.screens.calendar.CalendarScreenViewModel
import com.lasso.lassoapp.screens.cash_closure.create.CashClosureViewModel
import com.lasso.lassoapp.screens.cash_closure.records.CashClosureRecordsScreenViewModel
import com.lasso.lassoapp.screens.commissions.CommissionsViewModel
import com.lasso.lassoapp.screens.clients.ClientsViewModel
import com.lasso.lassoapp.screens.clients.inactive.InactiveClientsViewModel
import com.lasso.lassoapp.screens.configuration.ConfigurationViewModel
import com.lasso.lassoapp.screens.employees.EmployeesViewModel
import com.lasso.lassoapp.screens.home.HomeScreenViewModel
import com.lasso.lassoapp.screens.login.LoginScreenViewModel
import com.lasso.lassoapp.screens.register.RegisterScreenViewModel
import com.lasso.lassoapp.screens.profile.ProfileViewModel
import com.lasso.lassoapp.screens.pos.PosViewModel
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.CheckoutDialogViewModelV2
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.SalePaymentsViewModel
import com.lasso.lassoapp.screens.product_categories.dialog.ProductCategoryModalViewModel
import com.lasso.lassoapp.screens.product_catalog.ProductCatalogViewModel
import com.lasso.lassoapp.screens.product_service.dialog.ProductServiceDialogViewModel
import com.lasso.lassoapp.screens.reports.sales_by_product_category.SalesByProductCategoryViewModel
import com.lasso.lassoapp.screens.sales.v2.SalesScreenViewModelV2
import com.lasso.lassoapp.screens.sales.detail.SaleDetailsDialogScreenViewModel
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.plugin
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

val dataModule = module {
    single<SessionRepository> { SessionRepository(get()) }

    single {
        val json = Json { ignoreUnknownKeys = true }
        val sessionRepository: SessionRepository = get()
        val client = HttpClient {
            install(ContentNegotiation) {
                json(json, contentType = ContentType.Application.Json)
            }
        }
        client.plugin(HttpSend).intercept { request ->
            sessionRepository.getToken()?.let { token ->
                request.headers.append(HttpHeaders.Authorization, "Bearer $token")
            }
            execute(request)
        }
        client
    }

    single<LassoApi> { KtorLassoApi(get()) }
}

val viewModelModule = module {
    factory { AdminViewModel(get<LassoApi>()) }
    factoryOf(::PosViewModel)
    factoryOf(::ProductServiceDialogViewModel)
    factoryOf(::SalesScreenViewModelV2)
    factoryOf(::ConfigurationViewModel)
    factoryOf(::CommissionsViewModel)
    factoryOf(::HomeScreenViewModel)
    factory { AppViewModel(get<SessionRepository>(), get<LassoApi>()) }
    factoryOf(::LoginScreenViewModel)
    factoryOf(::RegisterScreenViewModel)
    factory { ProfileViewModel(get(), get()) }
    factoryOf(::CalendarScreenViewModel)
    factoryOf(::CashClosureViewModel)
    factoryOf(::SaleDetailsDialogScreenViewModel)
    factoryOf(::CashClosureRecordsScreenViewModel)
    factoryOf(::ProductCategoryModalViewModel)
    factoryOf(::ProductCatalogViewModel)
    factoryOf(::SalesByProductCategoryViewModel)
    factory { EmployeesViewModel(get<LassoApi>()) }
    factoryOf(::ClientsViewModel)
    factoryOf(::InactiveClientsViewModel)
    factory { CheckoutDialogViewModelV2(get(), get()) }
    factory { SalePaymentsViewModel(get<LassoApi>()) }
}

fun daoModule() = module {
    single<SessionDao> { get<LassoDatabase>().sessionDao() }
}

fun initKoin(appDeclaration: KoinAppDeclaration = {}) {
    startKoin {
        appDeclaration()
        modules(
            platformModule(),
            daoModule(),
            dataModule,
            viewModelModule,
        )
    }
}

fun initKoinIos() = initKoin(appDeclaration = {})
