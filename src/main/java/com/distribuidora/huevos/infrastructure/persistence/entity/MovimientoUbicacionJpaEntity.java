package com.distribuidora.huevos.infrastructure.persistence.entity;

import com.distribuidora.huevos.domain.enums.TipoMovimientoUbicacion;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "movimientos_ubicacion")
@Getter
@Setter
@NoArgsConstructor
public class MovimientoUbicacionJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ubicacion_id", nullable = false)
    private Long ubicacionId;

    @Column(nullable = false)
    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoMovimientoUbicacion tipo;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_producto", nullable = false, length = 20)
    private TipoProducto tipoProducto;

    @Column(nullable = false)
    private int cantidad;

    @Column(name = "con_bodega", nullable = false)
    private boolean conBodega;

    @Column(length = 300)
    private String descripcion;

    @Column(name = "registrado_en", nullable = false)
    private LocalDateTime registradoEn;
}
