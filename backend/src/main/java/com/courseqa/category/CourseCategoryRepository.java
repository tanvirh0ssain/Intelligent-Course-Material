package com.courseqa.category;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourseCategoryRepository extends JpaRepository<CourseCategory, Long> {

    Optional<CourseCategory> findByNameIgnoreCase(String name);

    Optional<CourseCategory> findByCodeIgnoreCase(String code);

    List<CourseCategory> findAllByOrderByNameAsc();

    List<CourseCategory> findByActiveTrueOrderByNameAsc();
}
