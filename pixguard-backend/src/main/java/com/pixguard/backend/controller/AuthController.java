package com.pixguard.backend.controller;
import java.util.Map;
import com.pixguard.backend.dto.CrudDtos.UsuarioOutput;
import com.pixguard.backend.service.UsuarioService;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UsuarioService users;
    public AuthController(UsuarioService users) { this.users=users; }
    @GetMapping("/csrf") public Map<String,String> csrf(CsrfToken csrf) {
        return Map.of("token",csrf.getToken(),"headerName",csrf.getHeaderName(),"parameterName",csrf.getParameterName());
    }
    @GetMapping("/me") public UsuarioOutput me() { return users.me(); }
}
