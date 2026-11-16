import { Injectable } from '@angular/core';
import { Observable, timer } from 'rxjs';
import { exhaustMap, take, takeWhile } from 'rxjs/operators';
import { ApiService } from '../../../core/services/api.service';
import {
  CreateJobDescriptionRequest,
  JobDescription,
  Page,
  UpdateJobDescriptionRequest
} from '../../../core/models/job-description.model';

/** Resume service /v1/job-descriptions. The AI parse runs in the background after create, upload, text edit or reparse. */
@Injectable({ providedIn: 'root' })
export class JobDescriptionService {
  private readonly path = '/v1/job-descriptions';

  constructor(private api: ApiService) {}

  list(page = 0, size = 20): Observable<Page<JobDescription>> {
    return this.api.get<Page<JobDescription>>(this.path, { page, size });
  }

  get(id: string): Observable<JobDescription> {
    return this.api.get<JobDescription>(`${this.path}/${id}`);
  }

  /** Pasted text, at most 30000 characters (JD_004 otherwise). */
  create(request: CreateJobDescriptionRequest): Observable<JobDescription> {
    return this.api.post<JobDescription>(this.path, request);
  }

  /** PDF or DOCX up to 5MB (JD_003 otherwise). */
  upload(file: File, title: string, companyName?: string): Observable<JobDescription> {
    const form = new FormData();
    form.append('file', file);
    form.append('title', title);
    if (companyName) {
      form.append('companyName', companyName);
    }
    return this.api.post<JobDescription>(`${this.path}/upload`, form);
  }

  update(id: string, request: UpdateJobDescriptionRequest): Observable<JobDescription> {
    return this.api.put<JobDescription>(`${this.path}/${id}`, request);
  }

  reparse(id: string): Observable<JobDescription> {
    return this.api.post<JobDescription>(`${this.path}/${id}/reparse`, {});
  }

  delete(id: string): Observable<void> {
    return this.api.delete<void>(`${this.path}/${id}`);
  }

  /** Emits each polled state while the parse is UPLOADED/PARSING and completes with the first other state. */
  pollUntilParsed(id: string, intervalMs = 2000, maxAttempts = 60): Observable<JobDescription> {
    return timer(0, intervalMs).pipe(
      take(maxAttempts),
      exhaustMap(() => this.get(id)),
      takeWhile(jd => jd.status === 'UPLOADED' || jd.status === 'PARSING', true)
    );
  }
}
