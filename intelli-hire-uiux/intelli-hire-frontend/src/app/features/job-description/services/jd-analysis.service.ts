import { Injectable } from '@angular/core';
import { Observable, throwError, timer } from 'rxjs';
import { exhaustMap, take, takeWhile } from 'rxjs/operators';
import { ApiService } from '../../../core/services/api.service';
import { CompletedJdAnalysis, JdAnalysis } from '../../../core/models/job-description.model';

/** Poll every 2s for at most ~2 minutes (plan phase 7). */
export const POLL_INTERVAL_MS = 2000;
export const POLL_MAX_ATTEMPTS = 60;

/** Emitted as an error when the analysis is still running after POLL_MAX_ATTEMPTS polls. */
export class AnalysisTimeoutError extends Error {
  constructor() {
    super('JD analysis did not finish in time');
  }
}

export function isAnalysisDone(a: JdAnalysis): boolean {
  return a.status === 'COMPLETED' || a.status === 'FAILED';
}

/** Resume service CV-vs-JD analyses. */
@Injectable({ providedIn: 'root' })
export class JdAnalysisService {
  constructor(private api: ApiService) {}

  /** Queues an analysis (JD_002 when the JD is not parsed, JD_005 when the CV has no text). */
  create(jobDescriptionId: string, resumeId: string): Observable<JdAnalysis> {
    return this.api.post<JdAnalysis>(`/v1/job-descriptions/${jobDescriptionId}/analyses`, { resumeId });
  }

  /** Newest first. */
  listForJobDescription(jobDescriptionId: string): Observable<JdAnalysis[]> {
    return this.api.get<JdAnalysis[]>(`/v1/job-descriptions/${jobDescriptionId}/analyses`);
  }

  /** The COMPLETED analyses of one CV (newest first), with JD title, company and match score. */
  listCompletedForResume(resumeId: string): Observable<CompletedJdAnalysis[]> {
    return this.api.get<CompletedJdAnalysis[]>(`/v1/resumes/${resumeId}/jd-analyses/completed`);
  }

  get(analysisId: string): Observable<JdAnalysis> {
    return this.api.get<JdAnalysis>(`/v1/jd-analyses/${analysisId}`);
  }

  /**
   * Emits every polled state and completes with the COMPLETED or FAILED one;
   * errors with AnalysisTimeoutError when it is still QUEUED/RUNNING after the last attempt.
   */
  poll(analysisId: string, intervalMs = POLL_INTERVAL_MS, maxAttempts = POLL_MAX_ATTEMPTS): Observable<JdAnalysis> {
    return timer(0, intervalMs).pipe(
      take(maxAttempts + 1),
      // exhaustMap: a slow GET is never cancelled by the next tick; that tick is skipped instead.
      exhaustMap(attempt => attempt >= maxAttempts
        ? throwError(() => new AnalysisTimeoutError())
        : this.get(analysisId)),
      takeWhile(a => !isAnalysisDone(a), true)
    );
  }
}
