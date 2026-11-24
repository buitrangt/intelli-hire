import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../../../core/services/auth.service';
import { QuestionCreateComponent } from './question-create.component';

describe('QuestionCreateComponent', () => {
  let fixture: ComponentFixture<QuestionCreateComponent>;
  let component: QuestionCreateComponent;
  let http: HttpTestingController;

  function setup(isAdmin: boolean): void {
    TestBed.configureTestingModule({
      imports: [QuestionCreateComponent],
      providers: [
        provideHttpClient(), provideHttpClientTesting(), provideNoopAnimations(), provideRouter([]),
        { provide: AuthService, useValue: { isAdmin } }
      ]
    });
    fixture = TestBed.createComponent(QuestionCreateComponent);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    http.expectOne('/api/v1/topics/tree').flush({ success: true, data: [] });
    http.expectOne('/api/v1/difficulties').flush({ success: true, data: [] });
    http.expectOne('/api/v1/tags').flush({ success: true, data: [] });
    fixture.detectChanges();
  }

  afterEach(() => http.verify());

  it('hiển thị viền focus quanh cả khung cho ô câu hỏi và danh sách chủ đề', () => {
    setup(false);
    const page: HTMLElement = fixture.nativeElement;

    for (const selector of ['#question-text', '#question-topic']) {
      const control = page.querySelector<HTMLElement>(selector)!;
      control.focus();
      fixture.detectChanges();

      expect(document.activeElement).toBe(control);
      expect(getComputedStyle(control).boxShadow).withContext(selector).toBe('none');
      expect(getComputedStyle(control).outlineStyle).withContext(selector).toBe('none');
      expect(getComputedStyle(control.parentElement!).outlineStyle).withContext(selector).toBe('solid');
    }

    const topic = page.querySelector<HTMLElement>('#question-topic')!;
    topic.querySelector<HTMLElement>('.mat-mdc-select-trigger')!.click();
    fixture.detectChanges();
    expect(topic.getAttribute('aria-expanded')).toBe('true');
    expect(getComputedStyle(topic.parentElement!).outlineStyle).toBe('solid');
    expect(getComputedStyle(topic).boxShadow).toBe('none');
  });

  it('sends the question in the camelCase the question service validates (not snake_case)', () => {
    setup(false);
    component.form.patchValue({
      question_text: 'Phân biệt interface và abstract class?', topic_id: 't1', difficulty_id: 'd1',
      question_type: 'technical' as never, tag_ids: ['g1']
    });

    component.submit();

    const req = http.expectOne({ url: '/api/v1/questions', method: 'POST' });
    expect(req.request.body).toEqual({
      topicId: 't1', difficultyId: 'd1', questionText: 'Phân biệt interface và abstract class?',
      questionType: 'technical', tagIds: ['g1']
    });
    req.flush({ success: true, data: { id: 'q1' } });
  });

  it('shows the quick-tag box to an admin', () => {
    setup(true);
    expect(fixture.nativeElement.querySelector('#quick-tag')).not.toBeNull();
  });

  it('hides the quick-tag box from a non-admin, who may not create tags', () => {
    setup(false);
    expect(fixture.nativeElement.querySelector('#quick-tag')).toBeNull();
  });
});
