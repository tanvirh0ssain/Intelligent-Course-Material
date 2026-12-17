package com.courseqa.qa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface QueryLogSourceRepository extends JpaRepository<QueryLogSource, Long> {

    List<QueryLogSource> findByQueryLog_IdInOrderByQueryLog_IdAscRankNoAsc(Collection<Long> queryLogIds);

    List<QueryLogSource> findByQueryLog_IdOrderByRankNoAsc(Long queryLogId);
}
