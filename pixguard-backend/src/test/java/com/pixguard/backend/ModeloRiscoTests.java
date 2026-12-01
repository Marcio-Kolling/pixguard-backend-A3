package com.pixguard.backend;
import org.junit.jupiter.api.Test;
import com.pixguard.backend.service.ModeloRisco;
import com.pixguard.backend.service.ApiException;
import static org.assertj.core.api.Assertions.*;
class ModeloRiscoTests {
    @Test void thresholdsAndHalfUpRounding() {
        assertThat(ModeloRisco.calcular(200,59).pontuacao()).isEqualTo(30);
        assertThat(ModeloRisco.calcular(200,59).classificacao().name()).isEqualTo("MODERADO");
        assertThat(ModeloRisco.calcular(200,58).classificacao().name()).isEqualTo("BAIXO");
        assertThat(ModeloRisco.calcular(200,139).pontuacao()).isEqualTo(70);
        assertThat(ModeloRisco.calcular(200,139).classificacao().name()).isEqualTo("ALTO");
        assertThat(ModeloRisco.calcular(200,138).classificacao().name()).isEqualTo("MODERADO");
        assertThat(ModeloRisco.calcular(14,11).pontuacao()).isEqualTo(79);
    }
    @Test void invalidWeightsAreRejected() {
        assertThatThrownBy(()->ModeloRisco.calcular(0,0)).isInstanceOf(ApiException.class);
        assertThatThrownBy(()->ModeloRisco.calcular(3,4)).isInstanceOf(ApiException.class);
        assertThatThrownBy(()->ModeloRisco.calcular(3,-1)).isInstanceOf(ApiException.class);
    }
}
