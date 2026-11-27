import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../../core/services/api.service';
import {
  PageResponse,
  QuestionDetail,
  QuestionRequest,
  QuestionResponse,
  QuestionSearchParams,
  RubricRequest,
  RubricResponse
} from '../../../core/models/question.model';

@Injectable({ providedIn: 'root' })
export class QuestionBankService {
  private readonly path = '/v1/questions';

  constructor(private api: ApiService) {}

  /**
   * GET /v1/questions/search. Non-admins only get APPROVED, active questions; results are always
   * newest first (the API takes no sort param). `topicId` matches that exact topic, not its children.
   */
  search(params: QuestionSearchParams = {}): Observable<PageResponse<QuestionResponse>> {
    return this.api.get<PageResponse<QuestionResponse>>(`${this.path}/search`, {
      page: params.page ?? 0,
      size: params.size ?? 10,
      topicId: params.topicId,
      difficultyId: params.difficultyId,
      type: params.type,
      tagIds: params.tagIds,
      keyword: params.keyword
    });
  }

  getById(id: string): Observable<QuestionDetail> {
    return this.api.get<QuestionDetail>(`${this.path}/${id}`);
  }

  create(request: QuestionRequest): Observable<QuestionDetail> {
    return this.api.post<QuestionDetail>(this.path, request);
  }

  update(id: string, request: QuestionRequest): Observable<QuestionDetail> {
    return this.api.put<QuestionDetail>(`${this.path}/${id}`, request);
  }

  delete(id: string): Observable<void> {
    return this.api.delete<void>(`${this.path}/${id}`);
  }

  getRubric(id: string): Observable<RubricResponse> {
    return this.api.get<RubricResponse>(`${this.path}/${id}/rubric`);
  }

  createRubric(id: string, request: RubricRequest): Observable<RubricResponse> {
    return this.api.post<RubricResponse>(`${this.path}/${id}/rubric`, request);
  }

  updateRubric(id: string, request: RubricRequest): Observable<RubricResponse> {
    return this.api.put<RubricResponse>(`${this.path}/${id}/rubric`, request);
  }
}
