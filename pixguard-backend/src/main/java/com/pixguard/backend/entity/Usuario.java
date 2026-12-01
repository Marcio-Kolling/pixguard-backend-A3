package com.pixguard.backend.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.pixguard.backend.entity.enums.Perfil;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @JsonIgnore
    @Column(name = "senha_hash", length = 255)
    private String senhaHash;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "data_cadastro", nullable = false, updatable = false, columnDefinition = "DATETIME(6)")
    private Instant dataCadastro;

    @Column(nullable = false, columnDefinition = "TINYINT(1)")
    private boolean ativo;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private Perfil perfil;

    @OneToMany(mappedBy = "usuario")
    @OrderBy("id ASC")
    @BatchSize(size = 50)
    private List<Ocorrencia> ocorrencias = new ArrayList<>();

    @OneToMany(mappedBy = "usuario")
    @OrderBy("id ASC")
    @BatchSize(size = 50)
    private List<AnaliseRisco> analises = new ArrayList<>();

    protected Usuario() {
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getSenhaHash() { return senhaHash; }
    public Instant getDataCadastro() { return dataCadastro; }
    public boolean isAtivo() { return ativo; }
    public Perfil getPerfil() { return perfil; }
    public List<Ocorrencia> getOcorrencias() { return Collections.unmodifiableList(ocorrencias); }
    public List<AnaliseRisco> getAnalises() { return Collections.unmodifiableList(analises); }

    public static Usuario cadastrar(String nome, String email, String hash) {
        Usuario usuario = new Usuario();
        usuario.atualizar(nome, email);
        usuario.senhaHash = hash;
        usuario.perfil = Perfil.USUARIO;
        usuario.ativo = true;
        usuario.dataCadastro = Instant.now();
        return usuario;
    }

    public void atualizar(String nome, String email) {
        this.nome = nome.trim();
        this.email = email.trim().toLowerCase(java.util.Locale.ROOT);
    }

}
