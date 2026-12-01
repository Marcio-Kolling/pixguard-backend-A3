package com.pixguard.backend.security;
import com.pixguard.backend.entity.Usuario;
import com.pixguard.backend.entity.enums.Perfil;
import com.pixguard.backend.repository.UsuarioRepository;
import com.pixguard.backend.service.ApiException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
@Component
public class CurrentUser {
    private final UsuarioRepository users;
    public CurrentUser(UsuarioRepository users) { this.users=users; }
    public Usuario require() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof ApiPrincipal principal)) throw ApiException.unauthenticated();
        return users.findById(principal.id()).filter(Usuario::isAtivo).orElseThrow(ApiException::unauthenticated);
    }
    public Usuario requireAdmin() {
        Usuario user = require();
        if (user.getPerfil() != Perfil.ADMIN) throw ApiException.forbidden();
        return user;
    }
    public Usuario requireSelf(Long id) {
        Usuario user = require();
        if (!user.getId().equals(id)) throw ApiException.missing();
        return user;
    }
}
