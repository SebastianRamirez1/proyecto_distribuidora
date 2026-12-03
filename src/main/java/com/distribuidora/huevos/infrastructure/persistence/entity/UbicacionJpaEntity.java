package com.distribuidora.huevos.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "ubicaciones")
@Getter
@Setter
@NoArgsConstructor
public class UbicacionJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String nombre;

    @Column(nullable = false)
    private boolean activa;

    @Column(name = "stock_extra", nullable = false)
    private int stockExtra;

    @Column(name = "stock_aa", nullable = false)
    private int stockAA;

    @Column(name = "stock_a", nullable = false)
    private int stockA;

    @Column(name = "stock_b", nullable = false)
    private int stockB;
}
