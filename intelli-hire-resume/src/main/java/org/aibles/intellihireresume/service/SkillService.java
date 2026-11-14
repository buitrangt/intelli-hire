package org.aibles.intellihireresume.service;

import java.util.List;
import org.aibles.intellihireresume.dto.response.SkillResponse;

public interface SkillService {

    List<SkillResponse> list(String category);

    SkillResponse get(String id);

    List<SkillResponse> search(String keyword);
}
