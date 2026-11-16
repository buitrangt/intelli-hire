// Matches the resume service JSON (camelCase): GET /v1/resumes/{id}/review and POST .../review/generate.

/** score 0-10. */
export interface SectionScore {
  score: number;
  feedback: string;
}

export interface ReviewSections {
  contact: SectionScore;
  experience: SectionScore;
  education: SectionScore;
  skills: SectionScore;
  presentation: SectionScore;
}

export type ClaimVerdict = 'CONFIRMED' | 'PARTLY' | 'NOT_FOUND';

/** One CV claim checked against the linked GitHub repo's code. */
export interface ClaimCheck {
  claim: string;
  repo: string;
  verdict: ClaimVerdict;
  evidence: string;
}

export interface ResumeReview {
  id: string;
  resumeId: string;
  overallScore: number;
  sections: ReviewSections;
  strengths: string[];
  weaknesses: string[];
  priorityActions: string[];
  /** Empty when the CV links no GitHub repo. */
  claimChecks: ClaimCheck[];
  createdAt: string;
  updatedAt: string;
}
