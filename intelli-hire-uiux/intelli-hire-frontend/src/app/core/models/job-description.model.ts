// Matches the resume service JSON (camelCase): /v1/job-descriptions and /v1/jd-analyses,
// and question service POST /v1/questions/generate with jdAnalysisId.

export type JdStatus = 'UPLOADED' | 'PARSING' | 'PARSED' | 'FAILED' | 'DELETED';
export type JdSourceType = 'TEXT' | 'FILE';
export type JdAnalysisStatus = 'QUEUED' | 'RUNNING' | 'COMPLETED' | 'FAILED';
export type PracticeQuestionType = 'technical' | 'behavioral' | 'coding';
export type PracticeDifficulty = 'EASY' | 'MEDIUM' | 'HARD';

export interface SkillRequirement {
  name: string;
  /** Null when the JD gives no number. */
  minYears?: number | null;
}

export interface JdRequirements {
  roleTitle?: string | null;
  /** INTERN | JUNIOR | MID | SENIOR | LEAD, or null when the JD does not say. */
  seniority?: string | null;
  mustHaveSkills: SkillRequirement[];
  niceToHaveSkills: SkillRequirement[];
  responsibilities: string[];
  domain?: string | null;
  language?: string | null;
}

export interface JobDescription {
  id: string;
  title: string;
  companyName?: string | null;
  sourceType: JdSourceType;
  /** Only on GET /job-descriptions/{id}; the list leaves it out. */
  rawText?: string;
  /** An uploaded file had more than 30000 characters and the end was cut off. */
  textTruncated: boolean;
  fileType?: 'PDF' | 'DOCX' | null;
  originalName?: string | null;
  status: JdStatus;
  /** Null until the AI parse succeeds. */
  requirements?: JdRequirements | null;
  errorMessage?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface CreateJobDescriptionRequest {
  title: string;
  companyName?: string;
  rawText: string;
}

export interface UpdateJobDescriptionRequest {
  title: string;
  companyName?: string;
  /** Omit to keep the text; a changed text is parsed again. */
  rawText?: string;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface MatchedSkill {
  skill: string;
  evidence?: string | null;
}

export interface MissingSkill {
  skill: string;
  /** True for a must-have skill of the JD. */
  required: boolean;
}

export interface WeakSkill {
  skill: string;
  reason?: string | null;
}

export interface PracticeItem {
  skill: string;
  topic?: string | null;
  /** 1 (first) to 5. */
  priority: number;
  reason?: string | null;
  questionTypes: PracticeQuestionType[];
  difficulty: PracticeDifficulty;
}

export interface JdAnalysis {
  id: string;
  jobDescriptionId: string;
  resumeId: string;
  status: JdAnalysisStatus;
  /** 0-100, only when COMPLETED. */
  matchScore?: number | null;
  matchedSkills: MatchedSkill[];
  missingSkills: MissingSkill[];
  weakSkills: WeakSkill[];
  practicePlan: PracticeItem[];
  summary?: string | null;
  aiModel?: string | null;
  errorMessage?: string | null;
  startedAt?: string | null;
  finishedAt?: string | null;
  createdAt: string;
  updatedAt: string;
}

/** One COMPLETED analysis of a CV with its JD's title (GET /resumes/{id}/jd-analyses/completed). */
export interface CompletedJdAnalysis {
  analysisId: string;
  jobDescriptionId: string;
  jobTitle: string;
  companyName?: string | null;
  matchScore?: number | null;
  finishedAt?: string | null;
}

export interface GeneratePracticeRequest {
  jdAnalysisId: string;
  /** 1-20. */
  count: number;
  language?: string;
}

/** One question from POST /v1/questions/generate (not saved). */
export interface PracticeQuestion {
  questionText: string;
  questionType: string;
  topicId?: string | null;
  topicName?: string | null;
  difficultyId?: string | null;
  difficultyName?: string | null;
  rationale?: string | null;
  keywords?: string[];
  /** The practice-plan skill this question trains. */
  skill?: string | null;
  /** Rubric hints of a bank question (fallback only). */
  hints?: string[];
  /** Bank question id (fallback only). */
  questionId?: string | null;
  /** True when the AI failed and the question comes from the approved bank. */
  fallback: boolean;
}
