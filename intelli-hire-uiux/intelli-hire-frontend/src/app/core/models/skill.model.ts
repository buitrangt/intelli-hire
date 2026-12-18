import { CodeLevel, ProfileSignals, SeniorityLevel, TopSkill } from './candidate-profile.model';

export type SkillType = 'TECHNICAL' | 'TOOL' | 'SOFT';

export const SKILL_TYPE_LABELS: Record<SkillType, string> = {
  TECHNICAL: 'Kỹ thuật',
  TOOL: 'Công cụ',
  SOFT: 'Kỹ năng mềm'
};

export interface Skill {
  id: string;
  name: string;
  category?: string;
  type: SkillType;
  aliases?: string[];
}

export interface ResumeSkill {
  id: string;
  resumeId: string;
  skillId: string;
  skillName: string;
  skillType: SkillType;
  proficiencyLevel?: ProficiencyLevel | null;
  yearsExperience?: number | null;
  confidenceScore?: number | null;
  primary: boolean;
  updatedAt: string;
}

export interface ResumeSkillRequest {
  skillId?: string;
  skillName?: string;
  skillType?: SkillType;
  proficiencyLevel?: ProficiencyLevel | null;
  yearsExperience?: number | null;
  primary: boolean;
}

export enum ProficiencyLevel {
  BEGINNER = 'BEGINNER',
  INTERMEDIATE = 'INTERMEDIATE',
  ADVANCED = 'ADVANCED',
  EXPERT = 'EXPERT'
}

export interface ResumeSkillProfile {
  id: string;
  resumeId: string;
  topSkills: TopSkill[];
  yearsEstimated: number;
  seniority: SeniorityLevel;
  summary?: string;
  practiceMonths: number;
  codeLevel?: CodeLevel;
  codeLevelReason?: string;
  signals: ProfileSignals;
  updatedAt: string;
}

export interface UpdateSkillProfileRequest {
  summary?: string;
  seniority?: SeniorityLevel;
}
