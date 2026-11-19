export type JdStatus = 'UPLOADED' | 'PARSING' | 'PARSED' | 'FAILED' | 'DELETED';
export type AnalysisStatus = 'QUEUED' | 'RUNNING' | 'COMPLETED' | 'FAILED';

interface SkillRequirement { name: string; minYears?: number }
export interface JobDescription {
  id: string;
  title: string;
  companyName?: string;
  sourceType: 'TEXT' | 'FILE';
  rawText?: string;
  originalName?: string;
  textTruncated: boolean;
  status: JdStatus;
  errorMessage?: string;
  updatedAt: string;
  requirements?: {
    roleTitle?: string;
    seniority?: string;
    mustHaveSkills?: SkillRequirement[];
    niceToHaveSkills?: SkillRequirement[];
  };
}

export interface JobAnalysis {
  id: string;
  jobDescriptionId: string;
  resumeId: string;
  status: AnalysisStatus;
  matchScore?: number;
  matchedSkills?: { skill: string; evidence?: string }[];
  missingSkills?: { skill: string; required: boolean }[];
  weakSkills?: { skill: string; reason?: string }[];
  practicePlan?: { skill: string; topic?: string; reason?: string; priority: number }[];
  summary?: string;
  errorMessage?: string;
  createdAt: string;
}

export interface GeneratedQuestion {
  questionText: string;
  questionType: string;
  topicName?: string;
  difficultyName?: string;
  rationale?: string;
  skill?: string;
  hints?: string[];
  fallback: boolean;
}

export const jdStatus: Record<JdStatus | AnalysisStatus, string> = {
  UPLOADED: 'Chờ đọc', PARSING: 'Đang đọc', PARSED: 'Đã đọc',
  QUEUED: 'Chờ phân tích', RUNNING: 'Đang phân tích', COMPLETED: 'Đã phân tích',
  FAILED: 'Thất bại', DELETED: 'Đã xoá'
};

export const jdPath = (id: string) => '/job-descriptions/' + encodeURIComponent(id);
export const analysisPath = (id: string) => '/jd-analyses/' + encodeURIComponent(id);
export const reading = (status?: JdStatus) => status === 'UPLOADED' || status === 'PARSING';
export const analyzing = (status?: AnalysisStatus) => status === 'QUEUED' || status === 'RUNNING';
