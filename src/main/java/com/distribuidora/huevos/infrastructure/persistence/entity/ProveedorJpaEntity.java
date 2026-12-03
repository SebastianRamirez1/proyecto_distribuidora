package com.distribuidora.huevos.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "proveedores")
@Getter
@Setter
@NoArgsConstructor
public class ProveedorJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String nombre;

    @Column(length = 300)
    private String notas;

    @Column(nullable = false)
    private boolean activo;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal saldo;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;
}
