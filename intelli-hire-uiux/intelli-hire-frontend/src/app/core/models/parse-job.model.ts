export enum JobStatus {
  QUEUED = 'QUEUED',
  RUNNING = 'RUNNING',
  SUCCEEDED = 'SUCCEEDED',
  FAILED = 'FAILED',
  CANCELED = 'CANCELED'
}

export enum JobType {
  PARSE = 'PARSE',
  REPARSE = 'REPARSE',
  ANALYZE = 'ANALYZE'
}

export interface ParseJob {
  id: string;
  resumeId: string;
  status: JobStatus;
  jobType: JobType;
  progress: number;
  retryCount: number;
  errorMessage?: string;
  startedAt?: string;
  finishedAt?: string;
  updatedAt?: string;
}
