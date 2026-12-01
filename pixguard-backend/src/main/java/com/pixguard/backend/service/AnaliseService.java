package com.pixguard.backend.service;

import java.util.*;
import com.pixguard.backend.dto.CrudDtos.*;
import com.pixguard.backend.entity.*;
import com.pixguard.backend.entity.enums.SituacaoAnalise;
import com.pixguard.backend.repository.*;
import com.pixguard.backend.security.CurrentUser;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly=true)
public class AnaliseService {
    private final AnaliseRiscoRepository analises;
    private final RespostaRiscoRepository respostas;
    private final PerguntaRiscoRepository perguntas;
    private final CurrentUser current;
    private final EntityManager em;
    private final QuestionarioService questionario;
    public AnaliseService(AnaliseRiscoRepository analises,RespostaRiscoRepository respostas,
            PerguntaRiscoRepository perguntas,CurrentUser current,EntityManager em,QuestionarioService questionario) {
        this.analises=analises;this.respostas=respostas;this.perguntas=perguntas;this.current=current;this.em=em;this.questionario=questionario;
    }
    public Pagina<AnaliseOutput> list(int page,int size) {
        return Pagina.of(analises.findByUsuarioId(current.require().getId(),Pagination.of(page,size,"id")).map(this::output));
    }
    public AnaliseOutput get(Long id) { return output(owned(id)); }
    @Transactional public AnaliseOutput create(AnaliseInput input) {
        validateItems(input.respostas());
        AnaliseRisco analise=analises.saveAndFlush(AnaliseRisco.rascunho(current.require()));
        replace(analise,input.respostas());
        return output(analise);
    }
    @Transactional public AnaliseOutput update(Long id,AnaliseUpdate input) {
        AnaliseRisco analise=lock(id);
        draft(analise);
        if(!analise.getVersaoLock().equals(input.versao())) throw ApiException.conflict("A análise foi alterada. Recarregue a versão atual.");
        validateItems(input.respostas());
        touch(analise);
        replace(analise,input.respostas());
        return output(analise);
    }
    @Transactional public void delete(Long id) {
        AnaliseRisco analise=lock(id);
        respostas.deleteAll(respostas.findByAnaliseIdOrderByOrdemSnapshotAscIdAsc(id));
        respostas.flush();
        analises.delete(analise);analises.flush();
    }
    public Pagina<RespostaOutput> listRespostas(Long analiseId,int page,int size) {
        AnaliseRisco analise=owned(analiseId);
        return Pagina.of(respostas.findByAnaliseIdAndAnaliseUsuarioId(analiseId,analise.getUsuario().getId(),
            Pagination.of(page,size,"ordemSnapshot","id")).map(this::respostaOutput));
    }
    public RespostaOutput resposta(Long id) {
        return respostaOutput(respostas.findByIdAndAnaliseUsuarioId(id,current.require().getId()).orElseThrow(ApiException::missing));
    }
    @Transactional public RespostaOutput createResposta(RespostaInput input) {
        AnaliseRisco analise=lock(input.analiseId());draft(analise);
        if(respostas.existsByAnaliseIdAndPerguntaId(analise.getId(),input.perguntaId())) throw ApiException.conflict("Esta pergunta já foi respondida nesta análise.");
        if(respostas.findByAnaliseIdOrderByOrdemSnapshotAscIdAsc(analise.getId()).size()>=100) throw ApiException.invalid("Limite de 100 respostas por análise.");
        PerguntaRisco pergunta=activeQuestion(input.perguntaId());
        touch(analise);
        RespostaRisco resposta=respostas.saveAndFlush(RespostaRisco.nova(analise,pergunta,input.valor()));
        refreshTotals(analise);
        return respostaOutput(resposta);
    }
    @Transactional public RespostaOutput updateResposta(Long id,RespostaUpdate input) {
        AnaliseRisco analise=lockAnswerParent(id);draft(analise);
        RespostaRisco resposta=respostas.findByIdAndAnaliseUsuarioId(id,analise.getUsuario().getId()).orElseThrow(ApiException::missing);
        touch(analise);resposta.atualizarValor(input.valor());respostas.flush();refreshTotals(analise);
        return respostaOutput(resposta);
    }
    @Transactional public void deleteResposta(Long id) {
        AnaliseRisco analise=lockAnswerParent(id);draft(analise);
        RespostaRisco resposta=respostas.findByIdAndAnaliseUsuarioId(id,analise.getUsuario().getId()).orElseThrow(ApiException::missing);
        touch(analise);respostas.delete(resposta);respostas.flush();refreshTotals(analise);
    }
    private AnaliseRisco owned(Long id) { return analises.findByIdAndUsuarioId(id,current.require().getId()).orElseThrow(ApiException::missing); }
    private AnaliseRisco lock(Long id) { return analises.lockOwned(id,current.require().getId()).orElseThrow(ApiException::missing); }
    private AnaliseRisco lockAnswerParent(Long id) {
        Long owner=current.require().getId();
        Long parent=respostas.findOwnedAnaliseId(id,owner).orElseThrow(ApiException::missing);
        return analises.lockOwned(parent,owner).orElseThrow(ApiException::missing);
    }
    private void draft(AnaliseRisco a) { if(a.getSituacao()!=SituacaoAnalise.RASCUNHO) throw ApiException.conflict("Análise finalizada é imutável. Crie uma nova análise."); }
    private void touch(AnaliseRisco a) { em.lock(a,LockModeType.PESSIMISTIC_FORCE_INCREMENT); }
    private PerguntaRisco activeQuestion(Long id) {
        PerguntaRisco p=perguntas.lockById(id).orElseThrow(ApiException::missing);
        if(!p.isAtivo()) throw ApiException.invalid("A pergunta está inativa.");
        return p;
    }
    private void validateItems(List<RespostaItem> items) {
        Set<Long> ids=new HashSet<>();
        for(RespostaItem item:items) if(!ids.add(item.perguntaId())) throw ApiException.invalid("Há perguntas repetidas na análise.");
    }
    private void replace(AnaliseRisco analise,List<RespostaItem> items) {
        Map<Long,RespostaRisco> existing=new HashMap<>();
        respostas.findByAnaliseIdOrderByOrdemSnapshotAscIdAsc(analise.getId()).forEach(r->existing.put(r.getPergunta().getId(),r));
        Set<Long> wanted=new HashSet<>();items.forEach(i->wanted.add(i.perguntaId()));
        existing.forEach((id,r)->{if(!wanted.contains(id)) respostas.delete(r);});
        respostas.flush();
        // Lock new questions in a stable order; retained answers keep their historical snapshots.
        for(RespostaItem item:items.stream().sorted(Comparator.comparing(RespostaItem::perguntaId)).toList()) {
            RespostaRisco resposta=existing.get(item.perguntaId());
            if(resposta==null) respostas.save(RespostaRisco.nova(analise,activeQuestion(item.perguntaId()),item.valor()));
            else resposta.atualizarValor(item.valor());
        }
        respostas.flush();refreshTotals(analise);
    }
    private void refreshTotals(AnaliseRisco a) {
        a.atualizarPesosRascunho(respostas.findByAnaliseIdOrderByOrdemSnapshotAscIdAsc(a.getId()));
        analises.flush();
    }
    private RespostaOutput respostaOutput(RespostaRisco r) { return new RespostaOutput(r.getId(),r.getAnalise().getId(),r.getPergunta().getId(),r.isResposta()); }
    private AnaliseOutput output(AnaliseRisco a) {
        return new AnaliseOutput(a.getId(),a.getUsuario().getId(),a.getSituacao(),a.getDataAnalise(),a.getVersaoLock(),
            a.getPontuacao(),a.getClassificacao(),a.getPesoTotal(),a.getPesoObtido(),a.getVersaoModelo(),
            respostas.findByAnaliseIdOrderByOrdemSnapshotAscIdAsc(a.getId()).stream().map(this::respostaOutput).toList(),
            a.getOrientacoes().stream().map(TextoOrdenado::getTexto).toList());
    }

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public AnaliseOutput calcular(AnaliseInput input,String etag) {
        Usuario usuario=current.require();
        var snapshot=questionario.locked();
        validarFormulario(input.respostas(),etag,snapshot);
        AnaliseRisco analise=analises.saveAndFlush(AnaliseRisco.rascunho(usuario));
        replace(analise,input.respostas());
        return finalizar(analise);
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public AnaliseOutput calcularRascunho(Long id,AnaliseUpdate input,String etag) {
        AnaliseRisco analise=lock(id);
        draft(analise);
        if(!analise.getVersaoLock().equals(input.versao())) throw ApiException.conflict("A análise foi alterada. Recarregue a versão atual.");
        var snapshot=questionario.locked();
        validarFormulario(input.respostas(),etag,snapshot);
        Map<Long,PerguntaRisco> atuais=new HashMap<>();snapshot.perguntas().forEach(p->atuais.put(p.getId(),p));
        for(RespostaRisco r:respostas.findByAnaliseIdOrderByOrdemSnapshotAscIdAsc(id)) {
            var p=atuais.get(r.getPergunta().getId());
            if(p==null || !p.getVersao().equals(r.getVersaoPergunta()) || !p.getPeso().equals(r.getPesoSnapshot())
                    || !p.getOrdem().equals(r.getOrdemSnapshot()) || !p.getPergunta().equals(r.getPerguntaSnapshot()))
                throw ApiException.conflict("O rascunho contém perguntas antigas. Crie uma nova análise com o formulário atualizado.");
        }
        touch(analise);replace(analise,input.respostas());
        return finalizar(analise);
    }
    private void validarFormulario(List<RespostaItem> items,String etag,QuestionarioService.Snapshot snapshot) {
        questionario.validarVersao(etag,snapshot);validateItems(items);
        Set<Long> expected=new HashSet<>();snapshot.perguntas().forEach(p->expected.add(p.getId()));
        Set<Long> submitted=new HashSet<>();items.forEach(i->submitted.add(i.perguntaId()));
        if(!expected.equals(submitted)) throw ApiException.invalid("Responda exatamente uma vez cada pergunta ativa do formulário.");
    }
    private AnaliseOutput finalizar(AnaliseRisco analise) {
        // Read the persisted snapshots, never use weights or scores provided by the client.
        var stored=respostas.findByAnaliseIdOrderByOrdemSnapshotAscIdAsc(analise.getId());
        analise.atualizarPesosRascunho(stored);
        var resultado=ModeloRisco.calcular(analise.getPesoTotal(),analise.getPesoObtido());
        analise.finalizar(resultado.pontuacao(),resultado.classificacao(),resultado.orientacoes());
        analises.flush();
        return output(analise);
    }

}
