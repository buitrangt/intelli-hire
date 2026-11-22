import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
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

    expect(component.questionSource).toBe('bank');
  });
});
