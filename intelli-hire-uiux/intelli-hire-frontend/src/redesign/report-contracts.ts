import { HttpErrorResponse } from '@angular/common/http';
import { Api } from './api';

export interface ReportSummary {
  id: string;
  session_id: string;
  topic?: string;
  total_score?: number;
  max_score?: number;
  total_questions?: number;
  status: string;
  created_at: string;
}
export interface ReportPage {
  content: ReportSummary[];
  page: number;
  total_pages: number;
  total_elements: number;
}
export interface SkillScore {
  id: string;
  skill_name: string;
  score?: number;
  max_score?: number;
  question_count?: number;
  feedback?: string;
}
export interface QuestionScore {
  id: string;
  question_id: string;
  question_text?: string;
  answer_text?: string;
  score?: number;
  max_score?: number;
  feedback?: string;
  skill_name?: string;
}
export interface Report extends ReportSummary {
  summary?: string;
  roadmap_json?: unknown;
  skill_scores?: SkillScore[];
  question_scores?: QuestionScore[];
}
export interface SkillSummary {
  skill_name: string;
  average_score?: number;
  total_attempts?: number;
}
export interface ReportStats {
  total_sessions: number;
  average_score?: number;
  highest_score?: number;
  lowest_score?: number;
  top_skills?: SkillSummary[];
  weak_skills?: SkillSummary[];
}
export interface SkillProgress extends SkillSummary {
  id: string;
  latest_score?: number;
  score_trend?: number[];
  last_updated_at?: string;
}
export interface Grading {
  status: string;
  total_score?: number;
  max_score?: number;
  results?: QuestionScore[];
}
export const reportLabels: Record<string, string> = {
  PENDING: 'Đang xử lý', COMPLETED: 'Hoàn thành', FAILED: 'Thất bại'
};

export async function optionalResult<T>(api: Api, path: string): Promise<T | null> {
  try {
    return await api.request<T>('GET', path);
  } catch (error) {
    if (error instanceof HttpErrorResponse && error.status === 404) return null;
    throw error;
  }
}
