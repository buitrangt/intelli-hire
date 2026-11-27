import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { provideRouter } from '@angular/router';
import { StudyArticleListComponent } from './study-article-list.component';

describe('StudyArticleListComponent (question-service camelCase contract)', () => {
  let fixture: ComponentFixture<StudyArticleListComponent>;
  let http: HttpTestingController;
  let page: HTMLElement;

  const articles = () => http.expectOne(r => r.url === '/api/v1/study-articles' && r.method === 'GET');

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [StudyArticleListComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideNoopAnimations(), provideRouter([])]
    });
    fixture = TestBed.createComponent(StudyArticleListComponent);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    http.expectOne('/api/v1/topics').flush({ success: true, data: [{ id: 't1', name: 'Java', order: 0, active: true }] });
    http.expectOne('/api/v1/difficulties').flush({ success: true, data: [{ id: 'd1', name: 'HARD', weight: 3 }] });
    articles().flush({
      success: true,
      data: {
        content: [{ id: 'a1', topicId: 't1', difficultyId: 'd1', title: 'JVM', url: 'https://x.dev', source: 'Blog' }],
        page: 0, size: 100, totalElements: 1, totalPages: 1
      }
    });
    fixture.detectChanges();
    page = fixture.nativeElement;
  });

  afterEach(() => http.verify());

  it('shows topic and difficulty names resolved from the ids, with no active/description fields', () => {
    expect(page.querySelector('.article-taxonomy')!.textContent).toContain('Java • HARD');
    expect(page.querySelector('mat-checkbox')).toBeNull();
    expect(page.querySelector('#study-filter-active')).toBeNull();
    expect(page.querySelector('#study-editor-description')).toBeNull();
  });

  it('saves with the fields StudyArticleRequest reads (camelCase) and shows a save error', () => {
    const component = fixture.componentInstance;
    component.editorForm.patchValue({ topicId: 't1', difficultyId: '', title: ' Spring ', url: 'https://spring.io', source: '' });

    component.submit();

    const req = http.expectOne({ url: '/api/v1/study-articles', method: 'POST' });
    // As sent on the wire: unset optional fields are left out.
    expect(JSON.parse(JSON.stringify(req.request.body))).toEqual({ topicId: 't1', title: 'Spring', url: 'https://spring.io' });
    req.flush({ success: false, message: 'Chủ đề không tồn tại' }, { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();

    expect(page.querySelector('.error-banner')?.textContent).toContain('Chủ đề không tồn tại');
  });
});
