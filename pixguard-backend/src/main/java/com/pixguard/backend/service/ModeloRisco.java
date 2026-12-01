package com.pixguard.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import com.pixguard.backend.entity.enums.ClassificacaoRisco;

public final class ModeloRisco {
    public static final String VERSAO = "DIDATICO_V1";
    private ModeloRisco() {}
    public record Resultado(int pontuacao, ClassificacaoRisco classificacao, List<String> orientacoes) {}
    public static Resultado calcular(int total, int obtido) {
        if(total<=0 || obtido<0 || obtido>total) throw ApiException.invalid("Pesos inválidos para cálculo.");
        int score=BigDecimal.valueOf(obtido).multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(total),0,RoundingMode.HALF_UP).intValueExact();
        ClassificacaoRisco risco=score<30?ClassificacaoRisco.BAIXO:score<70?ClassificacaoRisco.MODERADO:ClassificacaoRisco.ALTO;
        List<String> orientacoes=switch(risco) {
            case BAIXO -> List.of("Continue conferindo a identidade do contato e o destinatário antes de pagar.",
                "Risco baixo não é garantia de segurança.");
            case MODERADO -> List.of("Há sinais que precisam ser verificados antes de continuar.",
                "Confirme o pedido por um canal conhecido e não ceda à pressão.");
            case ALTO -> List.of("Não realize a transferência antes de confirmar a identidade do contato.",
                "Entre em contato por um canal oficial.",
                "Se já transferiu, avise seu banco e preserve as evidências.");
        };
        return new Resultado(score,risco,orientacoes);
    }
}
