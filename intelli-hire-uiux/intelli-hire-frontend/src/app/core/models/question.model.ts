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

/** GET /v1/topics: active topics only, flat (no parent/child). */
export interface TopicResponse {
  id: string;
  name: string;
  description: string | null;
  order: number;
  active: boolean;
  /** Never sent by the API (it sends `active`); still read by interview-create. */
  is_active?: boolean;
}

export interface TopicRequest {
  name: string;
  description: string;
  order: number;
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
 * The API returns the topic name but only the difficulty id: resolve difficulty names from
 * GET /v1/difficulties. Null fields are omitted from the JSON.
 */
export interface QuestionResponse {
  id: string;
  topicId: string;
  topicName?: string;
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

/** Body of POST / PUT /v1/questions: question-service reads camelCase and ignores anything else. */
export interface QuestionRequest {
  /** An existing topic; or leave it out and send topicName. */
  topicId?: string;
  /** A typed topic: the service reuses the topic with that name (any case) or creates it. */
  topicName?: string;
  difficultyId: string;
  questionText: string;
  questionType: QuestionType;
  tagIds: string[];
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
  exampleAnswer: string;
  commonMistakes: string[];
  hints: string[];
  maxScore: number;
}

/** Ids only (no names): resolve them from the loaded topics and difficulties. */
export interface StudyArticleResponse {
  id: string;
  topicId: string;
  difficultyId?: string;
  title: string;
  url: string;
  source?: string;
  createdAt?: string;
  lastUpdatedAt?: string;
}

export interface StudyArticleRequest {
  topicId: string;
  /** Optional. */
  difficultyId?: string;
  title: string;
  url: string;
  source?: string;
}

export interface StudyArticleSearchParams {
  topicId?: string;
  difficultyId?: string;
  page?: number;
  size?: number;
}
