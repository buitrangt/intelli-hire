import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';
import { InterviewCreateComponent } from './interview-create.component';

describe('InterviewCreateComponent (CV + optional JD)', () => {
  let fixture: ComponentFixture<InterviewCreateComponent>;
  let component: InterviewCreateComponent;
  let http: HttpTestingController;

  const resumes = [
    { id: 'r1', title: 'CV Java', status: 'COMPLETED', active: true, createdAt: '', updatedAt: '' },
    { id: 'r2', title: 'CV Go', status: 'COMPLETED', active: true, createdAt: '', updatedAt: '' }
  ];
  const completedUrl = (id: string) => `/api/v1/resumes/${id}/jd-analyses/completed`;
  const analysesOf = (id: string) => [
    { analysisId: `a-${id}`, jobDescriptionId: 'jd1', jobTitle: 'Backend Dev', companyName: 'FPT', matchScore: 72 }
  ];

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [InterviewCreateComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideNoopAnimations(), provideRouter([])]
    });
    fixture = TestBed.createComponent(InterviewCreateComponent);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    http.expectOne({ url: '/api/v1/resumes', method: 'GET' }).flush({ success: true, data: resumes });
    http.expectOne({ url: '/api/v1/topics', method: 'GET' }).flush({ success: true, data: [] });
    http.expectOne({ url: '/api/v1/difficulties', method: 'GET' }).flush({ success: true, data: [] });
    component.setSource('resume');
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  it('loads completed analyses when a CV is chosen', () => {
    component.form.patchValue({ resume_id: 'r1' });

    http.expectOne({ url: completedUrl('r1'), method: 'GET' }).flush({ success: true, data: analysesOf('r1') });

    expect(component.jdAnalyses.length).toBe(1);
    expect(component.jdAnalyses[0].jobTitle).toBe('Backend Dev');
    expect(component.loadingJd).toBeFalse();
  });

  it('resets jd_analysis_id and reloads the list when the CV changes', () => {
    component.form.patchValue({ resume_id: 'r1' });
    http.expectOne(completedUrl('r1')).flush({ success: true, data: analysesOf('r1') });
    component.form.patchValue({ jd_analysis_id: 'a-r1' });

    component.form.patchValue({ resume_id: 'r2' });

    expect(component.form.value.jd_analysis_id).toBe('');
    http.expectOne(completedUrl('r2')).flush({ success: true, data: [] });
    expect(component.jdAnalyses).toEqual([]);
  });

  it('shows a hint and keeps the JD empty when the CV has no completed analysis', () => {
    component.form.patchValue({ resume_id: 'r1' });
    http.expectOne(completedUrl('r1')).flush({ success: true, data: [] });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Chưa có JD nào được phân tích với CV này');
    expect(component.form.value.jd_analysis_id).toBe('');
  });

  it('submit sends jd_analysis_id only when a JD is chosen', () => {
    component.form.patchValue({ resume_id: 'r1' });
    http.expectOne(completedUrl('r1')).flush({ success: true, data: analysesOf('r1') });
    component.form.patchValue({ jd_analysis_id: 'a-r1' });

    component.submit();
    const withJd = http.expectOne({ url: '/api/v1/interviews/sessions', method: 'POST' });
    expect(withJd.request.body.question_source).toBe('resume');
    expect(withJd.request.body.resume_id).toBe('r1');
    expect(withJd.request.body.jd_analysis_id).toBe('a-r1');
    withJd.flush({ success: true, data: { id: 1 } });
  });

  it('submit omits jd_analysis_id for "Không dùng JD"', () => {
    component.form.patchValue({ resume_id: 'r1' });
    http.expectOne(completedUrl('r1')).flush({ success: true, data: analysesOf('r1') });

    component.submit();
    const withoutJd = http.expectOne({ url: '/api/v1/interviews/sessions', method: 'POST' });
    expect(withoutJd.request.body.resume_id).toBe('r1');
    expect('jd_analysis_id' in withoutJd.request.body).toBeFalse();
    withoutJd.flush({ success: true, data: { id: 2 } });
  });

  it('has no difficulty select in CV mode and sends no difficulty (level comes from the CV)', () => {
    expect(fixture.nativeElement.querySelector('#ic-level')).toBeNull();

    component.form.patchValue({ resume_id: 'r1' });
    http.expectOne(completedUrl('r1')).flush({ success: true, data: [] });
    component.submit();

    const req = http.expectOne({ url: '/api/v1/interviews/sessions', method: 'POST' });
    expect('difficulty' in req.request.body).toBeFalse();
    expect('difficulty_name' in req.request.body).toBeFalse();
    req.flush({ success: true, data: { id: 3 } });
  });

  it('shows the backend message from errors[0] when creating fails', () => {
    component.form.patchValue({ resume_id: 'r1' });
    http.expectOne(completedUrl('r1')).flush({ success: true, data: [] });
    const snackOpen = spyOn((component as any).snackBar, 'open');

    component.submit();
    http.expectOne({ url: '/api/v1/interviews/sessions', method: 'POST' }).flush(
      { success: false, errors: [{ field: 'error', message: 'Resume not found' }] },
      { status: 502, statusText: 'Bad Gateway' });

    expect(snackOpen).toHaveBeenCalledWith('Resume not found', 'Đóng', { duration: 5000 });
    expect(component.saving).toBeFalse();
  });
});

describe('InterviewCreateComponent (prefilled from "Luyện ngay")', () => {
  let http: HttpTestingController;

  function create(query: Record<string, string>) {
    TestBed.configureTestingModule({
      imports: [InterviewCreateComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideNoopAnimations(), provideRouter([]),
        { provide: ActivatedRoute, useValue: { snapshot: { queryParamMap: convertToParamMap(query) } } }]
    });
    const fixture = TestBed.createComponent(InterviewCreateComponent);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    return fixture.componentInstance;
  }

  afterEach(() => http.verify());

  it('opens the CV tab with the CV, JD analysis, count and language from the query', () => {
    const component = create({ resume_id: 'r1', jd_analysis_id: 'a1', count: '7', language: 'vi' });
    http.expectOne({ url: '/api/v1/resumes', method: 'GET' }).flush({ success: true, data: [] });
    http.expectOne({ url: '/api/v1/topics', method: 'GET' }).flush({ success: true, data: [] });
    http.expectOne({ url: '/api/v1/difficulties', method: 'GET' }).flush({ success: true, data: [] });
    http.expectOne('/api/v1/resumes/r1/jd-analyses/completed').flush({
      success: true, data: [{ analysisId: 'a1', jobDescriptionId: 'j1', jobTitle: 'Backend', matchScore: 70 }] });

    expect(component.questionSource).toBe('resume');
    expect(component.form.value.resume_id).toBe('r1');
    expect(component.form.value.jd_analysis_id).toBe('a1');
    expect(component.form.value.question_count).toBe(7);
    expect(component.form.value.language).toBe('Vietnamese');
  });

  it('stays on the bank tab without query params', () => {
    const component = create({});
    http.expectOne({ url: '/api/v1/resumes', method: 'GET' }).flush({ success: true, data: [] });
    http.expectOne({ url: '/api/v1/topics', method: 'GET' }).flush({ success: true, data: [] });
    http.expectOne({ url: '/api/v1/difficulties', method: 'GET' }).flush({ success: true, data: [] });

    expect(component.questionSource).toBe('bank');
  });
});

describe('InterviewCreateComponent (question bank: topic and type from the DB)', () => {
  let fixture: ComponentFixture<InterviewCreateComponent>;
  let component: InterviewCreateComponent;
  let http: HttpTestingController;
  let router: Router;

  const topics = [
    { id: 't-java', name: 'Java', description: null, parent_id: null, order: 2, is_active: true, created_at: '', last_updated_at: '' },
    { id: 't-db', name: 'Database', description: null, parent_id: null, order: 1, is_active: true, created_at: '', last_updated_at: '' },
    { id: 't-empty', name: 'Programming', description: null, parent_id: null, order: 3, is_active: true, created_at: '', last_updated_at: '' },
    { id: 't-old', name: 'Old', description: null, parent_id: null, order: 4, is_active: false, created_at: '', last_updated_at: '' }
  ];
  const page = (total: number) => ({ success: true, data: { content: [], page: 0, size: 1, totalElements: total, totalPages: total } });
  const search = (topicId: string, type?: string) => http.expectOne(r =>
    r.url === '/api/v1/questions/search' && r.params.get('topicId') === topicId && (r.params.get('type') ?? undefined) === type);
  /** Answers the three per-type counts the page asks for once a topic is chosen. */
  const flushTypeCounts = (topicId: string, counts: { technical: number; coding: number; behavioral: number }) => {
    search(topicId, 'technical').flush(page(counts.technical));
    search(topicId, 'coding').flush(page(counts.coding));
    search(topicId, 'behavioral').flush(page(counts.behavioral));
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [InterviewCreateComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideNoopAnimations(), provideRouter([])]
    });
    fixture = TestBed.createComponent(InterviewCreateComponent);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    fixture.detectChanges();
    http.expectOne({ url: '/api/v1/resumes', method: 'GET' }).flush({ success: true, data: [] });
    http.expectOne({ url: '/api/v1/topics', method: 'GET' }).flush({ success: true, data: topics });
    http.expectOne({ url: '/api/v1/difficulties', method: 'GET' }).flush({ success: true, data: [] });
    // one count per active topic, shown in the dropdown
    search('t-db').flush(page(3));
    search('t-java').flush(page(4));
    search('t-empty').flush(page(0));
  });

  afterEach(() => http.verify());

  it('lists the active topics from the DB, ordered, instead of a free text field', () => {
    expect(component.topics.map(t => t.name)).toEqual(['Database', 'Java', 'Programming']);
    expect(fixture.nativeElement.querySelector('input#ic-topic')).toBeNull();
  });

  it('knows how many questions each topic has, so the empty one can be disabled', () => {
    expect(component.topicCounts).toEqual({ 't-db': 3, 't-java': 4, 't-empty': 0 });
  });

  it('hides topics without any question from the dropdown', () => {
    expect(component.visibleTopics.map(t => t.name)).toEqual(['Database', 'Java']);
  });

  it('only offers the types the chosen topic has, plus "all"', () => {
    expect(component.visibleTypes.map(t => t.value)).toEqual(['', 'technical', 'coding', 'behavioral']);

    component.form.patchValue({ topic_id: 't-db' });
    flushTypeCounts('t-db', { technical: 2, coding: 1, behavioral: 0 });

    expect(component.visibleTypes.map(t => t.value)).toEqual(['', 'technical', 'coding']);
  });

  it('offers the question types of the bank plus "all"', () => {
    expect(component.bankQuestionTypes.map(t => t.value)).toEqual(['', 'technical', 'coding', 'behavioral']);
  });

  it('requires a topic before submitting', () => {
    component.submit();
    expect(component.form.get('topic_id')!.invalid).toBeTrue();
    http.expectNone({ method: 'POST' });
  });

  it('counts the chosen topic per type and caps the slider to the total', () => {
    component.form.patchValue({ topic_id: 't-db', question_count: 10 });
    flushTypeCounts('t-db', { technical: 2, coding: 1, behavioral: 0 });

    expect(component.typeOptionCount('')).toBe(3);
    expect(component.typeOptionCount('technical')).toBe(2);
    expect(component.typeOptionCount('behavioral')).toBe(0);
    expect(component.maxQuestions).toBe(3);
    expect(component.form.value.question_count).toBe(3);
  });

  it('caps the slider to the chosen type and resets a type the new topic does not have', () => {
    component.form.patchValue({ topic_id: 't-db' });
    flushTypeCounts('t-db', { technical: 2, coding: 1, behavioral: 0 });
    component.form.patchValue({ question_count: 5 });
    component.form.patchValue({ bank_question_type: 'coding' });
    expect(component.form.value.question_count).toBe(1);

    component.form.patchValue({ topic_id: 't-java' });
    flushTypeCounts('t-java', { technical: 4, coding: 0, behavioral: 0 });

    expect(component.form.value.bank_question_type).toBe('');
  });

  it('blocks starting when the chosen topic has no question at all', () => {
    component.form.patchValue({ topic_id: 't-empty' });
    flushTypeCounts('t-empty', { technical: 0, coding: 0, behavioral: 0 });

    expect(component.bankEmpty).toBeTrue();
    component.submit();
    http.expectNone({ method: 'POST' });
  });

  it('creates the session with the topic id and name and the chosen type', () => {
    const navigate = spyOn(router, 'navigate');
    component.form.patchValue({ topic_id: 't-java' });
    flushTypeCounts('t-java', { technical: 4, coding: 0, behavioral: 2 });
    component.form.patchValue({ bank_question_type: 'behavioral', question_count: 2 });

    component.submit();

    const req = http.expectOne({ url: '/api/v1/interviews/sessions', method: 'POST' });
    expect(req.request.body).toEqual(jasmine.objectContaining({
      topic: 'Java', topic_id: 't-java', question_type: 'behavioral', question_source: 'bank', question_count: 2
    }));
    req.flush({ success: true, data: { id: 9 } });
    expect(navigate).toHaveBeenCalledWith(['/interviews', 9, 'room']);
  });

  it('leaves out the type when "all" is selected', () => {
    component.form.patchValue({ topic_id: 't-db' });
    flushTypeCounts('t-db', { technical: 2, coding: 1, behavioral: 0 });

    component.submit();

    const req = http.expectOne({ method: 'POST' });
    expect(req.request.body.question_type).toBeUndefined();
    req.flush({ success: true, data: { id: 1 } });
  });

  it('does not block starting when the counts cannot be loaded', () => {
    component.form.patchValue({ topic_id: 't-db' });
    // the first failing count cancels the other two
    search('t-db', 'technical').flush('x', { status: 500, statusText: 'err' });
    http.match(r => r.url === '/api/v1/questions/search');

    expect(component.availableCount).toBeNull();
    expect(component.bankEmpty).toBeFalse();
  });
});

describe('InterviewCreateComponent (question bank: difficulty from the DB)', () => {
  let fixture: ComponentFixture<InterviewCreateComponent>;
  let component: InterviewCreateComponent;
  let http: HttpTestingController;

  const topic = { id: 't-db', name: 'Database', description: null, parent_id: null, order: 1, is_active: true, created_at: '', last_updated_at: '' };
  // deliberately out of order: the page sorts by weight
  const levels = [
    { id: 'd-hard', name: 'HARD', weight: 3, description: null },
    { id: 'd-easy', name: 'EASY', weight: 1, description: null },
    { id: 'd-mid', name: 'MEDIUM', weight: 2, description: null }
  ];
  const page = (total: number) => ({ success: true, data: { content: [], page: 0, size: 1, totalElements: total, totalPages: total } });
  const typeSearch = (type: string) => http.expectOne(r =>
    r.url === '/api/v1/questions/search' && r.params.get('topicId') === 't-db' && r.params.get('type') === type && !r.params.has('difficultyId'));
  const levelSearch = (difficultyId: string) => http.expectOne(r =>
    r.url === '/api/v1/questions/search' && r.params.get('topicId') === 't-db' && r.params.get('difficultyId') === difficultyId);

  /** Chooses the topic and answers the per-type and per-difficulty counts it triggers. */
  const chooseTopic = (perLevel: { easy: number; mid: number; hard: number }) => {
    component.form.patchValue({ topic_id: 't-db' });
    typeSearch('technical').flush(page(10));
    typeSearch('coding').flush(page(0));
    typeSearch('behavioral').flush(page(0));
    levelSearch('d-easy').flush(page(perLevel.easy));
    levelSearch('d-mid').flush(page(perLevel.mid));
    levelSearch('d-hard').flush(page(perLevel.hard));
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [InterviewCreateComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideNoopAnimations(), provideRouter([])]
    });
    fixture = TestBed.createComponent(InterviewCreateComponent);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    http.expectOne({ url: '/api/v1/resumes', method: 'GET' }).flush({ success: true, data: [] });
    http.expectOne({ url: '/api/v1/topics', method: 'GET' }).flush({ success: true, data: [topic] });
    http.expectOne({ url: '/api/v1/difficulties', method: 'GET' }).flush({ success: true, data: levels });
    http.expectOne(r => r.url === '/api/v1/questions/search' && r.params.get('topicId') === 't-db').flush(page(10));
  });

  afterEach(() => http.verify());

  it('lists the difficulty levels of the DB, easiest first, not a fixed Junior/Mid/Senior', () => {
    expect(component.difficulties.map(d => d.name)).toEqual(['EASY', 'MEDIUM', 'HARD']);
    expect(component.form.value.difficulty_id).toBe('');
  });

  it('hides the levels the chosen topic has no question of', () => {
    chooseTopic({ easy: 4, mid: 0, hard: 2 });

    expect(component.visibleDifficulties.map(d => d.name)).toEqual(['EASY', 'HARD']);
  });

  it('caps the slider to the questions of the chosen level and drops a level that turns empty', () => {
    chooseTopic({ easy: 4, mid: 3, hard: 0 });
    component.form.patchValue({ question_count: 10 });

    component.form.patchValue({ difficulty_id: 'd-mid' });
    expect(component.maxQuestions).toBe(3);
    expect(component.form.value.question_count).toBe(3);

    component.form.patchValue({ bank_question_type: 'technical' });
    levelSearch('d-easy').flush(page(1));
    levelSearch('d-mid').flush(page(0));
    levelSearch('d-hard').flush(page(0));
    expect(component.form.value.difficulty_id).toBe('');
  });

  it('sends the chosen level as difficulty_id so the questions are drawn from it', () => {
    chooseTopic({ easy: 4, mid: 3, hard: 2 });
    component.form.patchValue({ difficulty_id: 'd-hard', question_count: 2 });

    component.submit();

    const req = http.expectOne({ url: '/api/v1/interviews/sessions', method: 'POST' });
    expect(req.request.body.difficulty_id).toBe('d-hard');
    expect(req.request.body.difficulty).toBe('senior');
    req.flush({ success: true, data: { id: 5 } });
  });

  it('sends no difficulty when "all levels" is chosen', () => {
    chooseTopic({ easy: 4, mid: 3, hard: 2 });

    component.submit();

    const req = http.expectOne({ method: 'POST' });
    expect('difficulty_id' in req.request.body).toBeFalse();
    expect('difficulty' in req.request.body).toBeFalse();
    req.flush({ success: true, data: { id: 6 } });
  });
});
