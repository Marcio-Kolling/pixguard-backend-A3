package com.pixguard.backend.repository;

import java.util.*;
import com.pixguard.backend.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import jakarta.persistence.LockModeType;

public interface RespostaRiscoRepository extends JpaRepository<RespostaRisco, Long> {
    Page<RespostaRisco> findByAnaliseIdAndAnaliseUsuarioId(Long analiseId, Long usuarioId, Pageable pageable);
    Optional<RespostaRisco> findByIdAndAnaliseUsuarioId(Long id, Long usuarioId);
    List<RespostaRisco> findByAnaliseIdOrderByOrdemSnapshotAscIdAsc(Long analiseId);
    boolean existsByPerguntaId(Long perguntaId);
    boolean existsByAnaliseIdAndPerguntaId(Long analiseId, Long perguntaId);
    @Query("select r.analise.id from RespostaRisco r where r.id = :id and r.analise.usuario.id = :usuarioId")
    Optional<Long> findOwnedAnaliseId(Long id, Long usuarioId);
}
