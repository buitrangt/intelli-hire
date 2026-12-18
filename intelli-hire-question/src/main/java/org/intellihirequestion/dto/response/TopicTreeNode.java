package org.intellihirequestion.dto.response;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** One node of GET /v1/topics/tree (topics are flat, so children is always empty); cached in Redis (topics:tree). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TopicTreeNode implements Serializable {

    private String id;
    private String name;
    private String description;
    private int order;
    @Builder.Default
    private List<TopicTreeNode> children = new ArrayList<>();
}
