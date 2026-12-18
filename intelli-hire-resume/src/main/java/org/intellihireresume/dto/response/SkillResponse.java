package org.intellihireresume.dto.response;

import java.util.List;
import lombok.Builder;
import lombok.Data;
import org.intellihireresume.entity.enums.SkillType;

@Data
@Builder
public class SkillResponse {

    private String id;
    private String name;
    private String category;
    private SkillType type;
    private List<String> aliases;
}
