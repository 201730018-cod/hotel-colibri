package mx.hotelcolibri.api.semantica;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import mx.hotelcolibri.api.habitacion.Habitacion;
import mx.hotelcolibri.api.huesped.Huesped;
import mx.hotelcolibri.api.reserva.Reserva;

/**
 * Convierte las entidades del hotel a JSON-LD con el vocabulario de schema.org (sección 6.6).
 * Las propiedades que no existen en schema.org (estadoHotel, tipoHabitacion, activa, ...)
 * son propiedades propias y están documentadas en el glosario de datos.
 */
public final class JsonLd {

    public static final String CONTEXTO = "https://schema.org";
    public static final String MXN = "MXN";

    private JsonLd() {
    }

    // ---------------- Habitación -> HotelRoom ----------------
    public static Map<String, Object> habitacion(Habitacion h) {
        Map<String, Object> m = raiz("HotelRoom");
        m.putAll(habitacionCuerpo(h));
        return m;
    }

    private static Map<String, Object> habitacionCuerpo(Habitacion h) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("identifier", h.getNumero());
        m.put("name", "Habitación " + h.getNumero() + " · " + h.getTipo());
        Map<String, Object> ocupacion = new LinkedHashMap<>();
        ocupacion.put("@type", "QuantitativeValue");
        ocupacion.put("maxValue", h.getCapacidad());
        m.put("occupancy", ocupacion);
        Map<String, Object> oferta = new LinkedHashMap<>();
        oferta.put("@type", "Offer");
        oferta.put("price", h.getPrecioPorNoche());
        oferta.put("priceCurrency", MXN);
        m.put("offers", oferta);
        m.put("tipoHabitacion", h.getTipo().name());   // propiedad propia
        m.put("activa", h.isActiva());                // propiedad propia
        return m;
    }

    // ---------------- Huésped -> Person ----------------
    public static Map<String, Object> huesped(Huesped p) {
        Map<String, Object> m = raiz("Person");
        m.putAll(huespedCuerpo(p));
        return m;
    }

    private static Map<String, Object> huespedCuerpo(Huesped p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("identifier", String.valueOf(p.getId()));
        m.put("name", p.getNombre());
        m.put("email", p.getEmail());
        if (p.getTelefono() != null) {
            m.put("telephone", p.getTelefono());
        }
        return m;
    }

    // ---------------- Reserva -> LodgingReservation ----------------
    public static Map<String, Object> reserva(Reserva r) {
        Map<String, Object> m = raiz("LodgingReservation");
        m.put("reservationId", r.getCodigo());
        m.put("reservationStatus", r.getEstado().getSchemaOrg());
        m.put("checkinTime", r.getFechaEntrada().toString());
        m.put("checkoutTime", r.getFechaSalida().toString());
        m.put("numAdults", r.getNumHuespedes());

        Map<String, Object> persona = new LinkedHashMap<>();
        persona.put("@type", "Person");
        persona.putAll(huespedCuerpo(r.getHuesped()));
        m.put("underName", persona);

        Map<String, Object> cuarto = new LinkedHashMap<>();
        cuarto.put("@type", "HotelRoom");
        cuarto.put("identifier", r.getHabitacion().getNumero());
        cuarto.put("name", "Habitación " + r.getHabitacion().getNumero() + " · " + r.getHabitacion().getTipo());
        m.put("reservationFor", cuarto);

        m.put("totalPrice", r.getTotalMxn());
        m.put("priceCurrency", MXN);
        m.put("estadoHotel", r.getEstado().name());   // propiedad propia

        // Propiedades propias del pago y la factura (solo si existen)
        if (r.getFolioPago() != null) {
            Map<String, Object> pago = new LinkedHashMap<>();
            pago.put("folioPago", r.getFolioPago());
            pago.put("monedaPago", r.getMonedaPago());
            pago.put("montoPagado", r.getMontoPagado());
            pago.put("estadoPago", r.getEstadoPago());
            m.put("pago", pago);
        }
        if (r.getFolioFactura() != null) {
            m.put("folioFactura", r.getFolioFactura());
        }
        return m;
    }

    // ---------------- Cotización -> PriceSpecification ----------------
    public static Map<String, Object> cotizacion(Reserva r, BigDecimal precio, String moneda) {
        Map<String, Object> m = raiz("PriceSpecification");
        m.put("price", precio);
        m.put("priceCurrency", moneda);
        m.put("reservationId", r.getCodigo());               // a qué reserva corresponde
        Map<String, Object> original = new LinkedHashMap<>();
        original.put("@type", "PriceSpecification");
        original.put("price", r.getTotalMxn());
        original.put("priceCurrency", MXN);
        m.put("precioOriginal", original);                   // propiedad propia
        return m;
    }

    private static Map<String, Object> raiz(String tipo) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("@context", CONTEXTO);
        m.put("@type", tipo);
        return m;
    }
}
