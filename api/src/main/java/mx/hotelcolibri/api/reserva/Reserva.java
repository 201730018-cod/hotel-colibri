package mx.hotelcolibri.api.reserva;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.*;
import mx.hotelcolibri.api.habitacion.Habitacion;
import mx.hotelcolibri.api.huesped.Huesped;

@Entity
@Table(name = "reservas")
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "huesped_id")
    private Huesped huesped;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "habitacion_id")
    private Habitacion habitacion;

    @Column(name = "fecha_entrada", nullable = false)
    private LocalDate fechaEntrada;

    @Column(name = "fecha_salida", nullable = false)
    private LocalDate fechaSalida;

    @Column(name = "num_huespedes", nullable = false)
    private Integer numHuespedes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EstadoReserva estado = EstadoReserva.PENDIENTE;

    /** Total en MXN calculado por el servidor: noches × precio por noche. */
    @Column(name = "total_mxn", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalMxn;

    // ---- Datos del pago y la factura (se llenan al pagar / facturar) ----
    @Column(name = "folio_pago", length = 20)
    private String folioPago;

    @Column(name = "moneda_pago", length = 3)
    private String monedaPago;

    @Column(name = "monto_pagado", precision = 12, scale = 2)
    private BigDecimal montoPagado;

    /** Estado del pago en el servicio de pagos: APROBADO o REEMBOLSADO. */
    @Column(name = "estado_pago", length = 12)
    private String estadoPago;

    @Column(name = "folio_factura", length = 20)
    private String folioFactura;

    protected Reserva() {
    }

    public Reserva(Huesped huesped, Habitacion habitacion, LocalDate fechaEntrada, LocalDate fechaSalida,
                   Integer numHuespedes, BigDecimal totalMxn) {
        this.huesped = huesped;
        this.habitacion = habitacion;
        this.fechaEntrada = fechaEntrada;
        this.fechaSalida = fechaSalida;
        this.numHuespedes = numHuespedes;
        this.totalMxn = totalMxn;
        this.estado = EstadoReserva.PENDIENTE;
    }

    /** Identificador público, ej. RES-15 (también es la referencia de pago). */
    public String getCodigo() {
        return "RES-" + id;
    }

    public Long getId() { return id; }
    public Huesped getHuesped() { return huesped; }
    public Habitacion getHabitacion() { return habitacion; }
    public LocalDate getFechaEntrada() { return fechaEntrada; }
    public LocalDate getFechaSalida() { return fechaSalida; }
    public Integer getNumHuespedes() { return numHuespedes; }
    public EstadoReserva getEstado() { return estado; }
    public void setEstado(EstadoReserva estado) { this.estado = estado; }
    public BigDecimal getTotalMxn() { return totalMxn; }
    public String getFolioPago() { return folioPago; }
    public void setFolioPago(String folioPago) { this.folioPago = folioPago; }
    public String getMonedaPago() { return monedaPago; }
    public void setMonedaPago(String monedaPago) { this.monedaPago = monedaPago; }
    public BigDecimal getMontoPagado() { return montoPagado; }
    public void setMontoPagado(BigDecimal montoPagado) { this.montoPagado = montoPagado; }
    public String getEstadoPago() { return estadoPago; }
    public void setEstadoPago(String estadoPago) { this.estadoPago = estadoPago; }
    public String getFolioFactura() { return folioFactura; }
    public void setFolioFactura(String folioFactura) { this.folioFactura = folioFactura; }
}
