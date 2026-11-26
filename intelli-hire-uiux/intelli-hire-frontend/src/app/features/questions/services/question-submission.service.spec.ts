import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { QuestionSubmissionService } from './question-submission.service';
import { QuestionType } from '../../../core/models/question.model';

describe('QuestionSubmissionService (question-service contract)', () => {
  let service: QuestionSubmissionService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(QuestionSubmissionService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('getSubmitted sends the status filter to the server', () => {
    service.getSubmitted(2, 20, 'REJECTED').subscribe();

    const req = httpMock.expectOne(r => r.url === '/api/v1/questions/submitted');
    expect(req.request.params.get('status')).toBe('REJECTED');
    expect(req.request.params.get('page')).toBe('2');
    req.flush({ success: true, data: { content: [], page: 2, size: 20, totalElements: 0, totalPages: 0 } });
  });

  it('getSubmitted without status asks for every status', () => {
    service.getSubmitted().subscribe();

    const req = httpMock.expectOne(r => r.url === '/api/v1/questions/submitted');
    expect(req.request.params.has('status')).toBeFalse();
    req.flush({ success: true, data: { content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 } });
  });

  it('submitMany posts the whole list to /bulk in one call', () => {
    const q = { topicId: 't', difficultyId: 'd', questionText: 'Q?', questionType: QuestionType.TECHNICAL, tagIds: [] };
    service.submitMany([q, { ...q, questionText: 'Q2?' }]).subscribe();

    const req = httpMock.expectOne('/api/v1/questions/bulk');
    expect(req.request.method).toBe('POST');
    expect(req.request.body.questions.length).toBe(2);
    req.flush({ success: true, data: [] });
  });

  it('resubmit sends the fixes with the status change', () => {
    service.resubmit('q1', { questionText: 'Clearer?' }).subscribe();

    const req = httpMock.expectOne('/api/v1/questions/q1/moderation-status');
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ questionText: 'Clearer?' });
    req.flush({ success: true, data: {} });
  });

  it('withdraw deletes through the owner endpoint, not the admin one', () => {
    service.withdraw('q1').subscribe();

    const req = httpMock.expectOne('/api/v1/questions/q1/submission');
    expect(req.request.method).toBe('DELETE');
    req.flush({ success: true, data: null });
  });
});
