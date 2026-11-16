import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../../core/services/api.service';
import { GeneratePracticeRequest, PracticeQuestion } from '../../../core/models/job-description.model';

/**
 * Practice questions for a completed JD analysis: question service POST /v1/questions/generate with jdAnalysisId.
 * Nothing is saved. When the AI fails the questions come from the bank with fallback=true.
 */
@Injectable({ providedIn: 'root' })
export class JdPracticeService {
  constructor(private api: ApiService) {}

  generate(request: GeneratePracticeRequest): Observable<PracticeQuestion[]> {
    return this.api.post<PracticeQuestion[]>('/v1/questions/generate', {
      jdAnalysisId: request.jdAnalysisId,
      count: request.count,
      language: request.language || undefined
    });
  }
}
