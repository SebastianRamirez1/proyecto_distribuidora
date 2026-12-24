package com.distribuidora.huevos.infrastructure.persistence.entity;

import com.distribuidora.huevos.domain.enums.ConceptoHoja;
import com.distribuidora.huevos.domain.enums.TipoMovimientoMenuda;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "movimientos_menuda")
@Getter
@Setter
@NoArgsConstructor
public class MovimientoMenudaJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoMovimientoMenuda tipo;

    /** Renglón de la hoja donde se cuentan esas monedas (C, R o el tarro de monedas pequeñas). */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ConceptoHoja lugar;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal monto;

    @Column(length = 100)
    private String nota;

    @Column(name = "registrado_en", nullable = false)
    private LocalDateTime registradoEn;
}
