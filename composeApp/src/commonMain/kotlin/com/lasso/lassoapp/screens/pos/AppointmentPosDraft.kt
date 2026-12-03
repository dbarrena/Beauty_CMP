package com.lasso.lassoapp.screens.pos

import com.lasso.lassoapp.model.Client
import com.lasso.lassoapp.model.Service

data class AppointmentPosDraft(
    val client: Client?,
    val services: List<Service>,
)
