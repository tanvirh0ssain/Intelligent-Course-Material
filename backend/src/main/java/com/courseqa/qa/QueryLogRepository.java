package com.courseqa.qa;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QueryLogRepository extends JpaRepository<QueryLog, Long> {

    Page<QueryLog> findByUser_Id(Long userId, Pageable pageable);

    Optional<QueryLog> findByIdAndUser_Id(Long id, Long userId);
}
