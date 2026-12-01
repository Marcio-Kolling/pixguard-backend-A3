package com.pixguard.backend.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "perguntas_risco")
public class PerguntaRisco {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String pergunta;

    @Column(nullable = false)
    private Short peso;

    @Column(nullable = false)
    private Short ordem;

    // Versão do conteúdo do catálogo; não é a versão técnica de concorrência da análise.
    @Column(nullable = false)
    private Integer versao;

    @Column(nullable = false, columnDefinition = "TINYINT(1)")
    private boolean ativo;

    @OneToMany(mappedBy = "pergunta")
    @OrderBy("id ASC")
    @BatchSize(size = 50)
    private List<RespostaRisco> respostas = new ArrayList<>();

    protected PerguntaRisco() {
    }

    public Long getId() { return id; }
    public String getPergunta() { return pergunta; }
    public Short getPeso() { return peso; }
    public Short getOrdem() { return ordem; }
    public Integer getVersao() { return versao; }
    public boolean isAtivo() { return ativo; }
    public List<RespostaRisco> getRespostas() { return Collections.unmodifiableList(respostas); }

    public static PerguntaRisco nova() {
        PerguntaRisco pergunta = new PerguntaRisco();
        pergunta.versao = 0;
        return pergunta;
    }

    public void atualizar(String texto, short peso, short ordem, boolean ativo) {
        this.pergunta = texto.trim();
        this.peso = peso;
        this.ordem = ordem;
        this.ativo = ativo;
        this.versao = Math.addExact(this.versao, 1);
    }

}
