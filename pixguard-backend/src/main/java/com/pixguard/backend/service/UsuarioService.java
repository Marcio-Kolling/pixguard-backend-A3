package com.pixguard.backend.service;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import com.pixguard.backend.dto.CrudDtos.*;
import com.pixguard.backend.entity.Usuario;
import com.pixguard.backend.repository.*;
import com.pixguard.backend.security.CurrentUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@Transactional(readOnly=true)
public class UsuarioService {
    private final UsuarioRepository users;
    private final OcorrenciaRepository ocorrencias;
    private final AnaliseRiscoRepository analises;
    private final CurrentUser current;
    private final PasswordEncoder encoder;
    public UsuarioService(UsuarioRepository users, OcorrenciaRepository ocorrencias, AnaliseRiscoRepository analises,
            CurrentUser current, PasswordEncoder encoder) {
        this.users=users;this.ocorrencias=ocorrencias;this.analises=analises;this.current=current;this.encoder=encoder;
    }
    public UsuarioOutput me() { return output(current.require()); }
    public UsuarioOutput get(Long id) { return output(current.requireSelf(id)); }
    public Pagina<UsuarioOutput> list(int page,int size) {
        current.requireAdmin();
        return Pagina.of(users.findAll(Pagination.of(page,size,"id")).map(this::output));
    }
    @Transactional public UsuarioOutput create(Cadastro input) {
        if (input.senha().getBytes(StandardCharsets.UTF_8).length > 72) throw ApiException.invalid("A senha deve ter no máximo 72 bytes em UTF-8.");
        String email=input.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) throw ApiException.conflict("Email já cadastrado.");
        return output(users.saveAndFlush(Usuario.cadastrar(input.nome(),email,encoder.encode(input.senha()))));
    }
    @Transactional public UsuarioOutput update(Long id, PerfilInput input) {
        current.requireSelf(id);
        Usuario user=users.lockById(id).orElseThrow(ApiException::missing);
        user.atualizar(input.nome(),input.email());
        return output(users.saveAndFlush(user));
    }
    @Transactional public void delete(Long id, ConfirmarSenha input) {
        current.requireSelf(id);
        Usuario user=users.lockById(id).orElseThrow(ApiException::missing);
        if (!encoder.matches(input.senha(),user.getSenhaHash())) throw ApiException.forbidden();
        if (ocorrencias.existsByUsuarioId(id)||analises.existsByUsuarioId(id)) throw ApiException.conflict("Usuário possui histórico e não pode ser excluído.");
        users.delete(user);users.flush();
    }
    private UsuarioOutput output(Usuario u) {
        return new UsuarioOutput(u.getId(),u.getNome(),u.getEmail(),u.getDataCadastro(),u.getPerfil(),u.isAtivo());
    }
}
