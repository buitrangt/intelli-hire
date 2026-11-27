import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { QuestionBankService } from './question-bank.service';
import { QuestionType } from '../../../core/models/question.model';

describe('QuestionBankService (question-service contract)', () => {
  let service: QuestionBankService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(QuestionBankService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('search sends camelCase filters, repeats tagIds and unwraps the camelCase page', () => {
    let total = -1;
    service.search({
      page: 1,
      size: 20,
      keyword: 'spring',
      topicId: 't1',
      difficultyId: '',
      type: QuestionType.CODING,
      tagIds: ['a', 'b']
    }).subscribe(page => (total = page.totalElements));

    const req = httpMock.expectOne(r => r.url === '/api/v1/questions/search');
    expect(req.request.params.get('page')).toBe('1');
    expect(req.request.params.get('size')).toBe('20');
    expect(req.request.params.get('keyword')).toBe('spring');
    expect(req.request.params.get('topicId')).toBe('t1');
    expect(req.request.params.has('difficultyId')).toBeFalse();
    expect(req.request.params.get('type')).toBe('coding');
    expect(req.request.params.getAll('tagIds')).toEqual(['a', 'b']);
    expect(req.request.params.has('sort')).toBeFalse();

    req.flush({ success: true, data: { content: [], page: 1, size: 20, totalElements: 42, totalPages: 3 } });
    expect(total).toBe(42);
  });

  it('getRubric surfaces a 404 so callers can treat it as "no rubric"', () => {
    let status = 0;
    service.getRubric('q1').subscribe({ error: err => (status = err.status) });

    httpMock.expectOne('/api/v1/questions/q1/rubric')
      .flush({ success: false, code: 'QUE_006' }, { status: 404, statusText: 'Not Found' });
    expect(status).toBe(404);
  });
});
