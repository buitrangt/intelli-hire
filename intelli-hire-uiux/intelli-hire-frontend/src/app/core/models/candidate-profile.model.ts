// Matches the resume service JSON (camelCase): GET /v1/resumes/{id}/profile.
// One-call digest of a parsed CV, without contact data (name, email, phone).
import { ClaimCheck } from './resume-review.model';

export type SeniorityLevel = 'INTERN' | 'JUNIOR' | 'MID' | 'SENIOR' | 'LEAD' | 'PRINCIPAL';
export type CodeLevel = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED';
export type ExperienceType = 'WORK' | 'INTERNSHIP' | 'PERSONAL_PROJECT';

export interface TopSkill {
  skillId: string;
  name: string;
  type: string;
  category: string;
  score: number;
}

export interface ProfileSkill {
  name: string;
  type: string;
  category: string;
  proficiencyLevel: string | null;
  yearsExperience: number | null;
  confidence: number | null;
  primary: boolean;
  evidence: string | null;
}

export interface ProfileExperience {
  company: string;
  title: string;
  type: ExperienceType;
  startDate: string | null;
  endDate: string | null;
  current: boolean;
}

export interface ProfileEducation {
  school: string;
  degree: string | null;
  field: string | null;
  startYear: number | null;
  endYear: number | null;
}

export interface ProfileSignals {
  experienceCount: number;
  projectCount: number;
  educationCount: number;
  skillCount: number;
  technicalSkillCount: number;
  primarySkillCount: number;
  currentlyWorking: boolean;
  /** Number of skills per catalogue category. */
  categories: Record<string, number>;
}

export interface ReviewDigest {
  overallScore: number;
  weaknesses: string[];
  claimChecks: ClaimCheck[];
}

export interface CandidateProfile {
  resumeId: string;
  title: string;
  seniority: SeniorityLevel;
  yearsEstimated: number;
  practiceMonths: number;
  /** Null when the CV links no readable GitHub code. */
  codeLevel: CodeLevel | null;
  codeLevelReason: string | null;
  summary: string | null;
  topSkills: TopSkill[];
  skills: ProfileSkill[];
  experiences: ProfileExperience[];
  educations: ProfileEducation[];
  signals: ProfileSignals;
  /** Null until the user generates a review. */
  review: ReviewDigest | null;
}
