package com.distribuidora.huevos.infrastructure.persistence.entity;

import com.distribuidora.huevos.domain.enums.ConceptoHoja;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "hoja_liquidacion")
@Getter
@Setter
@NoArgsConstructor
public class HojaLiquidacionJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private LocalDate fecha;

    @Column(name = "guardada_en", nullable = false)
    private LocalDateTime guardadaEn;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "hoja_liquidacion_linea", joinColumns = @JoinColumn(name = "hoja_id"))
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "concepto", length = 40)
    @Column(name = "monto", nullable = false, precision = 14, scale = 2)
    private Map<ConceptoHoja, BigDecimal> montos = new EnumMap<>(ConceptoHoja.class);
}
