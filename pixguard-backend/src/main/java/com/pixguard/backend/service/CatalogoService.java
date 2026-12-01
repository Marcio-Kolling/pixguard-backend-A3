package com.pixguard.backend.service;
import java.util.List;
import com.pixguard.backend.dto.CrudDtos.*;
import com.pixguard.backend.entity.*;
import com.pixguard.backend.repository.*;
import com.pixguard.backend.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@Transactional(readOnly=true)
public class CatalogoService {
    private final TipoGolpeRepository tipos;
    private final PerguntaRiscoRepository perguntas;
    private final OcorrenciaRepository ocorrencias;
    private final RespostaRiscoRepository respostas;
    private final CurrentUser current;
    public CatalogoService(TipoGolpeRepository tipos,PerguntaRiscoRepository perguntas,OcorrenciaRepository ocorrencias,
            RespostaRiscoRepository respostas,CurrentUser current) {
        this.tipos=tipos;this.perguntas=perguntas;this.ocorrencias=ocorrencias;this.respostas=respostas;this.current=current;
    }
    public Pagina<TipoOutput> tipos(int page,int size,boolean incluirInativos) {
        var paging=Pagination.of(page,size,"id");
        if (incluirInativos) { current.requireAdmin();return Pagina.of(tipos.findAll(paging).map(this::tipoOutput)); }
        return Pagina.of(tipos.findByAtivoTrue(paging).map(this::tipoOutput));
    }
    public TipoOutput tipo(Long id) { return tipoOutput(tipos.findByIdAndAtivoTrue(id).orElseThrow(ApiException::missing)); }
    public TipoOutput tipoSlug(String slug) { return tipoOutput(tipos.findBySlugAndAtivoTrue(slug).orElseThrow(ApiException::missing)); }
    public TipoOutput tipoAdmin(Long id) { current.requireAdmin();return tipoOutput(tipos.findById(id).orElseThrow(ApiException::missing)); }
    @Transactional public TipoOutput criarTipo(TipoInput input) {
        current.requireAdmin();TipoGolpe tipo=TipoGolpe.novo();apply(tipo,input);return tipoOutput(tipos.saveAndFlush(tipo));
    }
    @Transactional public TipoOutput atualizarTipo(Long id,TipoInput input) {
        current.requireAdmin();TipoGolpe tipo=tipos.lockById(id).orElseThrow(ApiException::missing);
        apply(tipo,input);return tipoOutput(tipos.saveAndFlush(tipo));
    }
    @Transactional public void excluirTipo(Long id) {
        current.requireAdmin();TipoGolpe tipo=tipos.lockById(id).orElseThrow(ApiException::missing);
        if(ocorrencias.existsByTipoGolpeId(id)) throw ApiException.conflict("Tipo de golpe possui ocorrências. Desative-o para preservar o histórico.");
        tipos.delete(tipo);tipos.flush();
    }
    public Pagina<PerguntaOutput> perguntas(int page,int size) {
        return Pagina.of(perguntas.findByAtivoTrue(Pagination.of(page,size,"ordem","id")).map(this::perguntaOutput));
    }
    public PerguntaOutput pergunta(Long id) { return perguntaOutput(perguntas.findByIdAndAtivoTrue(id).orElseThrow(ApiException::missing)); }
    public Pagina<PerguntaAdminOutput> perguntasAdmin(int page,int size) {
        current.requireAdmin();return Pagina.of(perguntas.findAll(Pagination.of(page,size,"ordem","id")).map(this::perguntaAdminOutput));
    }
    public PerguntaAdminOutput perguntaAdmin(Long id) { current.requireAdmin();return perguntaAdminOutput(perguntas.findById(id).orElseThrow(ApiException::missing)); }
    @Transactional public PerguntaAdminOutput criarPergunta(PerguntaInput input) {
        current.requireAdmin();PerguntaRisco pergunta=PerguntaRisco.nova();apply(pergunta,input);
        return perguntaAdminOutput(perguntas.saveAndFlush(pergunta));
    }
    @Transactional public PerguntaAdminOutput atualizarPergunta(Long id,PerguntaInput input) {
        current.requireAdmin();PerguntaRisco pergunta=perguntas.lockById(id).orElseThrow(ApiException::missing);
        apply(pergunta,input);return perguntaAdminOutput(perguntas.saveAndFlush(pergunta));
    }
    @Transactional public void excluirPergunta(Long id) {
        current.requireAdmin();PerguntaRisco pergunta=perguntas.lockById(id).orElseThrow(ApiException::missing);
        if(respostas.existsByPerguntaId(id)) throw ApiException.conflict("Pergunta possui respostas. Desative-a para preservar o histórico.");
        perguntas.delete(pergunta);perguntas.flush();
    }
    private void apply(TipoGolpe t,TipoInput i) { t.atualizar(i.slug(),i.nome(),i.categoria(),i.resumo(),i.descricao(),i.icon(),i.nivelPericulosidade(),i.ativo(),i.sinais(),i.recomendacoes()); }
    private void apply(PerguntaRisco p,PerguntaInput i) { p.atualizar(i.texto(),i.peso().shortValue(),i.ordem().shortValue(),i.ativo()); }
    private TipoOutput tipoOutput(TipoGolpe t) { return new TipoOutput(t.getId(),t.getSlug(),t.getNome(),t.getCategoria(),t.getResumo(),t.getDescricao(),t.getIcon(),t.getNivelPericulosidade(),t.isAtivo(),texts(t.getSinais()),texts(t.getRecomendacoes())); }
    private List<String> texts(List<TextoOrdenado> items) { return items.stream().map(TextoOrdenado::getTexto).toList(); }
    private PerguntaOutput perguntaOutput(PerguntaRisco p) { return new PerguntaOutput(p.getId(),p.getPergunta(),p.getOrdem(),p.getVersao()); }
    private PerguntaAdminOutput perguntaAdminOutput(PerguntaRisco p) { return new PerguntaAdminOutput(p.getId(),p.getPergunta(),p.getPeso(),p.getOrdem(),p.getVersao(),p.isAtivo()); }
}
