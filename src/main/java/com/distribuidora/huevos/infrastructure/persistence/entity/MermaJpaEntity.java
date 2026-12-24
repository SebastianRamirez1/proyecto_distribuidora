package com.distribuidora.huevos.infrastructure.persistence.entity;

import com.distribuidora.huevos.domain.enums.MotivoMerma;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "mermas")
@Getter
@Setter
@NoArgsConstructor
public class MermaJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MotivoMerma motivo;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_producto", nullable = false, length = 20)
    private TipoProducto tipoProducto;

    @Column(nullable = false)
    private int cantidad;

    /** De dónde sale o a dónde entra el huevo; null = bodega principal. */
    @Column(name = "ubicacion_id")
    private Long ubicacionId;

    @Column(length = 100)
    private String nota;

    @Column(name = "registrada_en", nullable = false)
    private LocalDateTime registradaEn;
}
