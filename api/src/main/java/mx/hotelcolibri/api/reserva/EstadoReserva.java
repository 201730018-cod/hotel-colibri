package mx.hotelcolibri.api.reserva;

/**
 * Ciclo de vida de una reserva (sección 6.3) y su equivalente en schema.org
 * (ReservationStatusType).
 */
public enum EstadoReserva {
    PENDIENTE("https://schema.org/ReservationPending"),
    CONFIRMADA("https://schema.org/ReservationConfirmed"),
    EN_CURSO("https://schema.org/ReservationConfirmed"),
    FINALIZADA("https://schema.org/ReservationConfirmed"),
    CANCELADA("https://schema.org/ReservationCancelled");

    private final String schemaOrg;

    EstadoReserva(String schemaOrg) {
        this.schemaOrg = schemaOrg;
    }

    public String getSchemaOrg() {
        return schemaOrg;
    }
}
