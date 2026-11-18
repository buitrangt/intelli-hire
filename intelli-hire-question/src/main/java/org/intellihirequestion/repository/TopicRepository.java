package org.aibles.intellihirequestion.repository;

import java.util.List;
import java.util.Optional;
import org.aibles.intellihirequestion.entity.Topic;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TopicRepository extends JpaRepository<Topic, String> {

    List<Topic> findByActiveTrueOrderByOrderAscNameAsc();

    Optional<Topic> findByIdAndActiveTrue(String id);

    boolean existsByIdAndActiveTrue(String id);
}
