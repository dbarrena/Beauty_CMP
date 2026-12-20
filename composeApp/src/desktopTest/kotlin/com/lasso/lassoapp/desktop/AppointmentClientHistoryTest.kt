package com.lasso.lassoapp.desktop

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.model.AppointmentClientSummary
import com.lasso.lassoapp.model.CalendarAppointment
import com.lasso.lassoapp.model.Client
import com.lasso.lassoapp.model.ClientDetails
import com.lasso.lassoapp.screens.calendar.dialog.AppointmentDialog
import com.lasso.lassoapp.screens.utils.toEpochMillis
import kotlinx.coroutines.CompletableDeferred
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.Test
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.lang.reflect.Proxy
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class AppointmentClientHistoryTest {
    @Test
    fun loadsHistoryOnlyAfterExpandingAndHidesItWhenClientIsRemoved() =
        runDesktopComposeUiTest(width = 1024, height = 620) {
            val client = Client(42, "Ana", partnerId = 7)
            val appointment = CalendarAppointment(
                id = 11,
                client = AppointmentClientSummary(client.id, client.name),
                services = emptyList(),
                startsAt = LocalDateTime(2024, 1, 1, 10, 0).toEpochMillis(),
                endsAt = LocalDateTime(2024, 1, 1, 11, 0).toEpochMillis(),
            )
            val requests = mutableListOf<Int>()
            val details = CompletableDeferred<ClientDetails>()
            val unused = Proxy.newProxyInstance(
                LassoApi::class.java.classLoader,
                arrayOf(LassoApi::class.java),
            ) { _, method, _ -> error("Unexpected API call: ${method.name}") } as LassoApi
            val api = object : LassoApi by unused {
                override suspend fun getClients() = listOf(client)

                override suspend fun getClientDetails(id: Int): ClientDetails {
                    requests += id
                    return details.await()
                }
            }
            val app = koinApplication { modules(module { single<LassoApi> { api } }) }
            try {
                setContent {
                    KoinIsolatedContext(app) {
                        MaterialTheme {
                            AppointmentDialog(
                                appointment = appointment,
                                appointmentEmployeeId = null,
                                employees = emptyList(),
                                services = emptyList(),
                                initialDate = LocalDate(2024, 1, 1),
                                isSaving = false,
                                isDeleting = false,
                                onDismiss = {},
                                onEditClient = null,
                                onResult = {},
                                onDelete = {},
                            )
                        }
                    }
                }
                val expander = onNodeWithText("Historial de cliente")
                expander.performScrollTo().assertIsDisplayed()
                    .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Contraído"))
                val historyLabel = onNodeWithText("Historial de cliente", useUnmergedTree = true)
                val notesLabel = onNodeWithText("Notas (opcional)", useUnmergedTree = true)
                assertEquals(notesLabel.getUnclippedBoundsInRoot().left, historyLabel.getUnclippedBoundsInRoot().left)
                onNodeWithText("Historial de citas").assertDoesNotExist()
                onNodeWithContentDescription("Cargando historial de citas").assertDoesNotExist()
                runOnIdle { assertTrue(requests.isEmpty()) }

                expander.performClick()
                    .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expandido"))
                onNodeWithContentDescription("Cargando historial de citas").assertIsDisplayed()
                onNodeWithContentDescription("Cargando historial de ventas").assertIsDisplayed()
                runOnIdle {
                    assertEquals(listOf(client.id), requests)
                    details.complete(ClientDetails(client, appointments = emptyList(), sales = emptyList(), canViewSales = true))
                }

                onNodeWithText("Historial de citas").assertIsDisplayed()
                onNodeWithText("Historial de ventas").assertIsDisplayed()
                expander.performScrollTo().performClick()
                    .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Contraído"))
                onNodeWithText("Historial de citas").assertDoesNotExist()
                onNodeWithContentDescription("Quitar cliente").performScrollTo().performClick()
                expander.assertDoesNotExist()
            } finally {
                app.close()
            }
        }
}
