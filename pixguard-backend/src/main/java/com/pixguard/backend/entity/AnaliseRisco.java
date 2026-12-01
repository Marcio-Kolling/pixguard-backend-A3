package com.pixguard.backend.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.pixguard.backend.entity.enums.ClassificacaoRisco;
import com.pixguard.backend.entity.enums.SituacaoAnalise;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "analises_risco")
public class AnaliseRisco {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 12)
    private SituacaoAnalise situacao;

    // Nullable nos rascunhos; o resultado final fica entre 0 e 100.
    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(columnDefinition = "TINYINT UNSIGNED")
    private Integer pontuacao;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 10)
    private ClassificacaoRisco classificacao;

    @Column(name = "peso_total", nullable = false)
    private Integer pesoTotal;

    @Column(name = "peso_obtido", nullable = false)
    private Integer pesoObtido;

    @Column(name = "versao_modelo", nullable = false, length = 40)
    private String versaoModelo;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "data_analise", nullable = false, columnDefinition = "DATETIME(6)")
    private Instant dataAnalise;

    @Version
    @Column(name = "versao_lock", nullable = false)
    private Long versaoLock;

    @OneToMany(mappedBy = "analise")
    @OrderBy("ordemSnapshot ASC, id ASC")
    @BatchSize(size = 50)
    private List<RespostaRisco> respostas = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "analise_risco_orientacoes", joinColumns = @JoinColumn(name = "analise_id"))
    @OrderBy("ordem ASC")
    @BatchSize(size = 50)
    private List<TextoOrdenado> orientacoes = new ArrayList<>();

    protected AnaliseRisco() {
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public SituacaoAnalise getSituacao() { return situacao; }
    public Integer getPontuacao() { return pontuacao; }
    public ClassificacaoRisco getClassificacao() { return classificacao; }
    public Integer getPesoTotal() { return pesoTotal; }
    public Integer getPesoObtido() { return pesoObtido; }
    public String getVersaoModelo() { return versaoModelo; }
    public Instant getDataAnalise() { return dataAnalise; }
    public Long getVersaoLock() { return versaoLock; }
    public List<RespostaRisco> getRespostas() { return Collections.unmodifiableList(respostas); }
    public List<TextoOrdenado> getOrientacoes() { return Collections.unmodifiableList(orientacoes); }

    public static AnaliseRisco rascunho(Usuario usuario) {
        AnaliseRisco analise = new AnaliseRisco();
        analise.usuario = usuario;
        analise.situacao = SituacaoAnalise.RASCUNHO;
        analise.pesoTotal = 0;
        analise.pesoObtido = 0;
        analise.versaoModelo = "DIDATICO_V1";
        analise.dataAnalise = Instant.now();
        return analise;
    }

    public void atualizarPesosRascunho(List<RespostaRisco> respostas) {
        if (situacao != SituacaoAnalise.RASCUNHO) throw new IllegalStateException("Análise finalizada.");
        this.pesoTotal = respostas.stream().mapToInt(RespostaRisco::getPesoSnapshot).sum();
        this.pesoObtido = respostas.stream().filter(RespostaRisco::isResposta).mapToInt(RespostaRisco::getPesoSnapshot).sum();
    }


    public void finalizar(int score, ClassificacaoRisco risco, List<String> textos) {
        if(situacao!=SituacaoAnalise.RASCUNHO) throw new IllegalStateException("Análise finalizada.");
        this.pontuacao=score;
        this.classificacao=risco;
        this.situacao=SituacaoAnalise.FINALIZADA;
        this.dataAnalise=Instant.now();
        this.orientacoes.clear();
        for(int i=0;i<textos.size();i++) this.orientacoes.add(new TextoOrdenado((short)(i+1),textos.get(i)));
    }

}
