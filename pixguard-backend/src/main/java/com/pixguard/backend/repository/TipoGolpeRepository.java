package com.pixguard.backend.repository;

import java.util.*;
import com.pixguard.backend.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import jakarta.persistence.LockModeType;

public interface TipoGolpeRepository extends JpaRepository<TipoGolpe, Long> {
    List<TipoGolpe> findAllByAtivoTrueOrderByIdAsc();
    Page<TipoGolpe> findByAtivoTrue(Pageable pageable);
    Optional<TipoGolpe> findByIdAndAtivoTrue(Long id);
    Optional<TipoGolpe> findBySlugAndAtivoTrue(String slug);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TipoGolpe t where t.id = :id")
    Optional<TipoGolpe> lockById(Long id);
}
