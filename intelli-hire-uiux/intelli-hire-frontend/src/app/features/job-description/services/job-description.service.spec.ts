import { TestBed, discardPeriodicTasks, fakeAsync, tick } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { JobDescriptionService } from './job-description.service';
import { JobDescription } from '../../../core/models/job-description.model';

function jd(status: JobDescription['status']): JobDescription {
  return {
    id: 'jd1', title: 'Backend', sourceType: 'TEXT', textTruncated: false, status,
    createdAt: '2026-11-16T00:00:00Z', updatedAt: '2026-11-16T00:00:00Z'
  };
}

describe('JobDescriptionService (resume-service contract)', () => {
  let service: JobDescriptionService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(JobDescriptionService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('list sends page and size and unwraps the camelCase page', () => {
    let total = -1;
    service.list(0, 50).subscribe(page => (total = page.totalElements));

    const req = httpMock.expectOne(r => r.url === '/api/v1/job-descriptions');
    expect(req.request.method).toBe('GET');
    expect(req.request.params.get('page')).toBe('0');
    expect(req.request.params.get('size')).toBe('50');
    req.flush({ success: true, data: { content: [jd('PARSED')], page: 0, size: 50, totalElements: 1, totalPages: 1 } });
    expect(total).toBe(1);
  });

  it('create posts camelCase title, companyName and rawText', () => {
    let created: JobDescription | undefined;
    service.create({ title: 'Backend', companyName: 'FPT', rawText: 'Java, Spring' }).subscribe(r => (created = r));

    const req = httpMock.expectOne('/api/v1/job-descriptions');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ title: 'Backend', companyName: 'FPT', rawText: 'Java, Spring' });
    req.flush({ success: true, data: jd('UPLOADED') });
    expect(created?.status).toBe('UPLOADED');
  });

  it('upload sends multipart file, title and companyName', () => {
    const file = new File(['%PDF'], 'jd.pdf', { type: 'application/pdf' });
    service.upload(file, 'Backend', 'FPT').subscribe();

    const req = httpMock.expectOne('/api/v1/job-descriptions/upload');
    expect(req.request.method).toBe('POST');
    const body = req.request.body as FormData;
    expect((body.get('file') as File).name).toBe('jd.pdf');
    expect(body.get('title')).toBe('Backend');
    expect(body.get('companyName')).toBe('FPT');
    req.flush({ success: true, data: jd('UPLOADED') });
  });

  it('upload leaves companyName out when empty', () => {
    service.upload(new File(['x'], 'jd.docx'), 'Backend').subscribe();

    const req = httpMock.expectOne('/api/v1/job-descriptions/upload');
    expect((req.request.body as FormData).has('companyName')).toBeFalse();
    req.flush({ success: true, data: jd('UPLOADED') });
  });

  it('update, reparse and delete hit the JD path', () => {
    service.update('jd1', { title: 'New' }).subscribe();
    service.reparse('jd1').subscribe();
    service.delete('jd1').subscribe();

    expect(httpMock.expectOne(r => r.method === 'PUT' && r.url === '/api/v1/job-descriptions/jd1').request.body)
      .toEqual({ title: 'New' });
    httpMock.expectOne(r => r.method === 'POST' && r.url === '/api/v1/job-descriptions/jd1/reparse')
      .flush({ success: true, data: jd('UPLOADED') });
    httpMock.expectOne(r => r.method === 'DELETE' && r.url === '/api/v1/job-descriptions/jd1')
      .flush({ success: true, data: null });
  });

  it('pollUntilParsed polls every 2s and stops at PARSED', fakeAsync(() => {
    const seen: string[] = [];
    let completed = false;
    service.pollUntilParsed('jd1').subscribe({ next: j => seen.push(j.status), complete: () => (completed = true) });
    tick(0);

    httpMock.expectOne('/api/v1/job-descriptions/jd1').flush({ success: true, data: jd('PARSING') });
    tick(2000);
    httpMock.expectOne('/api/v1/job-descriptions/jd1').flush({ success: true, data: jd('PARSED') });
    tick(2000);

    expect(seen).toEqual(['PARSING', 'PARSED']);
    expect(completed).toBeTrue();
    httpMock.expectNone('/api/v1/job-descriptions/jd1');
    discardPeriodicTasks();
  }));
});
