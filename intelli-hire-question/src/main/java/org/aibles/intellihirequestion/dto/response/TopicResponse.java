package org.aibles.intellihirequestion.dto.response;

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
    private String parentId;
    private int order;
    private boolean active;
}
