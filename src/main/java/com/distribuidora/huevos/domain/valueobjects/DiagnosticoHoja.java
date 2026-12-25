package com.distribuidora.huevos.domain.valueobjects;

import com.distribuidora.huevos.domain.entities.EntradaInventario;
import com.distribuidora.huevos.domain.entities.LiquidacionInventario;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Dice dónde buscar lo que no cuadra en la hoja: cruza lo sin explicar con lo registrado en el día
 * (huevo que entró, deuda a proveedores, conteo, gastos, pagos, menuda, banco) y devuelve hallazgos
 * con su efecto en el total y qué hacer. No corrige nada: solo señala.
 *
 * @param hallazgos del de mayor efecto al de menor
 */
public record DiagnosticoHoja(List<Hallazgo> hallazgos) {

    /** Qué se encontró. */
    public enum Tipo {
        /** Entró huevo y no se registró deuda nueva con proveedores. */
        HUEVO_SIN_DEUDA,
        /** Se registró deuda nueva pero no entró huevo a la bodega. */
        DEUDA_SIN_HUEVO,
        /** El huevo que entró no vale lo mismo que la deuda registrada. */
        PRECIO_HUEVO_NUEVO,
        /** El conteo del inventario no coincide con la app. */
        CONTEO,
        /** Lo sin explicar es igual a un registro del día: sobra o falta uno así. */
        COINCIDE_REGISTRO,
        /** Lo sin explicar se va si a un registro le sobra o le falta un cero. */
        CERO_DE_MAS,
        /** En la menuda sobra o falta lo mismo que no cuadra: monedas sin anotar o mal contadas. */
        MENUDA_NO_CUADRA,
        /** El banco del día terminó en negativo. */
        BANCO_NEGATIVO
    }

    /** Dónde se corrige. */
    public enum Donde {
        PROVEEDORES,
        /** Cargar huevo a la bodega (pantalla de inventario). */
        INVENTARIO,
        /** El conteo del día (liquidación del inventario). */
        CONTEO,
        GASTOS,
        RETIROS,
        /** Pagos en monedas y cambios de monedas por billetes. */
        MONEDAS,
        /** La menuda escrita en la hoja (C y R). */
        MENUDA,
        BANCO
    }

    /**
     * @param monto efecto en lo sin explicar (positivo: sobra en la hoja; negativo: falta)
     * @param mensaje qué se encontró
     * @param accion qué hacer
     */
    public record Hallazgo(Tipo tipo, Donde donde, Dinero monto, String mensaje, String accion) {}

    /**
     * Algo registrado en el día que mueve lo sin explicar si está mal. {@code signo}: +1 si al
     * registrarlo de más lo sin explicar sube (gastos, retiros, pagos desde el banco, menuda); −1 si
     * baja (deuda nueva a proveedores, pagos en monedas).
     */
    public record Registro(String descripcion, Dinero monto, int signo, Donde donde) {}

    /**
     * @param sinExplicar lo que cambió el total sin explicación; nulo si no hay hoja anterior
     * @param inventario liquidación del inventario del día; sin ella no hay precio para el huevo
     * @param entradas huevo cargado a la bodega en el día
     * @param cargos deuda nueva registrada hoy a proveedores, sumada
     * @param registros gastos, retiros, pagos desde el banco, deuda nueva, monedas y menuda del día
     * @param banco saldo final del banco del día; nulo si no se ha guardado
     * @param cambioMenuda lo que sobra (positivo) o falta en la menuda frente a la de la hoja anterior
     *     con el reguero de la ruta y las monedas anotadas hoy; nulo si no se sabe
     */
    public record Datos(
            Dinero sinExplicar,
            LiquidacionInventario inventario,
            List<EntradaInventario> entradas,
            Dinero cargos,
            List<Registro> registros,
            Dinero banco,
            Dinero cambioMenuda) {}

    private static final BigDecimal NUEVE_DECIMOS = new BigDecimal("0.9");
    private static final BigDecimal NUEVE = BigDecimal.valueOf(9);
    private static final BigDecimal UN_POR_CIENTO = new BigDecimal("0.01");
    private static final BigDecimal MARGEN_MINIMO = BigDecimal.valueOf(1_000);

    public DiagnosticoHoja {
        hallazgos = List.copyOf(hallazgos);
    }

    public static DiagnosticoHoja diagnosticar(Datos d) {
        List<Hallazgo> hallazgos = new ArrayList<>();
        huevoYDeuda(d, hallazgos);
        conteo(d.inventario(), hallazgos);
        if (d.sinExplicar() != null && CuadreHoja.descuadre(d.sinExplicar())) {
            coincidencias(d.sinExplicar().getValor(), d.registros(), hallazgos);
            menuda(d.sinExplicar(), d.cambioMenuda(), hallazgos);
        }
        if (d.banco() != null && d.banco().getValor().signum() < 0) {
            hallazgos.add(new Hallazgo(
                    Tipo.BANCO_NEGATIVO,
                    Donde.BANCO,
                    d.banco(),
                    "El banco del día terminó en " + pesos(d.banco().getValor()) + ".",
                    "Algún pago o retiro marcado «del banco» salió de otro dinero, o falta registrar dinero que"
                            + " entró al banco."));
        }
        hallazgos.sort(
                Comparator.comparing((Hallazgo h) -> h.monto().getValor().abs()).reversed());
        return new DiagnosticoHoja(hallazgos);
    }

    /** Huevo que entró contra deuda nueva registrada: debería ser el mismo carro. */
    private static void huevoYDeuda(Datos d, List<Hallazgo> hallazgos) {
        Map<TipoProducto, Integer> canastas = new EnumMap<>(TipoProducto.class);
        d.entradas().forEach(e -> canastas.merge(e.tipoProducto(), e.cantidad(), Integer::sum));
        int total = canastas.values().stream().mapToInt(Integer::intValue).sum();
        BigDecimal cargos = d.cargos().getValor();

        if (total == 0) {
            if (cargos.signum() > 0) {
                hallazgos.add(new Hallazgo(
                        Tipo.DEUDA_SIN_HUEVO,
                        Donde.INVENTARIO,
                        Dinero.cero().restar(d.cargos()),
                        "Hoy se registró deuda nueva con proveedores por " + pesos(cargos)
                                + ", pero no se cargó huevo a la bodega.",
                        "Si el huevo llegó, cárgalo en Inventario. Si no, revisa la fecha de la deuda en"
                                + " Proveedores."));
            }
            return;
        }
        String detalle = canastas.entrySet().stream()
                .map(e -> e.getKey() + " " + e.getValue())
                .collect(Collectors.joining(", "));
        if (d.inventario() == null) {
            return;
        }
        BigDecimal valor = canastas.entrySet().stream()
                .map(e -> d.inventario()
                        .linea(e.getKey())
                        .precioBase()
                        .getValor()
                        .multiply(BigDecimal.valueOf(e.getValue())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (cargos.signum() == 0) {
            hallazgos.add(new Hallazgo(
                    Tipo.HUEVO_SIN_DEUDA,
                    Donde.PROVEEDORES,
                    Dinero.de(valor),
                    "Entraron " + total + " canastas a la bodega (" + detalle
                            + ") y hoy no hay deuda nueva con proveedores. A precio de liquidación valen "
                            + pesos(valor) + ".",
                    "Si ese huevo se debe, regístralo en Proveedores → Deuda nueva por el valor de la factura."));
            return;
        }
        BigDecimal diferencia = valor.subtract(cargos);
        if (diferencia.abs().compareTo(CuadreHoja.TOLERANCIA.getValor()) > 0) {
            hallazgos.add(new Hallazgo(
                    Tipo.PRECIO_HUEVO_NUEVO,
                    Donde.PROVEEDORES,
                    Dinero.de(diferencia),
                    "El huevo que entró hoy (" + total + " canastas) vale " + pesos(valor)
                            + " a precio de liquidación y la deuda nueva registrada es " + pesos(cargos) + ".",
                    diferencia.signum() > 0
                            ? "Si la factura fue por más, corrige la deuda. Si está bien, la diferencia es lo"
                                    + " que gana la hoja con ese huevo."
                            : "Si la factura fue por menos, corrige la deuda. Si está bien, el huevo se compró"
                                    + " por encima del precio de liquidación."));
        }
    }

    private static void conteo(LiquidacionInventario inventario, List<Hallazgo> hallazgos) {
        if (inventario == null) {
            return;
        }
        inventario.getLineas().stream()
                .filter(l -> l.diferencia() != null && l.diferencia() != 0)
                .forEach(l -> {
                    double n = l.diferencia();
                    BigDecimal valor = l.precioBase().getValor().multiply(BigDecimal.valueOf(n));
                    hallazgos.add(new Hallazgo(
                            Tipo.CONTEO,
                            Donde.CONTEO,
                            Dinero.de(valor),
                            "En la bodega " + (n < 0 ? "faltan " : "sobran ") + canastas(Math.abs(n)) + " canastas "
                                    + l.tipo() + " frente a lo que dice la app.",
                            n < 0
                                    ? "Vuelve a contar " + l.tipo()
                                            + ". Si se dañó, anótalo en Huevo dañado. Si se vendió sin"
                                            + " registrar, regístralo en Ventas."
                                    : "Vuelve a contar " + l.tipo()
                                            + ". Si llegó huevo sin cargar, cárgalo en Inventario."));
                });
    }

    /**
     * En la menuda sobra o falta plata y, sin esa diferencia, la hoja cuadra: entraron o salieron
     * monedas sin anotar, o las anotadas no se contaron.
     */
    private static void menuda(Dinero sinExplicar, Dinero cambioMenuda, List<Hallazgo> hallazgos) {
        if (cambioMenuda == null
                || !CuadreHoja.descuadre(cambioMenuda)
                || CuadreHoja.descuadre(sinExplicar.restar(cambioMenuda))) {
            return;
        }
        BigDecimal cambio = cambioMenuda.getValor();
        boolean sobra = cambio.signum() > 0;
        hallazgos.add(new Hallazgo(
                Tipo.MENUDA_NO_CUADRA,
                Donde.MONEDAS,
                cambioMenuda,
                "En la menuda (C y R) hay " + pesos(cambio.abs()) + (sobra ? " más" : " menos")
                        + " de lo esperado: la de la hoja anterior, el reguero de la ruta y las monedas de hoy.",
                sobra
                        ? "Si te pagaron con monedas, anótalo en Monedas: se descuentan del efectivo del día."
                                + " Si no, vuelve a contar C y R."
                        : "Si cambiaste monedas por billetes, anótalo en Monedas. Si ya las anotaste, revisa que"
                                + " estén contadas en C o R."));
    }

    /** Registros del día que, repetidos, faltantes o con un cero de más, explicarían lo sin explicar. */
    private static void coincidencias(BigDecimal sinExplicar, List<Registro> registros, List<Hallazgo> hallazgos) {
        for (Registro r : registros) {
            BigDecimal m = r.monto().getValor();
            if (m.signum() <= 0) {
                continue;
            }
            BigDecimal signo = BigDecimal.valueOf(r.signo());
            String que = r.descripcion() + " de " + pesos(m);
            if (cerca(sinExplicar, m.multiply(signo))) {
                long iguales = registros.stream()
                        .filter(o -> o.descripcion().equals(r.descripcion())
                                && o.monto().equals(r.monto()))
                        .count();
                hallazgos.add(new Hallazgo(
                        Tipo.COINCIDE_REGISTRO,
                        r.donde(),
                        Dinero.de(m.multiply(signo)),
                        "Lo sin explicar es casi igual " + conA(que)
                                + (iguales > 1 ? ", que está registrado " + iguales + " veces." : "."),
                        iguales > 1
                                ? "Si se registró dos veces, anula uno."
                                : "Revisa si ese registro no pasó de verdad o tiene la fecha equivocada."));
            } else if (cerca(sinExplicar, m.multiply(signo).negate())) {
                hallazgos.add(new Hallazgo(
                        Tipo.COINCIDE_REGISTRO,
                        r.donde(),
                        Dinero.de(m.multiply(signo).negate()),
                        "Lo sin explicar es casi igual " + conA(que) + ", pero al revés.",
                        "Puede faltar otro registro igual a ese, o estar anotado como lo contrario."));
            } else if (cerca(sinExplicar, m.multiply(NUEVE_DECIMOS).multiply(signo))) {
                BigDecimal real = m.divide(BigDecimal.TEN, 0, RoundingMode.HALF_UP);
                hallazgos.add(new Hallazgo(
                        Tipo.CERO_DE_MAS,
                        r.donde(),
                        Dinero.de(m.multiply(NUEVE_DECIMOS).multiply(signo)),
                        "¿" + capitalizar(que) + " tiene un cero de más?",
                        "Si era " + pesos(real) + ", corrígelo y lo sin explicar casi desaparece."));
            } else if (cerca(sinExplicar, m.multiply(NUEVE).multiply(signo).negate())) {
                BigDecimal real = m.multiply(BigDecimal.TEN);
                hallazgos.add(new Hallazgo(
                        Tipo.CERO_DE_MAS,
                        r.donde(),
                        Dinero.de(m.multiply(NUEVE).multiply(signo).negate()),
                        "¿" + capitalizar(conA(que)) + " le falta un cero?",
                        "Si era " + pesos(real) + ", corrígelo y lo sin explicar casi desaparece."));
            }
        }
    }

    /**
     * {@code a} y {@code b} casi iguales: a un 1 % de {@code b}, entre $ 1.000 y la tolerancia de la
     * hoja. Así un gasto pequeño no «coincide» con cualquier descuadre.
     */
    private static boolean cerca(BigDecimal a, BigDecimal b) {
        BigDecimal margen = b.abs().multiply(UN_POR_CIENTO).max(MARGEN_MINIMO).min(CuadreHoja.TOLERANCIA.getValor());
        return a.subtract(b).abs().compareTo(margen) <= 0;
    }

    /** «al gasto», «a la menuda». */
    private static String conA(String que) {
        return que.startsWith("el ") ? "al " + que.substring(3) : "a " + que;
    }

    private static String capitalizar(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static String canastas(double n) {
        return n == Math.rint(n) ? String.valueOf((long) n) : String.valueOf(n).replace('.', ',');
    }

    /** «$ 1.234.567», con el signo delante si es negativo. */
    static String pesos(BigDecimal valor) {
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols();
        simbolos.setGroupingSeparator('.');
        simbolos.setDecimalSeparator(',');
        DecimalFormat formato = new DecimalFormat("#,##0", simbolos);
        String texto = "$ " + formato.format(valor.abs().setScale(0, RoundingMode.HALF_UP));
        return valor.signum() < 0 ? "−" + texto : texto;
    }
}
