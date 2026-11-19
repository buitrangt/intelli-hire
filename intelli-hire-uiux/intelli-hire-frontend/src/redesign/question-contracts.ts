import { Api } from './api';

export interface NamedOption { id: string; name: string }
export interface QuestionPage {
  content: Question[];
  page: number;
  totalPages: number;
  totalElements: number;
}
export interface Question {
  id: string;
  questionText: string;
  questionType: string;
  topicId: string;
  difficultyId: string;
  tags?: NamedOption[];
  status: string;
  submittedBy?: string;
  submittedById?: string;
  rejectionReason?: string;
  createdAt: string;
  active: boolean;
}
export interface Rubric {
  criteria: string;
  exampleAnswer?: string;
  maxScore?: number;
  keywords?: string[];
  commonMistakes?: string[];
  hints?: string[];
}
export interface QuestionCatalogues {
  topics: NamedOption[];
  difficulties: NamedOption[];
  tags: NamedOption[];
}

export const emptyCatalogues: QuestionCatalogues = { topics: [], difficulties: [], tags: [] };
export const questionKinds = [
  { id: 'technical', name: 'Kỹ thuật' },
  { id: 'behavioral', name: 'Hành vi' },
  { id: 'coding', name: 'Lập trình' }
];
export const questionStatuses: Record<string, string> = {
  PENDING: 'Chờ duyệt', APPROVED: 'Đã duyệt', REJECTED: 'Bị từ chối', ARCHIVED: 'Đã lưu trữ'
};
export const questionPath = (id: string) => '/questions/' + encodeURIComponent(id);
export const optionName = (items: NamedOption[], id: string) => items.find(item => item.id === id)?.name ?? '—';
export const questionKind = (value: string) => optionName(questionKinds, value.toLowerCase());

export async function loadCatalogues(api: Api): Promise<QuestionCatalogues> {
  const [topics, difficulties, tags] = await Promise.all([
    api.request<NamedOption[]>('GET', '/topics'),
    api.request<NamedOption[]>('GET', '/difficulties'),
    api.request<NamedOption[]>('GET', '/tags')
  ]);
  return { topics, difficulties, tags };
}
