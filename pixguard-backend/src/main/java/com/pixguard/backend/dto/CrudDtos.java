package com.pixguard.backend.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import com.pixguard.backend.entity.enums.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.Page;

public final class CrudDtos {
    private CrudDtos() {}
    public record Cadastro(@NotBlank @Size(max=120) String nome,
        @NotBlank @Email @Size(max=254) String email, @NotBlank @Size(min=12,max=72) String senha) {}
    public record PerfilInput(@NotBlank @Size(max=120) String nome, @NotBlank @Email @Size(max=254) String email) {}
    public record ConfirmarSenha(@NotBlank @Size(max=72) String senha) {}
    public record UsuarioOutput(Long id, String nome, String email, Instant criadoEm, Perfil perfil, boolean ativo) {}
    public record TipoInput(
        @NotBlank @Size(max=160) @Pattern(regexp="[a-z0-9]+(?:-[a-z0-9]+)*") String slug,
        @NotBlank @Size(max=120) String nome, @NotBlank @Size(max=80) String categoria,
        @NotBlank @Size(max=300) String resumo, @NotBlank @Size(max=10000) String descricao,
        @NotNull @Pattern(regexp="phone|shopping|user|qr|gift|bank") String icon,
        NivelPericulosidade nivelPericulosidade, @NotNull Boolean ativo,
        @NotNull @Size(max=50) List<@NotBlank @Size(max=500) String> sinais,
        @NotNull @Size(max=50) List<@NotBlank @Size(max=500) String> recomendacoes) {}
    public record TipoOutput(Long id, String slug, String nome, String categoria, String resumo,
        String descricao, String icon, NivelPericulosidade nivelPericulosidade, boolean ativo,
        List<String> sinais, List<String> recomendacoes) {}
    public record OcorrenciaInput(@NotNull @Positive Long tipoGolpeId,
        @NotBlank @Size(min=10,max=10000) String descricao,
        @NotNull @DecimalMin("0.00") @Digits(integer=13,fraction=2) BigDecimal valor,
        @NotNull @PastOrPresent LocalDate data, @NotNull StatusOcorrencia status) {}
    public record OcorrenciaOutput(Long id, Long usuarioId, Long tipoGolpeId, String descricao,
        BigDecimal valor, LocalDate data, StatusOcorrencia status, Instant criadoEm) {}
    public record PerguntaInput(@NotBlank @Size(max=500) String texto,
        @NotNull @Min(1) @Max(32767) Integer peso, @NotNull @Min(1) @Max(32767) Integer ordem,
        @NotNull Boolean ativo) {}
    public record PerguntaOutput(Long id, String texto, short ordem, int versao) {}
    public record PerguntaAdminOutput(Long id, String texto, short peso, short ordem, int versao, boolean ativo) {}
    public record RespostaItem(@NotNull @Positive Long perguntaId, @NotNull Boolean valor) {}
    public record AnaliseInput(@NotNull @Size(max=100) List<@NotNull @Valid RespostaItem> respostas) {}
    public record AnaliseUpdate(@NotNull @PositiveOrZero Long versao,
        @NotNull @Size(max=100) List<@NotNull @Valid RespostaItem> respostas) {}
    public record RespostaInput(@NotNull @Positive Long analiseId, @NotNull @Positive Long perguntaId,
        @NotNull Boolean valor) {}
    public record RespostaUpdate(@NotNull Boolean valor) {}
    public record RespostaOutput(Long id, Long analiseId, Long perguntaId, boolean valor) {}
    public record AnaliseOutput(Long id, Long usuarioId, SituacaoAnalise situacao, Instant criadoEm,
        Long versao, Integer pontuacao, ClassificacaoRisco classificacao, int pesoTotal, int pesoObtido,
        String versaoModelo, List<RespostaOutput> respostas, List<String> orientacoes) {}
    public record Pagina<T>(List<T> content, long totalElements, int totalPages, int number, int size) {
        public static <T> Pagina<T> of(Page<T> page) {
            return new Pagina<>(page.getContent(),page.getTotalElements(),page.getTotalPages(),page.getNumber(),page.getSize());
        }
    }
}
