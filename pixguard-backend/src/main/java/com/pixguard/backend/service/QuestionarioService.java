package com.pixguard.backend.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import com.pixguard.backend.dto.CrudDtos.PerguntaOutput;
import com.pixguard.backend.entity.PerguntaRisco;
import com.pixguard.backend.repository.PerguntaRiscoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class QuestionarioService {
    private final PerguntaRiscoRepository perguntas;
    public QuestionarioService(PerguntaRiscoRepository perguntas) { this.perguntas=perguntas; }
    public record Formulario(String versaoModelo, List<PerguntaOutput> perguntas) {}
    public record Snapshot(String etag, List<PerguntaRisco> perguntas) {
        public Formulario formulario() {
            return new Formulario(ModeloRisco.VERSAO,perguntas.stream().map(p->new PerguntaOutput(p.getId(),p.getPergunta(),p.getOrdem(),p.getVersao())).toList());
        }
    }
    @Transactional(isolation=Isolation.REPEATABLE_READ)
    public Snapshot snapshot() { return locked(); }
    // Called inside the calculation transaction. Locks remain until the complete aggregate commits.
    public Snapshot locked() {
        var active=perguntas.lockCatalog().stream().filter(PerguntaRisco::isAtivo)
            .sorted(Comparator.comparing(PerguntaRisco::getOrdem).thenComparing(PerguntaRisco::getId)).toList();
        if(active.isEmpty() || active.size()>100) throw ApiException.conflict("O questionário deve conter entre 1 e 100 perguntas ativas.");
        StringBuilder source=new StringBuilder(ModeloRisco.VERSAO);
        active.forEach(p->source.append('|').append(p.getId()).append(':').append(p.getVersao())
            .append(':').append(p.getPeso()).append(':').append(p.getOrdem()).append(':')
            .append(p.getPergunta().length()).append(':').append(p.getPergunta()));
        try {
            String digest=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(source.toString().getBytes(StandardCharsets.UTF_8)));
            return new Snapshot("\""+digest+"\"",active);
        } catch(NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    public void validarVersao(String supplied, Snapshot snapshot) {
        if(supplied==null || supplied.isBlank()) throw new ApiException(HttpStatus.PRECONDITION_REQUIRED,"QUESTIONNAIRE_VERSION_REQUIRED","Envie o ETag do formulário no header If-Match.");
        if(!snapshot.etag().equals(supplied.trim())) throw new ApiException(HttpStatus.PRECONDITION_FAILED,"QUESTIONNAIRE_CHANGED","O questionário mudou. Consulte o formulário e responda novamente.");
    }
}
