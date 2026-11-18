package org.intellihirequestion.repository;

import java.util.List;
import java.util.Optional;
import org.intellihirequestion.entity.DifficultyLevel;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DifficultyLevelRepository extends JpaRepository<DifficultyLevel, String> {

    List<DifficultyLevel> findAllByOrderByWeightAsc();

    Optional<DifficultyLevel> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, String id);
}
