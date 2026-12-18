import { TestBed } from '@angular/core/testing';
import { ResumeStatusBadgeComponent } from './resume-status-badge.component';
import { ResumeStatus } from '../../../../core/models/resume.model';

describe('ResumeStatusBadgeComponent', () => {
  function render(status: ResumeStatus): HTMLElement {
    const fixture = TestBed.createComponent(ResumeStatusBadgeComponent);
    fixture.componentRef.setInput('status', status);
    fixture.detectChanges();
    return fixture.nativeElement;
  }

  beforeEach(() => TestBed.configureTestingModule({ imports: [ResumeStatusBadgeComponent] }));

  it('says the CV has no file yet instead of "Đã tải lên"', () => {
    const el = render(ResumeStatus.NO_FILE);
    expect(el.textContent).toContain('Chưa có tệp');
    expect(el.textContent).not.toContain('Đã tải lên');
  });

  it('gives every status a Vietnamese label, never the raw enum', () => {
    for (const status of Object.values(ResumeStatus)) {
      expect(render(status).textContent).not.toContain(status);
    }
  });
});
