import {
  QuestionResponse,
  QuestionType,
  TagResponse,
  TopicResponse
} from '../../core/models/question.model';

export interface TopicOption {
  id: string;
  name: string;
}

export interface ActionCard {
  title: string;
  value: string;
  subtitle: string;
  detail: string;
  cta: string;
  route: string;
}

export const QUESTION_TYPE_OPTIONS = [
  QuestionType.TECHNICAL,
  QuestionType.CODING,
  QuestionType.BEHAVIORAL
] as const;

export const QUESTION_SORT_OPTIONS = [
  { label: 'Mới nhất', value: 'createdAt,desc' },
  { label: 'Cập nhật gần đây', value: 'lastUpdatedAt,desc' },
  { label: 'Văn bản câu hỏi A-Z', value: 'questionText,asc' },
  { label: 'Loại câu hỏi', value: 'questionType,asc' }
] as const;

const QUESTION_TYPE_LABELS: Record<string, string> = {
  [QuestionType.TECHNICAL]: 'Kỹ thuật',
  [QuestionType.CODING]: 'Lập trình',
  [QuestionType.BEHAVIORAL]: 'Hành vi'
};

export function formatQuestionType(type: QuestionType | string | null | undefined): string {
  if (!type) {
    return 'Không xác định';
  }

  const label = QUESTION_TYPE_LABELS[type.toLowerCase()];
  if (label) {
    return label;
  }

  return type
    .toLowerCase()
    .split('_')
    .map(part => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ');
}

export function formatBooleanLabel(value: boolean, positive = 'Đang hoạt động', negative = 'Ngừng hoạt động'): string {
  return value ? positive : negative;
}

export function formatDateTime(value: string | null | undefined): string {
  if (!value) {
    return 'Không có';
  }

  return new Date(value).toLocaleString('vi-VN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  });
}

export function formatTagList(tags: TagResponse[]): string {
  return tags.length ? tags.map(tag => tag.name).join(', ') : 'Không có thẻ';
}

/** Topics are flat (no parent/child): one option per topic, sorted by name. */
export function toTopicOptions(topics: TopicResponse[]): TopicOption[] {
  return topics
    .map(topic => ({ id: topic.id, name: topic.name }))
    .sort((a, b) => a.name.localeCompare(b.name, 'vi'));
}

/** The backend's `message` when it sent one (e.g. 409 "topic in use"), else the fallback. */
export function apiErrorMessage(error: unknown, fallback: string): string {
  const message = (error as { error?: { message?: unknown } } | null)?.error?.message;
  return typeof message === 'string' && message.trim() ? message : fallback;
}

export function buildTopicLookup(topics: TopicResponse[]): Map<string, TopicResponse> {
  return new Map(topics.map(topic => [topic.id, topic]));
}

export function createQuestionDuplicationDraft(question: QuestionResponse) {
  return {
    topic_id: question.topicId,
    difficulty_id: question.difficultyId,
    question_text: question.questionText,
    question_type: question.questionType,
    tag_ids: (question.tags ?? []).map(tag => tag.id),
    is_active: question.active
  };
}

/** id -> name for every topic of GET /v1/topics. */
export function buildTopicNameMap(topics: TopicResponse[]): Map<string, string> {
  return new Map(topics.map(topic => [topic.id, topic.name]));
}

export function parseListInput(raw: string): string[] {
  return raw
    .split('\n')
    .map(item => item.trim())
    .filter(Boolean);
}

export function getTopicName(topicId: string | null | undefined, topics: TopicOption[]): string {
  return topics.find(topic => topic.id === topicId)?.name ?? 'Chưa phân loại';
}
