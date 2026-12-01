package com.pixguard.backend.repository;

import java.util.*;
import com.pixguard.backend.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import jakarta.persistence.LockModeType;

public interface AnaliseRiscoRepository extends JpaRepository<AnaliseRisco, Long> {
    Page<AnaliseRisco> findByUsuarioId(Long usuarioId, Pageable pageable);
    Optional<AnaliseRisco> findByIdAndUsuarioId(Long id, Long usuarioId);
    boolean existsByUsuarioId(Long usuarioId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from AnaliseRisco a where a.id = :id and a.usuario.id = :usuarioId")
    Optional<AnaliseRisco> lockOwned(Long id, Long usuarioId);
}
