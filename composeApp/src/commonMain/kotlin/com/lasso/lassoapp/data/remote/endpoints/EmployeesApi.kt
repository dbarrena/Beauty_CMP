package com.lasso.lassoapp.data.remote.endpoints

import com.lasso.lassoapp.data.remote.LASSO_API_URL
import com.lasso.lassoapp.data.remote.bodyOrThrow
import com.lasso.lassoapp.model.Employee
import com.lasso.lassoapp.model.EmployeeRegistrationRequest
import com.lasso.lassoapp.model.MessageResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

interface EmployeesApi {
    suspend fun getProfile(id: Int): Employee
    suspend fun updateProfile(id: Int, request: ProfileUpdateRequest): Employee
    suspend fun registerEmployee(employee: EmployeeRegistrationRequest): Employee
    suspend fun getEmployees(): List<Employee>
    suspend fun editEmployee(employee: Employee): Employee
    suspend fun disableEmployee(id: Int): String?
}

@Serializable
data class ProfileUpdateRequest(
    val name: String? = null,
    val email: String? = null,
    val password: String? = null,
)

@Serializable
private data class EmployeeEditRequest(
    val name: String,
    val email: String,
    val password: String? = null,
    val role: String,
    @SerialName("product_commission_percentage") val productCommissionPercentage: String?,
    @SerialName("service_commission_percentage") val serviceCommissionPercentage: String?,
    @SerialName("calendar_color") val calendarColor: String?,
    @SerialName("is_displayed_on_calendar") val isDisplayedOnCalendar: Boolean,
    @SerialName("can_see_clients") val canSeeClients: Boolean,
    @SerialName("can_see_sales") val canSeeSales: Boolean,
    @SerialName("can_view_full_calendar") val canViewFullCalendar: Boolean,
    @SerialName("allow_overlapping_appointments") val allowOverlappingAppointments: Boolean,
)

internal class KtorEmployeesApi(private val client: HttpClient) : EmployeesApi {
    override suspend fun disableEmployee(id: Int): String? =
        client.post(LASSO_API_URL + "employees/disable") {
            contentType(ContentType.Application.Json)
            setBody(mapOf("id" to id))
        }.bodyOrThrow<MessageResponse>().message

    override suspend fun getProfile(id: Int): Employee =
        client.get(LASSO_API_URL + "employees/all").bodyOrThrow<List<Employee>>()
            .firstOrNull { it.id == id } ?: error("No se pudo encontrar tu perfil.")

    override suspend fun updateProfile(id: Int, request: ProfileUpdateRequest): Employee =
        client.post(LASSO_API_URL + "employees/edit/$id") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.bodyOrThrow()

    override suspend fun registerEmployee(employee: EmployeeRegistrationRequest): Employee =
        client.post(LASSO_API_URL + "employees/add") {
            contentType(ContentType.Application.Json)
            setBody(employee.copy(partnerId = null))
        }.bodyOrThrow()

    override suspend fun getEmployees(): List<Employee> =
        client.get(LASSO_API_URL + "employees/all").bodyOrThrow()

    override suspend fun editEmployee(employee: Employee): Employee =
        client.post(LASSO_API_URL + "employees/edit/${employee.id}") {
            contentType(ContentType.Application.Json)
            setBody(
                EmployeeEditRequest(
                    name = employee.name,
                    email = employee.email,
                    password = employee.password,
                    role = employee.role,
                    productCommissionPercentage = employee.productCommissionPercentage,
                    serviceCommissionPercentage = employee.serviceCommissionPercentage,
                    calendarColor = employee.calendarColor,
                    isDisplayedOnCalendar = employee.isDisplayedOnCalendar,
                    canSeeClients = employee.canSeeClients,
                    canSeeSales = employee.canSeeSales,
                    canViewFullCalendar = employee.canViewFullCalendar,
                    allowOverlappingAppointments = employee.allowOverlappingAppointments,
                ),
            )
        }.bodyOrThrow()
}
