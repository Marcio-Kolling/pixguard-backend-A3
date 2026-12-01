package com.pixguard.backend.service;
import com.pixguard.backend.dto.CrudDtos.*;
import com.pixguard.backend.entity.*;
import com.pixguard.backend.repository.*;
import com.pixguard.backend.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@Transactional(readOnly=true)
public class OcorrenciaService {
    private final OcorrenciaRepository ocorrencias;
    private final TipoGolpeRepository tipos;
    private final CurrentUser current;
    public OcorrenciaService(OcorrenciaRepository ocorrencias,TipoGolpeRepository tipos,CurrentUser current) {
        this.ocorrencias=ocorrencias;this.tipos=tipos;this.current=current;
    }
    public Pagina<OcorrenciaOutput> list(int page,int size) { return Pagina.of(ocorrencias.findByUsuarioId(current.require().getId(),Pagination.of(page,size,"id")).map(this::output)); }
    public OcorrenciaOutput get(Long id) { return output(owned(id)); }
    @Transactional public OcorrenciaOutput create(OcorrenciaInput input) {
        Ocorrencia ocorrencia=Ocorrencia.nova(current.require());apply(ocorrencia,input);
        return output(ocorrencias.saveAndFlush(ocorrencia));
    }
    @Transactional public OcorrenciaOutput update(Long id,OcorrenciaInput input) {
        Ocorrencia ocorrencia=owned(id);apply(ocorrencia,input);return output(ocorrencias.saveAndFlush(ocorrencia));
    }
    @Transactional public void delete(Long id) { ocorrencias.delete(owned(id));ocorrencias.flush(); }
    private Ocorrencia owned(Long id) { return ocorrencias.findByIdAndUsuarioId(id,current.require().getId()).orElseThrow(ApiException::missing); }
    private void apply(Ocorrencia o,OcorrenciaInput i) {
        if(i.descricao().trim().length()<10) throw ApiException.invalid("A descrição deve conter ao menos 10 caracteres após remover espaços nas extremidades.");
        TipoGolpe tipo=tipos.lockById(i.tipoGolpeId()).orElseThrow(ApiException::missing);
        boolean manterTipo=o.getTipoGolpe()!=null && o.getTipoGolpe().getId().equals(tipo.getId());
        if(!tipo.isAtivo()&&!manterTipo) throw ApiException.invalid("Escolha um tipo de golpe ativo.");
        o.atualizar(tipo,i.descricao(),i.valor(),i.data(),i.status());
    }
    private OcorrenciaOutput output(Ocorrencia o) { return new OcorrenciaOutput(o.getId(),o.getUsuario().getId(),o.getTipoGolpe().getId(),o.getDescricao(),o.getValorEnvolvido(),o.getDataOcorrencia(),o.getStatus(),o.getDataRegistro()); }
}
