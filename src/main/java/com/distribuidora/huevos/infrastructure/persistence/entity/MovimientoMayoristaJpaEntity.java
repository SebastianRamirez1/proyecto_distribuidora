package com.distribuidora.huevos.infrastructure.persistence.entity;

import com.distribuidora.huevos.domain.enums.TipoMovimientoMayorista;
import com.distribuidora.huevos.domain.enums.TipoPago;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "movimientos_mayorista")
@Getter
@Setter
@NoArgsConstructor
public class MovimientoMayoristaJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mayorista_id", nullable = false)
    private Long mayoristaId;

    @Column(nullable = false)
    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoMovimientoMayorista tipo;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_producto", length = 20)
    private TipoProducto tipoProducto;

    private Integer cantidad;

    @Column(name = "precio_unitario", precision = 12, scale = 2)
    private BigDecimal precioUnitario;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal monto;

    @Enumerated(EnumType.STRING)
    @Column(name = "medio_pago", length = 20)
    private TipoPago medioPago;

    @Column(length = 300)
    private String descripcion;

    /** Ventas: ubicación de la que sale el huevo; null = bodega principal. */
    @Column(name = "ubicacion_id")
    private Long ubicacionId;

    @Column(name = "registrado_en", nullable = false)
    private LocalDateTime registradoEn;
}
