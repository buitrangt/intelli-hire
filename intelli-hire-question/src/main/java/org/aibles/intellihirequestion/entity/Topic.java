package org.aibles.intellihirequestion.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@Entity
@Table(name = "topics")
public class Topic extends BaseEntity {

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    /** FK to topics.id (SET NULL); no JPA relationship by design. */
    @Column(name = "parent_id", length = 36)
    private String parentId;

    @Column(name = "\"order\"", nullable = false)
    private int order;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
