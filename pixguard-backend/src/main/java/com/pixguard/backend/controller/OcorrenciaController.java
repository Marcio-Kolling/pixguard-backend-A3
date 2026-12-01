package com.pixguard.backend.controller;
import java.net.URI;
import com.pixguard.backend.dto.CrudDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.pixguard.backend.service.OcorrenciaService;
@RestController
@RequestMapping("/api/ocorrencias")
public class OcorrenciaController {
    private final OcorrenciaService service;
    public OcorrenciaController(OcorrenciaService service) { this.service=service; }
    @GetMapping public Pagina<OcorrenciaOutput> list(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.list(page,size); }
    @GetMapping("/{id}") public OcorrenciaOutput get(@PathVariable Long id) { return service.get(id); }
    @PostMapping public ResponseEntity<OcorrenciaOutput> create(@Valid @RequestBody OcorrenciaInput input) {
        var result=service.create(input);return ResponseEntity.created(URI.create("/api/ocorrencias/"+result.id())).body(result);
    }
    @PutMapping("/{id}") public OcorrenciaOutput update(@PathVariable Long id,@Valid @RequestBody OcorrenciaInput input) { return service.update(id,input); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id) { service.delete(id);return ResponseEntity.noContent().build(); }
}
