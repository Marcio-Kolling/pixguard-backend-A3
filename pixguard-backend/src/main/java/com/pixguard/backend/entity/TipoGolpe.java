package com.pixguard.backend.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Collections;

import com.pixguard.backend.entity.enums.NivelPericulosidade;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "tipos_golpe")
public class TipoGolpe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 160)
    private String slug;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, length = 80)
    private String categoria;

    @Column(nullable = false, length = 300)
    private String resumo;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String descricao;

    @Column(nullable = false, length = 16)
    private String icon;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "nivel_periculosidade", length = 10)
    private NivelPericulosidade nivelPericulosidade;

    @Column(nullable = false, columnDefinition = "TINYINT(1)")
    private boolean ativo;

    @ElementCollection
    @CollectionTable(name = "tipo_golpe_sinais", joinColumns = @JoinColumn(name = "tipo_golpe_id"))
    @OrderBy("ordem ASC")
    @BatchSize(size = 50)
    private List<TextoOrdenado> sinais = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "tipo_golpe_orientacoes", joinColumns = @JoinColumn(name = "tipo_golpe_id"))
    @OrderBy("ordem ASC")
    @BatchSize(size = 50)
    private List<TextoOrdenado> recomendacoes = new ArrayList<>();

    @OneToMany(mappedBy = "tipoGolpe")
    @OrderBy("id ASC")
    @BatchSize(size = 50)
    private List<Ocorrencia> ocorrencias = new ArrayList<>();

    protected TipoGolpe() {
    }

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public String getNome() { return nome; }
    public String getCategoria() { return categoria; }
    public String getResumo() { return resumo; }
    public String getDescricao() { return descricao; }
    public String getIcon() { return icon; }
    public NivelPericulosidade getNivelPericulosidade() { return nivelPericulosidade; }
    public boolean isAtivo() { return ativo; }
    public List<TextoOrdenado> getSinais() { return sinais; }
    public List<TextoOrdenado> getRecomendacoes() { return recomendacoes; }
    public List<Ocorrencia> getOcorrencias() { return Collections.unmodifiableList(ocorrencias); }

    public static TipoGolpe novo() { return new TipoGolpe(); }

    public void atualizar(String slug, String nome, String categoria, String resumo, String descricao,
            String icon, NivelPericulosidade nivel, boolean ativo, List<String> sinais, List<String> recomendacoes) {
        this.slug = slug.trim();
        this.nome = nome.trim();
        this.categoria = categoria.trim();
        this.resumo = resumo.trim();
        this.descricao = descricao.trim();
        this.icon = icon;
        this.nivelPericulosidade = nivel;
        this.ativo = ativo;
        this.sinais.clear();
        this.recomendacoes.clear();
        for (int i = 0; i < sinais.size(); i++) this.sinais.add(new TextoOrdenado((short) (i + 1), sinais.get(i)));
        for (int i = 0; i < recomendacoes.size(); i++) this.recomendacoes.add(new TextoOrdenado((short) (i + 1), recomendacoes.get(i)));
    }

}
