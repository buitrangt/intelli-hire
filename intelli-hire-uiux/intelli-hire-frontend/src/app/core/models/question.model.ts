/**
 * Question-service JSON is camelCase (except GET /v1/questions/random, which is snake_case for
 * interview-service). Question types are serialised lower-case; the API parses them case-insensitively.
 */
export enum QuestionType {
  TECHNICAL = 'technical',
  CODING = 'coding',
  BEHAVIORAL = 'behavioral'
}

export type QuestionModerationStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'ARCHIVED';

/** Question-service page: 0-based `page`, `size` clamped to 1..100, newest first. */
export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface TagResponse {
  id: string;
  name: string;
}

export interface TagRequest {
  name: string;
}

export interface TopicResponse {
  id: string;
  name: string;
  description: string | null;
  parent_id: string | null;
  order: number;
  is_active: boolean;
  created_at: string;
  last_updated_at: string;
}

export interface TopicTreeResponse {
  id: string;
  name: string;
  description: string | null;
  order: number;
  children: TopicTreeResponse[];
}

export interface TopicRequest {
  name: string;
  description: string;
  parent_id: string | null;
  order: number;
  is_active: boolean;
}

export interface DifficultyLevelResponse {
  id: string;
  name: string;
  weight: number;
  description: string | null;
}

export interface DifficultyLevelRequest {
  name: string;
  weight: number;
  description: string;
}

/**
 * The API returns ids only for topic and difficulty (no names): resolve names from
 * GET /v1/topics/tree and GET /v1/difficulties. Null fields are omitted from the JSON.
 */
export interface QuestionResponse {
  id: string;
  topicId: string;
  difficultyId: string;
  questionText: string;
  questionType: QuestionType;
  tags?: TagResponse[];
  active: boolean;
  status: QuestionModerationStatus;
  submittedBy?: string;
  submittedById?: string;
  rejectionReason?: string;
  createdAt: string;
  createdBy?: string;
  lastUpdatedAt?: string;
  lastUpdatedBy?: string;
}

export type QuestionDetail = QuestionResponse;

export interface QuestionRequest {
  topic_id: string;
  difficulty_id: string;
  question_text: string;
  question_type: QuestionType;
  tag_ids: string[];
  is_active: boolean;
}

export interface QuestionSearchParams {
  page?: number;
  size?: number;
  topicId?: string;
  difficultyId?: string;
  type?: QuestionType | '';
  tagIds?: string[];
  keyword?: string;
}

/** GET /v1/questions/{id}/rubric; 404 (QUE_006) means the question has no rubric yet. */
export interface RubricResponse {
  id: string;
  questionId: string;
  criteria: string;
  keywords?: string[];
  commonMistakes?: string[];
  hints?: string[];
  exampleAnswer?: string;
  maxScore: number;
  lastUpdatedAt?: string;
}

export interface RubricRequest {
  criteria: string;
  keywords: string[];
  example_answer: string;
  common_mistakes: string[];
  hints: string[];
  max_score: number;
}

export interface StudyArticleResponse {
  id: string;
  topic_id: string;
  topic_name: string;
  difficulty_id: string;
  difficulty_name: string;
  title: string;
  url: string;
  description: string;
  source: string;
  is_active: boolean;
}

export interface StudyArticleRequest {
  topic_id: string;
  difficulty_id: string;
  title: string;
  url: string;
  description: string;
  source: string;
  is_active: boolean;
}

export interface StudyArticleSearchParams {
  topicId?: string;
  difficultyId?: string;
  page?: number;
  size?: number;
}

/** Item of GET /v1/questions/random: snake_case on purpose (interview-service contract), no tags. */
export interface RandomQuestionResponse {
  id: string;
  question_text: string;
  question_type: QuestionType;
  topic_id?: string;
  difficulty_id?: string;
}

export interface RandomQuestionRequest {
  topic_id?: string;
  difficulty_id?: string;
  type?: QuestionType | '';
  tag_ids?: string[];
  count: number;
  exclude_ids?: string[];
}

export interface GenerateQuestionsFromResumeRequest {
  resume_id: string;
  count: number;
  question_type?: QuestionType | '';
  difficulty_name?: string;
  language?: string;
  focus_areas?: string[];
}

export interface GeneratedQuestionItemResponse {
  question_text: string;
  question_type: QuestionType | string;
  topic_id?: string | null;
  topic_name?: string | null;
  difficulty_id?: string | null;
  difficulty_name?: string | null;
  rationale?: string | null;
}

export interface GenerateQuestionsFromResumeResponse {
  resume_id: string;
  candidate_summary?: string | null;
  total_questions: number;
  generated_at?: string | null;
  questions: GeneratedQuestionItemResponse[];
}

export interface BulkImportRequest {
  questions: QuestionRequest[];
}

export interface BulkImportError {
  index: number;
  error: string;
}

export interface BulkImportResponse {
  total: number;
  created: number;
  failed: number;
  errors: BulkImportError[];
}
