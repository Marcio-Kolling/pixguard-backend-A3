package com.pixguard.backend.repository;

import java.util.*;
import com.pixguard.backend.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import jakarta.persistence.LockModeType;

public interface OcorrenciaRepository extends JpaRepository<Ocorrencia, Long> {
    Page<Ocorrencia> findByUsuarioId(Long usuarioId, Pageable pageable);
    Optional<Ocorrencia> findByIdAndUsuarioId(Long id, Long usuarioId);
    boolean existsByUsuarioId(Long usuarioId);
    boolean existsByTipoGolpeId(Long tipoGolpeId);
}
