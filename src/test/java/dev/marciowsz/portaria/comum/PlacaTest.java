package dev.marciowsz.portaria.comum;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PlacaTest {

    @Test
    void normalizaEspacosHifenEMinusculas() {
        assertThat(Placa.normalizar(" abc-1d23 ")).isEqualTo("ABC1D23");
        assertThat(Placa.normalizar(null)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ABC1234", "ABC1D23", "OIX3C12", "UJV4A14"})
    void aceitaPadraoAntigoEMercosul(String placa) {
        assertThat(Placa.valida(placa)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "ABC123", "ABC12345", "AB1C234", "ABCD123", "ABC1DD3"})
    void recusaForaDoPadrao(String placa) {
        assertThat(Placa.valida(placa)).isFalse();
    }
}
