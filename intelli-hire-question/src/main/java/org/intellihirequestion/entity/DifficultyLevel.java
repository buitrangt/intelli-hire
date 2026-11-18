package org.aibles.intellihirequestion.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@Entity
@Table(name = "difficulty_levels")
public class DifficultyLevel extends BaseEntity {

    /** Stored upper-case: EASY, MEDIUM, HARD. */
    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Column(name = "weight", nullable = false)
    private int weight;

    @Column(name = "description", length = 255)
    private String description;
}
