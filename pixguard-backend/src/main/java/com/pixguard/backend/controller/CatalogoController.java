package com.pixguard.backend.controller;
import java.net.URI;
import com.pixguard.backend.dto.CrudDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.pixguard.backend.service.CatalogoService;
@RestController
public class CatalogoController {
    private final CatalogoService service;
    public CatalogoController(CatalogoService service) { this.service=service; }
    @GetMapping("/api/tipos-golpe") public Pagina<TipoOutput> tipos(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,@RequestParam(defaultValue="false") boolean incluirInativos) { return service.tipos(page,size,incluirInativos); }
    @GetMapping("/api/tipos-golpe/{id}") public TipoOutput tipo(@PathVariable Long id) { return service.tipo(id); }
    @GetMapping("/api/tipos-golpe/por-slug/{slug}") public TipoOutput slug(@PathVariable String slug) { return service.tipoSlug(slug); }
    @GetMapping("/api/admin/tipos-golpe/{id}") public TipoOutput tipoAdmin(@PathVariable Long id) { return service.tipoAdmin(id); }
    @PostMapping("/api/tipos-golpe") public ResponseEntity<TipoOutput> criarTipo(@Valid @RequestBody TipoInput input) {
        var result=service.criarTipo(input);return ResponseEntity.created(URI.create("/api/tipos-golpe/"+result.id())).body(result);
    }
    @PutMapping("/api/tipos-golpe/{id}") public TipoOutput atualizarTipo(@PathVariable Long id,@Valid @RequestBody TipoInput input) { return service.atualizarTipo(id,input); }
    @DeleteMapping("/api/tipos-golpe/{id}") public ResponseEntity<Void> excluirTipo(@PathVariable Long id) { service.excluirTipo(id);return ResponseEntity.noContent().build(); }
    @GetMapping("/api/perguntas") public Pagina<PerguntaOutput> perguntas(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.perguntas(page,size); }
    @GetMapping("/api/perguntas/{id}") public PerguntaOutput pergunta(@PathVariable Long id) { return service.pergunta(id); }
    @GetMapping("/api/admin/perguntas") public Pagina<PerguntaAdminOutput> perguntasAdmin(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.perguntasAdmin(page,size); }
    @GetMapping("/api/admin/perguntas/{id}") public PerguntaAdminOutput perguntaAdmin(@PathVariable Long id) { return service.perguntaAdmin(id); }
    @PostMapping("/api/perguntas") public ResponseEntity<PerguntaAdminOutput> criarPergunta(@Valid @RequestBody PerguntaInput input) {
        var result=service.criarPergunta(input);return ResponseEntity.created(URI.create("/api/perguntas/"+result.id())).body(result);
    }
    @PutMapping("/api/perguntas/{id}") public PerguntaAdminOutput atualizarPergunta(@PathVariable Long id,@Valid @RequestBody PerguntaInput input) { return service.atualizarPergunta(id,input); }
    @DeleteMapping("/api/perguntas/{id}") public ResponseEntity<Void> excluirPergunta(@PathVariable Long id) { service.excluirPergunta(id);return ResponseEntity.noContent().build(); }
}
