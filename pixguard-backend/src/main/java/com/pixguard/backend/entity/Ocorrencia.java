package com.pixguard.backend.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.pixguard.backend.entity.enums.StatusOcorrencia;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "ocorrencias")
public class Ocorrencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tipo_golpe_id", nullable = false)
    private TipoGolpe tipoGolpe;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String descricao;

    @Column(name = "valor_envolvido", nullable = false, precision = 15, scale = 2)
    private BigDecimal valorEnvolvido;

    @Column(name = "data_ocorrencia", nullable = false)
    private LocalDate dataOcorrencia;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16)
    private StatusOcorrencia status;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "data_registro", nullable = false, updatable = false, columnDefinition = "DATETIME(6)")
    private Instant dataRegistro;

    protected Ocorrencia() {
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public TipoGolpe getTipoGolpe() { return tipoGolpe; }
    public String getDescricao() { return descricao; }
    public BigDecimal getValorEnvolvido() { return valorEnvolvido; }
    public LocalDate getDataOcorrencia() { return dataOcorrencia; }
    public StatusOcorrencia getStatus() { return status; }
    public Instant getDataRegistro() { return dataRegistro; }

    public static Ocorrencia nova(Usuario usuario) {
        Ocorrencia ocorrencia = new Ocorrencia();
        ocorrencia.usuario = usuario;
        ocorrencia.dataRegistro = Instant.now();
        return ocorrencia;
    }

    public void atualizar(TipoGolpe tipo, String descricao, BigDecimal valor, LocalDate data, StatusOcorrencia status) {
        this.tipoGolpe = tipo;
        this.descricao = descricao.trim();
        this.valorEnvolvido = valor;
        this.dataOcorrencia = data;
        this.status = status;
    }

}
