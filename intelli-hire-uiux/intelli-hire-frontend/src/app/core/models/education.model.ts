export interface ResumeEducation extends ResumeEducationRequest {
  id: string;
  resumeId: string;
  updatedAt: string;
}

export interface ResumeEducationRequest {
  school: string;
  degree?: string;
  field?: string;
  startYear?: number | null;
  endYear?: number | null;
}
