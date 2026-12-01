package com.pixguard.backend.controller;
import com.pixguard.backend.service.QuestionarioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController
public class QuestionarioController {
    private final QuestionarioService service;
    public QuestionarioController(QuestionarioService service) { this.service=service; }
    @GetMapping("/api/perguntas/formulario")
    public ResponseEntity<QuestionarioService.Formulario> formulario() {
        var snapshot=service.snapshot();
        return ResponseEntity.ok().eTag(snapshot.etag()).header("Cache-Control","no-store").body(snapshot.formulario());
    }
}
