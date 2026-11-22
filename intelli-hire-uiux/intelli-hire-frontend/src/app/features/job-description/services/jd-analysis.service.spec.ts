import { TestBed, discardPeriodicTasks, fakeAsync, tick } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AnalysisTimeoutError, JdAnalysisService, POLL_INTERVAL_MS } from './jd-analysis.service';
import { JdAnalysis } from '../../../core/models/job-description.model';

function analysis(status: JdAnalysis['status']): JdAnalysis {
  return {
    id: 'a1', jobDescriptionId: 'jd1', resumeId: 'r1', status,
    matchScore: status === 'COMPLETED' ? 62.5 : null,
    matchedSkills: [], missingSkills: [], weakSkills: [], practicePlan: [],
    createdAt: '2026-11-16T00:00:00Z', updatedAt: '2026-11-16T00:00:00Z'
  };
}

describe('JdAnalysisService (resume-service contract)', () => {
  let service: JdAnalysisService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(JdAnalysisService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('create posts the camelCase resumeId under the JD', () => {
    let status = '';
    service.create('jd1', 'r1').subscribe(a => (status = a.status));

    const req = httpMock.expectOne('/api/v1/job-descriptions/jd1/analyses');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ resumeId: 'r1' });
    req.flush({ success: true, data: analysis('QUEUED') });
    expect(status).toBe('QUEUED');
  });

  it('listCompletedForResume calls the resume-service completed-analyses endpoint', () => {
    let titles: string[] = [];
    service.listCompletedForResume('r1').subscribe(list => (titles = list.map(a => a.jobTitle)));

    const req = httpMock.expectOne('/api/v1/resumes/r1/jd-analyses/completed');
    expect(req.request.method).toBe('GET');
    req.flush({
      success: true,
      data: [{ analysisId: 'a1', jobDescriptionId: 'jd1', jobTitle: 'Backend Dev', companyName: 'FPT', matchScore: 72 }]
    });
    expect(titles).toEqual(['Backend Dev']);
  });

  it('create surfaces the JD_005 code so the page can explain it', () => {
    let code = '';
    service.create('jd1', 'r1').subscribe({ error: err => (code = err.error.code) });

    httpMock.expectOne('/api/v1/job-descriptions/jd1/analyses')
      .flush({ success: false, code: 'JD_005' }, { status: 400, statusText: 'Bad Request' });
    expect(code).toBe('JD_005');
  });

  it('listForJobDescription and get use the resume paths', () => {
    service.listForJobDescription('jd1').subscribe();
    service.get('a1').subscribe();

    httpMock.expectOne('/api/v1/job-descriptions/jd1/analyses').flush({ success: true, data: [] });
    httpMock.expectOne('/api/v1/jd-analyses/a1').flush({ success: true, data: analysis('RUNNING') });
  });

  it('poll emits each state every 2s and completes at COMPLETED', fakeAsync(() => {
    const seen: string[] = [];
    let completed = false;
    service.poll('a1').subscribe({ next: a => seen.push(a.status), complete: () => (completed = true) });
    tick(0);

    httpMock.expectOne('/api/v1/jd-analyses/a1').flush({ success: true, data: analysis('QUEUED') });
    tick(POLL_INTERVAL_MS);
    httpMock.expectOne('/api/v1/jd-analyses/a1').flush({ success: true, data: analysis('RUNNING') });
    tick(POLL_INTERVAL_MS);
    httpMock.expectOne('/api/v1/jd-analyses/a1').flush({ success: true, data: analysis('COMPLETED') });
    tick(POLL_INTERVAL_MS);

    expect(seen).toEqual(['QUEUED', 'RUNNING', 'COMPLETED']);
    expect(completed).toBeTrue();
    discardPeriodicTasks();
  }));

  it('poll completes at FAILED so the page can offer a retry', fakeAsync(() => {
    let last = '';
    service.poll('a1').subscribe(a => (last = a.status));
    tick(0);

    httpMock.expectOne('/api/v1/jd-analyses/a1').flush({ success: true, data: analysis('FAILED') });
    tick(POLL_INTERVAL_MS);

    expect(last).toBe('FAILED');
    httpMock.expectNone('/api/v1/jd-analyses/a1');
    discardPeriodicTasks();
  }));

  it('poll errors with AnalysisTimeoutError after the last attempt', fakeAsync(() => {
    let error: unknown;
    service.poll('a1', 100, 3).subscribe({ error: e => (error = e) });
    tick(0);

    for (let i = 0; i < 3; i++) {
      httpMock.expectOne('/api/v1/jd-analyses/a1').flush({ success: true, data: analysis('RUNNING') });
      tick(100);
    }

    expect(error instanceof AnalysisTimeoutError).toBeTrue();
    discardPeriodicTasks();
  }));
});
