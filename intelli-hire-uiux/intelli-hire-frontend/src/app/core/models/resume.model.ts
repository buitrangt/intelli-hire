/** Derived by the resume service from the CV's file and parse job on every read. */
export enum ResumeStatus {
  NO_FILE = 'NO_FILE',
  UPLOADED = 'UPLOADED',
  PARSING = 'PARSING',
  COMPLETED = 'COMPLETED',
  FAILED = 'FAILED',
  DELETED = 'DELETED'
}

export interface Resume {
  id: string;
  title: string;
  status: ResumeStatus;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CreateResumeRequest {
  title: string;
}

export interface UpdateResumeRequest {
  title: string;
}
