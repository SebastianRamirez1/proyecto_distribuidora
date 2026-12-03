package com.distribuidora.huevos.infrastructure.persistence.entity;

import com.distribuidora.huevos.domain.enums.ConceptoBanco;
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
@Table(name = "banco_dia")
@Getter
@Setter
@NoArgsConstructor
public class BancoDiaJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private LocalDate fecha;

    @Column(name = "saldo_anterior", nullable = false, precision = 14, scale = 2)
    private BigDecimal saldoAnterior;

    @Column(name = "guardado_en", nullable = false)
    private LocalDateTime guardadoEn;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "banco_dia_linea", joinColumns = @JoinColumn(name = "banco_id"))
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "concepto", length = 40)
    @Column(name = "monto", nullable = false, precision = 14, scale = 2)
    private Map<ConceptoBanco, BigDecimal> montos = new EnumMap<>(ConceptoBanco.class);
}
