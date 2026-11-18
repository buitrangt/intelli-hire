package org.aibles.intellihirequestion.dto.response;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Cached in Redis (difficulties:all), hence Serializable. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DifficultyResponse implements Serializable {

    private String id;
    private String name;
    private int weight;
    private String description;
}
