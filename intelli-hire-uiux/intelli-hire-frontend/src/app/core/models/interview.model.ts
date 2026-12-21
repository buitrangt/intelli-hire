// =============================================
// Interview Session — Domain Models
// Backend: intelli-hire-interviews (port 8083)
// =============================================

export enum SessionStatus {
  CREATED = 'CREATED',
  ACTIVE = 'ACTIVE',
  COMPLETED = 'COMPLETED',
  EXPIRED = 'EXPIRED'
}

export enum Difficulty {
  JUNIOR = 'junior',
  MID = 'mid',
  SENIOR = 'senior'
}

// REST Response DTOs — backend dùng global SNAKE_CASE Jackson
export interface InterviewSession {
  id: number;
  topic: string;
  difficulty: Difficulty;
  status: SessionStatus;
  started_at: string | null;
  ended_at: string | null;
  created_at: string;
}

export interface QuestionLogDto {
  question_id: string;
  question_text: string;
  question_order: number;
}

export interface AnswerDto {
  question_id: string;
  answer_text: string;
  submitted_at: string;
}

export interface InterviewSessionDetail extends InterviewSession {
  /** "en" | "vi"; absent on older sessions (Vietnamese). */
  language?: string | null;
  questions: QuestionLogDto[];
  answers: AnswerDto[];
}

// REST Request DTOs
export interface CreateSessionRequest {
  topic: string;
  /** Bank source only; a CV session takes its level from the CV. */
  difficulty?: Difficulty;
  difficulty_id?: string;
  topic_id?: string;
  question_source?: 'bank' | 'resume';
  resume_id?: string;
  /** Optional: a COMPLETED CV-vs-JD analysis of resume_id; questions then use both. */
  jd_analysis_id?: string;
  question_type?: string;
  difficulty_name?: string;
  language?: string;
  focus_areas?: string[];
  question_count: number;
}

export interface SubmitAnswerRequest {
  questionId: number;
  answerText: string;
}

// WebSocket Message DTOs
// NOTE: backend dùng global SNAKE_CASE Jackson → tất cả field là snake_case
export type WsMessageType = 'QUESTION' | 'FEEDBACK' | 'SESSION_END' | 'ERROR';

/** What the candidate sees for one answer besides the score (all parts optional: older answers have none). */
export interface AnswerEvaluation {
  /** Language the evaluation is written in ("en" | "vi"); the labels around it follow it. */
  language?: string | null;
  /** 2-5 words, e.g. "Đúng hướng, còn thiếu". */
  headline?: string | null;
  /** Rubric ratings, each 0-10; the score is their weighted sum (40/20/15/15/10). Older answers only have the last three. */
  criteria?: {
    correctness?: number | null; completeness?: number | null;
    structure?: number | null; specificity?: number | null; delivery?: number | null;
  } | null;
  improvements?: string[] | null;
  /** Only for answers too weak to coach (empty, too short, off topic). */
  tips?: string[] | null;
  sample?: { direct?: string | null; reasoning?: string | null; example?: string | null; fit?: string | null } | null;
}

export interface QuestionMessage {
  type: WsMessageType;
  question_id: string | null;
  question_text: string | null;
  question_order: number | null;
  total_questions: number | null;
  /** FEEDBACK: the grade of the answer just given. */
  score?: number | null;
  max_score?: number | null;
  feedback?: string | null;
  sample_answer?: string | null;
  evaluation?: AnswerEvaluation | null;
  /** FEEDBACK: the answer could not be graded now; it is graded when the session ends. */
  grading_failed?: boolean | null;
}

export interface AnswerMessage {
  question_id: string;
  answer_text: string;
}

// Pagination wrapper (matches BaseResponse<Page<T>> từ backend — SNAKE_CASE global Jackson)
export interface PageResponse<T> {
  content: T[];
  total_elements: number;
  total_pages: number;
  number: number;
  size: number;
}
