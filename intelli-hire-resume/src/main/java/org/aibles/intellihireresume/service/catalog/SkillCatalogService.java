package org.aibles.intellihireresume.service.catalog;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.entity.Skill;
import org.aibles.intellihireresume.entity.enums.SkillType;
import org.aibles.intellihireresume.repository.SkillRepository;
import org.springframework.stereotype.Service;

/**
 * Finds a catalogue skill by name ignoring case ("unity" == "Unity") or adds it, so any role
 * works without a migration. Used by the manual resume-skill API and by the AI CV parser.
 * The returned skill may be inactive; callers decide whether that is allowed.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SkillCatalogService {

    private final SkillRepository skillRepository;

    public Skill findOrCreate(String name, SkillType type) {
        String trimmed = name.trim();
        return skillRepository.findByNameIgnoreCase(trimmed).orElseGet(() -> {
            Skill created = skillRepository.save(Skill.builder()
                    .name(trimmed)
                    .type(type != null ? type : SkillType.TECHNICAL)
                    .build());
            log.info("Added new skill '{}' to the catalogue", trimmed);
            return created;
        });
    }
}
