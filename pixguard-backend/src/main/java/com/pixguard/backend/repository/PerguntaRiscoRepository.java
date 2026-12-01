package com.pixguard.backend.repository;

import java.util.*;
import com.pixguard.backend.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import jakarta.persistence.LockModeType;

public interface PerguntaRiscoRepository extends JpaRepository<PerguntaRisco, Long> {
    Page<PerguntaRisco> findByAtivoTrue(Pageable pageable);
    Optional<PerguntaRisco> findByIdAndAtivoTrue(Long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PerguntaRisco p where p.id = :id")
    Optional<PerguntaRisco> lockById(Long id);

    // Full indexed range lock also protects against insertions/activation during calculation on MySQL RR.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PerguntaRisco p order by p.id")
    List<PerguntaRisco> lockCatalog();

}
