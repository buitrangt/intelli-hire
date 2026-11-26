import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../../core/services/api.service';
import {
  PageResponse,
  QuestionModerationStatus,
  QuestionRequest,
  QuestionResponse
} from '../../../core/models/question.model';

/** A user sends at most this many questions in one submission (question-service QuestionController.MAX_USER_BULK). */
export const MAX_SUBMISSION_SIZE = 20;

/** Fields a user may change when resubmitting a rejected question; anything left out stays as it was. */
export type ResubmitChanges = Partial<QuestionRequest>;

/** The caller's own questions: submit a list, follow moderation, fix and resubmit, withdraw. */
@Injectable({ providedIn: 'root' })
export class QuestionSubmissionService {
  private readonly path = '/v1/questions';

  constructor(private api: ApiService) {}

  getSubmitted(page = 0, size = 20, status?: QuestionModerationStatus): Observable<PageResponse<QuestionResponse>> {
    return this.api.get<PageResponse<QuestionResponse>>(`${this.path}/submitted`, { page, size, status });
  }

  /** All-or-nothing: either every question is created as PENDING or none is. */
  submitMany(questions: QuestionRequest[]): Observable<QuestionResponse[]> {
    return this.api.post<QuestionResponse[]>(`${this.path}/bulk`, { questions });
  }

  /** REJECTED -> PENDING with the fixes applied in the same call. */
  resubmit(id: string, changes: ResubmitChanges = {}): Observable<QuestionResponse> {
    return this.api.patch<QuestionResponse>(`${this.path}/${id}/moderation-status`, changes);
  }

  /** Deletes a PENDING or REJECTED question for good. */
  withdraw(id: string): Observable<void> {
    return this.api.delete<void>(`${this.path}/${id}/submission`);
  }
}
