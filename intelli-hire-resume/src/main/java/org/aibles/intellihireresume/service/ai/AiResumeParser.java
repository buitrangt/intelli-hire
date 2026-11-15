package org.aibles.intellihireresume.service.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.dto.ai.ParsedResume;
import org.aibles.intellihireresume.entity.Skill;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.repository.SkillRepository;
import org.springframework.stereotype.Service;

/** Sends the CV text to the AI and reads the answer back as a ParsedResume. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiResumeParser {

    /** Keeps the prompt (and the bill) bounded; a real CV is far shorter. */
    static final int MAX_CV_CHARS = 20_000;
    static final int MAX_CATALOGUE_NAMES = 300;

    static final String SYSTEM_PROMPT = """
            You extract structured data from a CV (resume). The CV may be in Vietnamese or English.
            Reply with ONE JSON object and nothing else, exactly in this shape:
            {
              "contact": {"fullName": str|null, "email": str|null, "phone": str|null, "location": str|null, "linkedinUrl": str|null},
              "experiences": [{"company": str, "title": str, "startDate": "YYYY-MM"|"YYYY"|null, "endDate": "YYYY-MM"|"YYYY"|null, "current": bool}],
              "educations": [{"school": str, "degree": str|null, "field": str|null, "startYear": int|null, "endYear": int|null}],
              "skills": [{"name": str, "type": "TECHNICAL"|"TOOL"|"SOFT", "proficiencyLevel": "BEGINNER"|"INTERMEDIATE"|"ADVANCED"|"EXPERT"|null,
                          "yearsExperience": number|null, "confidence": number, "evidence": str|null, "primary": bool}],
              "summary": str|null
            }
            Rules:
            - Only use what the CV says. Use null when something is not there. Never invent companies, dates or skills.
            - "current": true only when the CV says the job is ongoing (e.g. "present", "hiện tại"); then endDate is null.
            - Skills: list EVERY skill the candidate has: each item of the skills section (programming concepts,
              engines, frameworks, libraries, tools, IDEs, soft skills) AND the languages/technologies used in the
              experience and project descriptions (e.g. a Unity project implies C#). The catalogue is NOT a limit:
              most CVs have skills that are not in it, include them too.
            - Skill names: when a skill is in the catalogue, use the catalogue name exactly ("ReactJS" -> "React",
              "Unity Engine" -> "Unity"). Otherwise use a short standard name ("Object Pooling", "DOTween").
              One skill per item: split lists ("Rider, Visual Studio" -> two skills); no duplicates.
            - confidence: 0.0-1.0, how clearly the CV shows the skill (listed only ~0.5, used in a described project ~0.9).
            - evidence: a short quote from the CV (max 200 characters) that shows the skill, or null.
            - primary: true for at most 5 skills that are the candidate's main skills.
            - summary: 2-3 sentences in the CV's language about the candidate's profile.
            """;

    private final AiProvider aiProvider;
    private final SkillRepository skillRepository;
    private final ObjectMapper objectMapper;

    public ParsedResume parse(String rawText) {
        String answer = aiProvider.completeJson(SYSTEM_PROMPT, userPrompt(rawText));
        try {
            ParsedResume parsed = objectMapper.readValue(answer, ParsedResume.class);
            if (parsed == null) {
                throw new BaseException(ErrorCode.AI_003);
            }
            return parsed;
        } catch (JsonProcessingException e) {
            log.warn("AI answer is not valid ParsedResume JSON: {}", e.getOriginalMessage());
            throw new BaseException(ErrorCode.AI_003);
        }
    }

    String userPrompt(String rawText) {
        List<String> catalogue = skillRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(Skill::getName)
                .limit(MAX_CATALOGUE_NAMES)
                .toList();
        String cv = rawText.length() > MAX_CV_CHARS ? rawText.substring(0, MAX_CV_CHARS) : rawText;
        return "Skill catalogue: " + String.join(", ", catalogue) + "\n\nCV text:\n<<<\n" + cv + "\n>>>";
    }
}
