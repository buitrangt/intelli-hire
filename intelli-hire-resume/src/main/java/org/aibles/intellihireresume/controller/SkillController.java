package org.aibles.intellihireresume.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihireresume.dto.response.BaseResponse;
import org.aibles.intellihireresume.dto.response.SkillResponse;
import org.aibles.intellihireresume.service.SkillService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public skill catalogue: HeaderAuthFilter lets /api/v1/skills through without X-User-Id. */
@Tag(name = "Skill Catalogue")
@RestController
@RequestMapping("/api/v1/skills")
@RequiredArgsConstructor
public class SkillController {

    private final SkillService skillService;

    @Operation(summary = "List active skills, optionally by category")
    @GetMapping
    public BaseResponse<List<SkillResponse>> list(@RequestParam(required = false) String category) {
        return BaseResponse.ok(skillService.list(category));
    }

    @Operation(summary = "Search skills by name (max 20)")
    @GetMapping("/search")
    public BaseResponse<List<SkillResponse>> search(@RequestParam("q") String keyword) {
        return BaseResponse.ok(skillService.search(keyword));
    }

    @Operation(summary = "Get a skill")
    @GetMapping("/{id}")
    public BaseResponse<SkillResponse> get(@PathVariable String id) {
        return BaseResponse.ok(skillService.get(id));
    }
}
