# Interview: AI questions from CV, optionally with a JD (design)

Date: 2026-11-22 · Branch: `fix/interview` · Size: small-to-medium change (3 pieces: FE form, interview service, one small resume-service endpoint)

## Intent and why
When creating an interview session with "AI personalised questions", the user picks a CV (required) and may also pick a JD (optional) so questions are based on both. Today this does not work at all: the FE sends `question_source`/`resume_id`, but interview-service ignores them (`CreateSessionRequest` only has topic/difficulty/questionCount; `createSession` always calls `getRandomQuestions` from the bank).

## Goals
- CV required, JD optional, in the "resume" question source.
- With a JD: questions generated from the CV-vs-JD analysis. Without: from the CV only.
- Generated questions are saved in the session (question-service does not persist them).
- Session remembers `resume_id` and `jd_analysis_id`.

## Non-goals / anti-goals
- No new CV-vs-JD analysis at session creation. Only already COMPLETED analyses are used.
- No change to question-service (already accepts `resumeId` XOR `jdAnalysisId` on `POST /questions/generate`, with bank fallback for JD when AI fails).
- Bank source keeps working exactly as today.
- Anti-goal: silently falling back to random bank questions when the user asked for CV/JD questions (that hides the bug being fixed).

## Constraints
- question-service accepts a JD only via a completed `jdAnalysisId` (a CV+JD pair). Hence the JD choice is limited to JDs already analysed with the selected CV.
- Ownership is enforced by resume-service through the forwarded `X-User-Id`.

## Approaches
- **A. Any CV + any parsed JD**: question-service takes `jobDescriptionId`, reads parsed JD requirements, AI compares. Needs changes in resume + question service; less targeted than an analysis. Future extension.
- **B. Only analysed CV/JD pairs (chosen, for now)**: reuse the analysis and existing question-service API. Fewest changes. Cost: user must analyse a JD first (on the JD page).

## Design (B)
**Frontend (`interview-create`)**: after the CV select, a JD select "Không dùng JD" + JDs that have a COMPLETED analysis with the chosen CV (shows title, company, match score). Changing the CV reloads the list. No analysed JD → hint text, session is still created from CV only. Request sends `jd_analysis_id` when a JD is chosen.

**Resume-service**: one new endpoint listing a CV's COMPLETED analyses (analysis id, JD title, company, match score), owner-checked, so the FE does not call each JD one by one.

**Interview-service**: `CreateSessionRequest` gets `question_source`, `resume_id`, `jd_analysis_id`, `question_type`, `language`, `difficulty_name`. For source `resume`: call `POST /questions/generate` (with `jdAnalysisId` if present, else `resumeId`; forward `X-User-Id`), store the returned questions as `QuestionLog` rows, save `resume_id` / `jd_analysis_id` on the session (Flyway migration). For source `bank`: unchanged. If generation fails, no session is left behind and the user sees a clear error.

## Left to the builder
Exact endpoint path/DTO names in resume-service, handling of `QuestionLog.questionId` for generated (not-in-bank) questions, error codes, tests.
