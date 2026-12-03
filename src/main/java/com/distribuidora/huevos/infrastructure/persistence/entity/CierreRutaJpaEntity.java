package com.distribuidora.huevos.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "cierre_ruta")
@Getter
@Setter
@NoArgsConstructor
public class CierreRutaJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private LocalDate fecha;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal efectivo;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal transferencias;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal reguero;

    @Column(name = "guardado_en", nullable = false)
    private LocalDateTime guardadoEn;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "cierre_ruta_fiado", joinColumns = @JoinColumn(name = "cierre_id"))
    @OrderColumn(name = "orden")
    private List<Fiado> fiados = new ArrayList<>();

    @Embeddable
    @Getter
    @Setter
    @NoArgsConstructor
    public static class Fiado {

        @Column(name = "barrio_id", nullable = false)
        private Long barrioId;

        /** Nombre del barrio al guardar, para que el histórico no cambie si se renombra. */
        @Column(name = "barrio", nullable = false, length = 100)
        private String barrio;

        @Column(nullable = false, precision = 14, scale = 2)
        private BigDecimal total;
    }
}
