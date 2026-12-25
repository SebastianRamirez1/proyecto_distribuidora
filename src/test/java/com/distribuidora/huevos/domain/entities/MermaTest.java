package com.distribuidora.huevos.domain.entities;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.distribuidora.huevos.domain.enums.MotivoMerma;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.CantidadInvalidaException;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class MermaTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 24);

    private static Merma nueva(MotivoMerma motivo, TipoProducto tipo, int cantidad, String nota) {
        return Merma.nueva(HOY, tipo, new Cantidad(cantidad), motivo, null, nota);
    }

    @ParameterizedTest
    @EnumSource(MotivoMerma.class)
    void elHuevoDanadoSaleYSoloElQueReponeElProveedorEntra(MotivoMerma motivo) {
        Merma merma = nueva(motivo, TipoProducto.B, 2, null);
        assertThat(merma.canastas()).isEqualByComparingTo(motivo == MotivoMerma.REPUESTO ? "2" : "-2");
    }

    @Test
    void lasMediasCuentanMediaCanastaDeSuTipo() {
        Merma medias = nueva(MotivoMerma.ROTO, TipoProducto.EXTRA_MEDIA, 3, null);
        assertThat(medias.canastas()).isEqualByComparingTo("-1.5");
        assertThat(medias.tipoLiquidado()).isEqualTo(TipoProducto.EXTRA);
        assertThat(nueva(MotivoMerma.ROTO, TipoProducto.AA_MEDIA, 1, null).tipoLiquidado())
                .isEqualTo(TipoProducto.AA);
        assertThat(nueva(MotivoMerma.ROTO, TipoProducto.A, 1, null).tipoLiquidado())
                .isEqualTo(TipoProducto.A);
    }

    @Test
    void laNotaEsOpcionalYExigeTipoYMotivo() {
        assertThat(nueva(MotivoMerma.PODRIDO, TipoProducto.AA, 1, "  Llegó así ")
                        .nota())
                .isEqualTo("Llegó así");
        assertThat(nueva(MotivoMerma.PODRIDO, TipoProducto.AA, 1, " ").nota()).isNull();
        assertThatThrownBy(() -> nueva(null, TipoProducto.AA, 1, null)).isInstanceOf(CantidadInvalidaException.class);
        assertThatThrownBy(() -> nueva(MotivoMerma.ROTO, null, 1, null)).isInstanceOf(CantidadInvalidaException.class);
    }
}
