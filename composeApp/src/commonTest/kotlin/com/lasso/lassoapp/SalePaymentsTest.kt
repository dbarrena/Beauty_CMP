package com.lasso.lassoapp

import com.lasso.lassoapp.model.*
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlinx.serialization.json.Json
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class SalePaymentsTest {
    private fun sale(paid: Int = 40) = SaleApiResponse(
        id = 1048, total = "$100.00", discountAmount = "$10.00", partnerId = 7,
        clientId = 4, clientName = "Mariana", createdAt = 100, updatedAt = null,
        saleDetails = emptyList(),
        payments = listOf(PaymentApiResponse(id = 10, total = "$$paid.00", paymentType = "cash", cashClosureId = 3)),
        netTotal = "$90.00", paidTotal = "$$paid.00", balanceDue = "$${90 - paid}.00", isPaid = paid == 90,
    )

    private class Repository(var sale: SaleApiResponse) : SalePaymentsRepository {
        var loadCount = 0
        var calls = 0
        var submitted: List<Payment>? = null
        var failAfterCommit = false
        var gate: CompletableDeferred<Unit>? = null
        override suspend fun load(id: Int): SaleApiResponse {
            assertEquals(sale.id, id)
            loadCount++
            return sale
        }
        override suspend fun add(id: Int, payments: List<Payment>): SaleApiResponse {
            assertEquals(sale.id, id)
            calls++
            submitted = payments
            gate?.await()
            val added = payments.sumOf { it.total }
            val paid = sale.paidAmount + added
            sale = sale.copy(paidTotal = "$$paid", balanceDue = "$${sale.pendingAmount - added}",
                payments = sale.payments + payments.map { PaymentApiResponse(total = "$${it.total}", paymentType = it.paymentType) })
            if (failAfterCommit) error("Connection lost")
            return sale
        }
    }

    @Test fun partialPaymentAppendsOnlyNewPaymentsAndProtectsInFlightSubmission() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = Repository(sale()).apply { gate = CompletableDeferred() }
            val model = SalePaymentsViewModel(repository)
            model.load(1048)
            runCurrent()
            model.selectMethod(CheckoutPaymentMethod.Cash)
            val payment = listOf(CheckoutPayment(CheckoutPaymentMethod.Cash, 20.0))
            model.submit(payment)
            model.submit(payment)
            model.load(1048)
            model.back()
            runCurrent()
            assertTrue(model.state.value.isSubmitting)
            assertEquals(1, repository.calls)
            assertEquals(1, repository.loadCount)
            assertEquals(listOf(Payment(20.0, "cash")), repository.submitted)
            repository.gate!!.complete(Unit)
            runCurrent()
            assertIs<CheckoutStep.Success>(model.state.value.step)
            assertEquals(30.0, model.state.value.sale!!.pendingAmount)
            assertEquals(10, model.state.value.sale!!.payments.first().id)
            assertEquals(3, model.state.value.sale!!.payments.first().cashClosureId)
        } finally { Dispatchers.resetMain() }
    }

    @Test fun emptyZeroAndOverpaymentsDoNotCallEndpoint() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = Repository(sale())
            val model = SalePaymentsViewModel(repository)
            model.load(1048)
            runCurrent()
            for (amount in listOf(0.0, -1.0, 50.01, Double.NaN, Double.POSITIVE_INFINITY)) {
                model.submit(listOf(CheckoutPayment(CheckoutPaymentMethod.Cash, amount)))
            }
            model.submit(emptyList())
            model.submit(listOf(CheckoutPayment(CheckoutPaymentMethod.Cash, 30.0), CheckoutPayment(CheckoutPaymentMethod.Card, 30.0)))
            runCurrent()
            assertEquals(0, repository.calls)
        } finally { Dispatchers.resetMain() }
    }

    @Test fun ambiguousFailureReloadsBalanceBeforeAllowingAnotherPayment() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = Repository(sale()).apply { failAfterCommit = true }
            val model = SalePaymentsViewModel(repository)
            model.load(1048)
            runCurrent()
            model.submit(listOf(CheckoutPayment(CheckoutPaymentMethod.Cash, 50.0)))
            runCurrent()
            assertFalse(model.state.value.isSubmitting)
            assertEquals(2, repository.loadCount)
            assertEquals(0.0, model.state.value.sale!!.pendingAmount)
            assertIs<CheckoutStep.MethodPicker>(model.state.value.step)
            assertTrue(model.state.value.draftPayments.isEmpty())
            assertNotNull(model.state.value.error)
            model.submit(listOf(CheckoutPayment(CheckoutPaymentMethod.Cash, 50.0)))
            runCurrent()
            assertEquals(1, repository.calls)
        } finally { Dispatchers.resetMain() }
    }

    @Test fun settlementRemovesOnlyThePaidSaleFromAnAppointment() {
        val appointment = CalendarAppointment(1, startsAt = 100, endsAt = 200,
            pendingSales = listOf(sale(), sale().copy(id = 2000)))
        assertEquals(30.0, appointment.withUpdatedSale(sale(60)).pendingSales.first().pendingAmount)
        assertEquals(listOf(2000), appointment.withUpdatedSale(sale(90)).pendingSales.map { it.id })
        assertEquals(2, appointment.pendingSales.size)
    }

    @Test fun calendarDecodesPendingSalesAndSupportsOlderResponses() {
        val json = Json { ignoreUnknownKeys = true }
        val encoded = json.encodeToString(CalendarAppointment.serializer(),
            CalendarAppointment(1, startsAt = 100, endsAt = 200, pendingSales = listOf(sale())))
        assertEquals(50.0, json.decodeFromString(CalendarAppointment.serializer(), encoded).pendingSales.single().pendingAmount)
        assertTrue(json.decodeFromString(CalendarAppointment.serializer(), """{"id":1,"startsAt":100,"endsAt":200}""").pendingSales.isEmpty())
    }

    @Test fun normalPosAllowsPartialAndUnpaidSalesButRejectsOverpayment() {
        val fields = PaymentFields(CheckoutPaymentMethod.Multiple, 90.0, emptyList())
        assertTrue(fields.canSubmit)
        assertTrue(fields.payments.isEmpty())
        fields[CheckoutPaymentMethod.Cash] = "20.00"
        assertTrue(fields.canSubmit)
        assertEquals(70.0, fields.remaining)
        fields[CheckoutPaymentMethod.Card] = "70.01"
        assertFalse(fields.canSubmit)
        fields[CheckoutPaymentMethod.Card] = "70.00"
        assertTrue(fields.canSubmit)
        fields[CheckoutPaymentMethod.Card] = "0"
        assertEquals(listOf(CheckoutPayment(CheckoutPaymentMethod.Cash, 20.0)), fields.payments)
    }
}
