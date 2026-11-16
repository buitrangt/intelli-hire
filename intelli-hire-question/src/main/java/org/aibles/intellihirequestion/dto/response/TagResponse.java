package org.aibles.intellihirequestion.dto.response;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Cached in Redis (tags:all), hence Serializable. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TagResponse implements Serializable {

    private String id;
    private String name;
}
