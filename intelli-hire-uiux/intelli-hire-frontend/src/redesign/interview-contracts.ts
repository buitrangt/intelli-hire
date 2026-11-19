export interface Interview {
  id: number;
  topic: string;
  difficulty?: string;
  status: string;
  created_at?: string;
  started_at?: string;
  ended_at?: string;
}
export interface InterviewPage {
  content: Interview[];
  total_pages: number;
}
export interface InterviewQuestion {
  question_id: string;
  question_text: string;
  question_order: number;
}
export interface InterviewAnswer {
  question_id: string;
  answer_text: string;
  submitted_at?: string;
}
export interface InterviewDetail extends Interview {
  questions: InterviewQuestion[];
  answers: InterviewAnswer[];
}
export const interviewLabels: Record<string, string> = {
  CREATED: 'Sẵn sàng', ACTIVE: 'Đang thực hiện', COMPLETED: 'Hoàn thành', EXPIRED: 'Hết hạn'
};
export const difficultyLabels: Record<string, string> = { EASY: 'Dễ', MEDIUM: 'Trung bình', HARD: 'Khó' };
export const interviewPath = (id: number | string) => '/interviews/sessions/' + encodeURIComponent(String(id));
export const interviewIsOpen = (status: string) => status === 'ACTIVE' || status === 'CREATED';

export function questionOrder(item: InterviewDetail): InterviewQuestion[] {
  return [...item.questions].sort((a, b) => a.question_order - b.question_order);
}
