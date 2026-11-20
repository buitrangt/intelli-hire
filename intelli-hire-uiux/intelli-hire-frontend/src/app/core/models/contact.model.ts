export interface ResumeContact extends ResumeContactRequest {
  id: string;
  resumeId: string;
  updatedAt: string;
}

export interface ResumeContactRequest {
  fullName?: string;
  email?: string;
  phone?: string;
  location?: string;
  linkedinUrl?: string;
}
