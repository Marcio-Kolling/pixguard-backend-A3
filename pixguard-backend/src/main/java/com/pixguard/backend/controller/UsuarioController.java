package com.pixguard.backend.controller;
import java.net.URI;
import com.pixguard.backend.dto.CrudDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.pixguard.backend.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {
    private final UsuarioService service;
    public UsuarioController(UsuarioService service) { this.service=service; }
    @GetMapping public Pagina<UsuarioOutput> list(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.list(page,size); }
    @GetMapping("/{id}") public UsuarioOutput get(@PathVariable Long id) { return service.get(id); }
    @PostMapping public ResponseEntity<UsuarioOutput> create(@Valid @RequestBody Cadastro input) {
        var result=service.create(input);return ResponseEntity.created(URI.create("/api/usuarios/"+result.id())).body(result);
    }
    @PutMapping("/{id}") public UsuarioOutput update(@PathVariable Long id,@Valid @RequestBody PerfilInput input) { return service.update(id,input); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id,@Valid @RequestBody ConfirmarSenha input,HttpServletRequest request) {
        service.delete(id,input);var session=request.getSession(false);if(session!=null)session.invalidate();
        SecurityContextHolder.clearContext();return ResponseEntity.noContent().build();
    }
}
