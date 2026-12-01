package com.pixguard.backend.controller;
import java.net.URI;
import com.pixguard.backend.dto.CrudDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.pixguard.backend.service.AnaliseService;
@RestController
@RequestMapping("/api/analises")
public class AnaliseController {
    private final AnaliseService service;
    public AnaliseController(AnaliseService service) { this.service=service; }
    @GetMapping public Pagina<AnaliseOutput> list(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.list(page,size); }
    @GetMapping("/{id}") public AnaliseOutput get(@PathVariable Long id) { return service.get(id); }
    @PostMapping public ResponseEntity<AnaliseOutput> create(@Valid @RequestBody AnaliseInput input) {
        var result=service.create(input);return ResponseEntity.created(URI.create("/api/analises/"+result.id())).body(result);
    }
    @PutMapping("/{id}") public AnaliseOutput update(@PathVariable Long id,@Valid @RequestBody AnaliseUpdate input) { return service.update(id,input); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id) { service.delete(id);return ResponseEntity.noContent().build(); }

    @PostMapping("/calcular")
    public ResponseEntity<AnaliseOutput> calcular(@Valid @RequestBody AnaliseInput input,
            @RequestHeader(value="If-Match",required=false) String etag) {
        var result=service.calcular(input,etag);
        return ResponseEntity.created(URI.create("/api/analises/"+result.id())).body(result);
    }
    @PostMapping("/{id}/calcular")
    public AnaliseOutput calcularRascunho(@PathVariable Long id,@Valid @RequestBody AnaliseUpdate input,
            @RequestHeader(value="If-Match",required=false) String etag) {
        return service.calcularRascunho(id,input,etag);
    }

}
