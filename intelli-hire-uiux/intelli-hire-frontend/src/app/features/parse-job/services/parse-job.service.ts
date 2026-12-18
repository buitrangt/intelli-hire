import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../../core/services/api.service';
import { JobType, ParseJob } from '../../../core/models/parse-job.model';

@Injectable({ providedIn: 'root' })
export class ParseJobService {
  private readonly path = '/v1/parse-jobs';

  constructor(private api: ApiService) {}

  getByResume(resumeId: string): Observable<ParseJob> {
    return this.api.get<ParseJob>(`/v1/resumes/${resumeId}/parse-job`);
  }

  reparse(resumeId: string): Observable<ParseJob> {
    return this.api.post<ParseJob>(this.path, { resumeId, jobType: JobType.REPARSE });
  }

  getById(id: string): Observable<ParseJob> {
    return this.api.get<ParseJob>(`${this.path}/${id}`);
  }

  cancel(id: string): Observable<ParseJob> {
    return this.api.put<ParseJob>(`${this.path}/${id}/cancel`, {});
  }
}
