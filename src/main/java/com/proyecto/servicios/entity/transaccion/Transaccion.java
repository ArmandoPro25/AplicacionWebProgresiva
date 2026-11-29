package com.proyecto.servicios.entity.transaccion;

import com.proyecto.servicios.entity.cuenta.Cuenta;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transacciones")
@Getter
@Setter
public class Transaccion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuenta_id", nullable = false)
    private Cuenta cuenta;

    @Column(name = "clave_idempotencia", nullable = false, length = 64)
    private String claveIdempotencia;

    @Column(name = "upc", nullable = false, length = 32)
    private String upc;

    @Column(name = "id_servicio", nullable = false)
    private Integer idServicio;

    @Column(name = "id_producto", nullable = false)
    private Integer idProducto;

    @Column(name = "telefono", nullable = false, length = 20)
    private String telefono;

    @Column(name = "referencia", length = 100)
    private String referencia;

    @Column(name = "servicio_nombre", length = 256)
    private String servicioNombre;

    @Column(name = "producto_nombre", length = 256)
    private String productoNombre;

    @Column(name = "monto", nullable = false, precision = 14, scale = 2)
    private BigDecimal monto;

    @Column(name = "hora_local", nullable = false, length = 14, columnDefinition = "char(14)")
    private String horaLocal;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoTransaccion estado;

    @Column(name = "codigo_respuesta", length = 4)
    private String codigoRespuesta;

    @Column(name = "num_autorizacion", length = 60)
    private String numAutorizacion;

    @Column(name = "id_tx_proveedor")
    private Long idTxProveedor;

    @Column(name = "intentos_conciliacion", nullable = false)
    private Short intentosConciliacion = 0;

    @Column(name = "fecha_envio")
    private LocalDateTime fechaEnvio;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    @PrePersist
    void onCreate() {
        fechaCreacion = LocalDateTime.now();
        fechaActualizacion = LocalDateTime.now();
    }

    @PreUpdate
    void onUpdate() {
        fechaActualizacion = LocalDateTime.now();
    }
}