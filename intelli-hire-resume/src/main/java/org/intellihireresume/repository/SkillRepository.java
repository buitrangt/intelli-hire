package org.aibles.intellihireresume.repository;

import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.entity.Skill;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkillRepository extends JpaRepository<Skill, String> {

    List<Skill> findByActiveTrueOrderByNameAsc();

    List<Skill> findByCategoryIgnoreCaseAndActiveTrueOrderByNameAsc(String category);

    List<Skill> findTop20ByNameContainingIgnoreCaseAndActiveTrueOrderByNameAsc(String keyword);

    Optional<Skill> findByIdAndActiveTrue(String id);

    Optional<Skill> findByNameIgnoreCase(String name);
}
