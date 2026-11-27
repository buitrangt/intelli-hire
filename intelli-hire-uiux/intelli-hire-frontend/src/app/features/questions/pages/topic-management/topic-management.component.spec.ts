import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { provideRouter } from '@angular/router';
import { MatDialog, MatDialogRef } from '@angular/material/dialog';
import { of } from 'rxjs';
import { TopicManagementComponent } from './topic-management.component';

const topic = (id: string, name: string) => ({ id, name, description: null, order: 0, active: true });

describe('TopicManagementComponent (flat topics)', () => {
  let fixture: ComponentFixture<TopicManagementComponent>;
  let http: HttpTestingController;
  let page: HTMLElement;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [TopicManagementComponent],
      providers: [
        provideHttpClient(), provideHttpClientTesting(), provideNoopAnimations(), provideRouter([])
      ]
    });
    fixture = TestBed.createComponent(TopicManagementComponent);
    // The confirm dialog is answered "yes" (the component provides its own MatDialog).
    spyOn(fixture.debugElement.injector.get(MatDialog), 'open')
      .and.returnValue({ afterClosed: () => of(true) } as MatDialogRef<unknown>);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    http.expectOne('/api/v1/topics').flush({ success: true, data: [topic('b', 'React'), topic('a', 'Java')] });
    fixture.detectChanges();
    page = fixture.nativeElement;
  });

  afterEach(() => http.verify());

  it('lists topics flat by name, reads `active`, and has no parent select or active checkbox', () => {
    const names = Array.from(page.querySelectorAll('.topic-label')).map(el => el.textContent!.trim());

    expect(names).toEqual(['Java', 'React']);
    expect(page.textContent).not.toContain('└');
    expect(page.textContent).not.toContain('Chủ đề cha');
    expect(page.textContent).not.toContain('Chủ đề gốc');
    expect(page.querySelector('mat-checkbox')).toBeNull();
    expect(page.querySelector('.status-badge.active')).not.toBeNull();
    expect(page.querySelector('.back-btn')!.textContent).toContain('Quay lại Danh mục');
  });

  it('sends only name, description and order', () => {
    const component = fixture.componentInstance;
    component.form.patchValue({ name: 'Go', description: '', order: 2 });

    component.submit();

    const req = http.expectOne({ url: '/api/v1/topics', method: 'POST' });
    expect(req.request.body).toEqual({ name: 'Go', description: '', order: 2 });
    req.flush({ success: true, data: topic('c', 'Go') });
    http.expectOne('/api/v1/topics').flush({ success: true, data: [] });
  });

  it('shows the backend message when a topic in use cannot be deleted', () => {
    (page.querySelector('.text-action.danger') as HTMLButtonElement).click();

    http.expectOne({ url: '/api/v1/topics/a', method: 'DELETE' })
      .flush({ success: false, message: 'Chủ đề đang được sử dụng' }, { status: 409, statusText: 'Conflict' });
    fixture.detectChanges();

    expect(page.querySelector('.error-banner')?.textContent).toContain('Chủ đề đang được sử dụng');
  });
});
