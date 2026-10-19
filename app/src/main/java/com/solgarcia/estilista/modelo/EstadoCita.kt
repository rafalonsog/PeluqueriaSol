package com.solgarcia.estilista.modelo

/** Estados por los que pasa una cita, según lo acordado en el plan. */
enum class EstadoCita(val etiqueta: String) {
    PENDIENTE_REALIZAR("Pendiente"),
    PENDIENTE_PAGO("Sin pagar"),
    PAGADO("Pagado"),
    CANCELADO("Cancelado");

    /** Un estado final ya no requiere ninguna acción al cerrar el día. */
    val esFinal: Boolean
        get() = this == PAGADO || this == CANCELADO
}

/** Formas de cobro admitidas. */
enum class MetodoPago(val etiqueta: String) {
    EFECTIVO("Efectivo"),
    TARJETA("Tarjeta"),
    BIZUM("Bizum")
}
