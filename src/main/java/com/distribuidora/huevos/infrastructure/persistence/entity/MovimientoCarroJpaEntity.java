package com.distribuidora.huevos.infrastructure.persistence.entity;

import com.distribuidora.huevos.domain.enums.TipoMovimientoCarro;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "movimientos_carro")
@Getter
@Setter
@NoArgsConstructor
public class MovimientoCarroJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoMovimientoCarro tipo;

    /** De dónde sale o a dónde vuelve el huevo; null = bodega principal. */
    @Column(name = "ubicacion_id")
    private Long ubicacionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_producto", nullable = false, length = 20)
    private TipoProducto tipoProducto;

    @Column(nullable = false)
    private int cantidad;

    /** Se queda en el carro para la ruta del día siguiente. */
    @Column(name = "para_siguiente", nullable = false)
    private boolean paraSiguiente;

    @Column(name = "registrado_en", nullable = false)
    private LocalDateTime registradoEn;
}
