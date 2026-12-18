import { ExperienceType } from './candidate-profile.model';

export const EXPERIENCE_TYPE_LABELS: Record<ExperienceType, string> = {
  WORK: 'Công việc',
  INTERNSHIP: 'Thực tập',
  PERSONAL_PROJECT: 'Dự án cá nhân'
};

export interface ResumeExperience extends ResumeExperienceRequest {
  id: string;
  resumeId: string;
  type: ExperienceType;
  updatedAt: string;
}

export interface ResumeExperienceRequest {
  company: string;
  title: string;
  startDate?: string | null;
  endDate?: string | null;
  current: boolean;
  type?: ExperienceType;
}
