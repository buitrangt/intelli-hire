package org.intellihirequestion.dto.response;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Cached in Redis (topics:all), hence Serializable. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TopicResponse implements Serializable {

    private String id;
    private String name;
    private String description;
    /** Always null: topics are flat. Kept so cached (JDK-serialized) topics:all entries still deserialize. */
    private String parentId;
    private int order;
    private boolean active;
}
