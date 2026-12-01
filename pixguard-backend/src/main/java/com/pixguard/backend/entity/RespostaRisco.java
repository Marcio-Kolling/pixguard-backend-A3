package com.pixguard.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "respostas_risco", uniqueConstraints = @UniqueConstraint(
    name = "uq_resposta_analise_pergunta", columnNames = {"analise_id", "pergunta_id"}
))
public class RespostaRisco {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analise_id", nullable = false)
    private AnaliseRisco analise;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pergunta_id", nullable = false)
    private PerguntaRisco pergunta;

    @Column(nullable = false, columnDefinition = "TINYINT(1)")
    private boolean resposta;

    @Column(name = "pergunta_snapshot", nullable = false, length = 500)
    private String perguntaSnapshot;

    @Column(name = "peso_snapshot", nullable = false)
    private Short pesoSnapshot;

    @Column(name = "ordem_snapshot", nullable = false)
    private Short ordemSnapshot;

    @Column(name = "versao_pergunta", nullable = false)
    private Integer versaoPergunta;

    protected RespostaRisco() {
    }

    public Long getId() { return id; }
    public AnaliseRisco getAnalise() { return analise; }
    public PerguntaRisco getPergunta() { return pergunta; }
    public boolean isResposta() { return resposta; }
    public String getPerguntaSnapshot() { return perguntaSnapshot; }
    public Short getPesoSnapshot() { return pesoSnapshot; }
    public Short getOrdemSnapshot() { return ordemSnapshot; }
    public Integer getVersaoPergunta() { return versaoPergunta; }

    public static RespostaRisco nova(AnaliseRisco analise, PerguntaRisco pergunta, boolean valor) {
        RespostaRisco resposta = new RespostaRisco();
        resposta.analise = analise;
        resposta.pergunta = pergunta;
        resposta.resposta = valor;
        resposta.perguntaSnapshot = pergunta.getPergunta();
        resposta.pesoSnapshot = pergunta.getPeso();
        resposta.ordemSnapshot = pergunta.getOrdem();
        resposta.versaoPergunta = pergunta.getVersao();
        return resposta;
    }

    public void atualizarValor(boolean valor) { this.resposta = valor; }

}
