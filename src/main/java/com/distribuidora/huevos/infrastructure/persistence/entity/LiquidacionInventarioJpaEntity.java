package com.distribuidora.huevos.infrastructure.persistence.entity;

import com.distribuidora.huevos.domain.enums.TipoProducto;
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
@Table(name = "liquidacion_inventario")
@Getter
@Setter
@NoArgsConstructor
public class LiquidacionInventarioJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private LocalDate fecha;

    @Column(name = "guardada_en", nullable = false)
    private LocalDateTime guardadaEn;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "liquidacion_inventario_linea", joinColumns = @JoinColumn(name = "liquidacion_id"))
    private List<Linea> lineas = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "liquidacion_inventario_excepcion", joinColumns = @JoinColumn(name = "liquidacion_id"))
    @OrderColumn(name = "orden")
    private List<Excepcion> excepciones = new ArrayList<>();

    @Embeddable
    @Getter
    @Setter
    @NoArgsConstructor
    public static class Linea {

        @Enumerated(EnumType.STRING)
        @Column(name = "tipo_producto", nullable = false, length = 20)
        private TipoProducto tipoProducto;

        @Column(nullable = false)
        private double sistema;

        private Double contado;

        @Column(nullable = false)
        private int ubicaciones;

        @Column(name = "precio_base", nullable = false, precision = 12, scale = 2)
        private BigDecimal precioBase;
    }

    @Embeddable
    @Getter
    @Setter
    @NoArgsConstructor
    public static class Excepcion {

        @Enumerated(EnumType.STRING)
        @Column(name = "tipo_producto", nullable = false, length = 20)
        private TipoProducto tipoProducto;

        @Column(nullable = false)
        private double cantidad;

        @Column(nullable = false, precision = 12, scale = 2)
        private BigDecimal precio;
    }
}
