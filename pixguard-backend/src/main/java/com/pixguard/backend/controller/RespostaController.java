package com.pixguard.backend.controller;
import java.net.URI;
import com.pixguard.backend.dto.CrudDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.pixguard.backend.service.AnaliseService;
@RestController
@RequestMapping("/api/respostas")
public class RespostaController {
    private final AnaliseService service;
    public RespostaController(AnaliseService service) { this.service=service; }
    @GetMapping public Pagina<RespostaOutput> list(@RequestParam Long analiseId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.listRespostas(analiseId,page,size); }
    @GetMapping("/{id}") public RespostaOutput get(@PathVariable Long id) { return service.resposta(id); }
    @PostMapping public ResponseEntity<RespostaOutput> create(@Valid @RequestBody RespostaInput input) {
        var result=service.createResposta(input);return ResponseEntity.created(URI.create("/api/respostas/"+result.id())).body(result);
    }
    @PutMapping("/{id}") public RespostaOutput update(@PathVariable Long id,@Valid @RequestBody RespostaUpdate input) { return service.updateResposta(id,input); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id) { service.deleteResposta(id);return ResponseEntity.noContent().build(); }
}
