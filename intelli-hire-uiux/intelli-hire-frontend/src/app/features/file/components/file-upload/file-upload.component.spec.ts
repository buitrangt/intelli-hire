import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { ResumeFile } from '../../../../core/models/resume-file.model';
import { FileUploadComponent } from './file-upload.component';

describe('FileUploadComponent with the resume API', () => {
  const filePath = '/api/v1/resumes/resume-1/files';
  const metadata: ResumeFile = {
    id: 'file-1',
    resumeId: 'resume-1',
    originalName: 'cv.pdf',
    fileType: 'PDF',
    fileSizeBytes: 1480,
    createdAt: '2026-11-19T09:17:00Z'
  };
  let fixture: ComponentFixture<FileUploadComponent>;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [FileUploadComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideNoopAnimations()]
    });
    fixture = TestBed.createComponent(FileUploadComponent);
    fixture.componentRef.setInput('resumeId', 'resume-1');
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  it('renders the upload response and notifies the resume detail page', () => {
    http.expectOne({ url: filePath, method: 'GET' }).flush(null, { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();

    const root: HTMLElement = fixture.nativeElement;
    const uploaded = jasmine.createSpy('uploaded');
    fixture.componentInstance.uploaded.subscribe(uploaded);
    const input = root.querySelector<HTMLInputElement>('input[type=file]')!;
    const selected = new DataTransfer();
    selected.items.add(new File(['%PDF'], 'cv.pdf', { type: 'application/pdf' }));
    input.files = selected.files;
    input.dispatchEvent(new Event('change'));

    http.expectOne({ url: filePath, method: 'POST' }).flush({ success: true, data: metadata });
    fixture.detectChanges();

    const date = new Date(metadata.createdAt).toLocaleDateString('vi-VN', { year: 'numeric', month: 'short', day: 'numeric' });
    expect(root.querySelector('.file-name')?.textContent).toBe('cv.pdf');
    expect(root.querySelector('.file-meta')?.textContent).toBe(`1.4 KB · Tải lên ${date}`);
    expect(uploaded).toHaveBeenCalledTimes(1);
    http.expectNone({ url: '/api/v1/parse-jobs', method: 'POST' });
  });

  it('shows a placeholder if the loaded file has an invalid date', () => {
    http.expectOne({ url: filePath, method: 'GET' }).flush({
      success: true,
      data: { ...metadata, createdAt: 'invalid' }
    });
    fixture.detectChanges();

    const root: HTMLElement = fixture.nativeElement;
    expect(root.querySelector('.file-meta')?.textContent).toBe('1.4 KB · Tải lên —');
  });
});
