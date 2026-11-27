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
    http.expectOne('/api/v1/topics').flush({ success: true, data: [] });
    http.expectOne('/api/v1/difficulties').flush({ success: true, data: [] });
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
  });

  it('sends the question in the camelCase the question service validates (not snake_case)', () => {
    setup(false);
    component.form.patchValue({
      question_text: 'Phân biệt interface và abstract class?', topic_name: '  Java  ', difficulty_id: 'd1',
      question_type: 'technical' as never, tag_ids: ['g1']
    });

    component.submit();

    const req = http.expectOne({ url: '/api/v1/questions', method: 'POST' });
    expect(req.request.body).toEqual({
      topicName: 'Java', difficultyId: 'd1', questionText: 'Phân biệt interface và abstract class?',
      questionType: 'technical', tagIds: ['g1']
    });
    req.flush({ success: true, data: { id: 'q1' } });
  });

  it('an admin whose approval step fails is told the question was created but not approved', () => {
    setup(true);
    component.form.patchValue({
      question_text: 'Q?', topic_name: 'Java', difficulty_id: 'd1', question_type: 'technical' as never
    });

    component.submit();
    http.expectOne({ url: '/api/v1/questions', method: 'POST' }).flush({ success: true, data: { id: 'q1' } });
    http.expectOne('/api/v1/admin/questions/q1/moderation-status')
      .flush({ success: false, message: 'Máy chủ lỗi' }, { status: 500, statusText: 'Server Error' });
    http.match(() => true).forEach(req => req.flush({ success: true, data: { content: [], totalElements: 0 } }));
    fixture.detectChanges();

    const page: HTMLElement = fixture.nativeElement;
    expect(component.successMessage).toBe('');
    expect(page.querySelector('.error-banner')?.textContent).toContain('Đã tạo câu hỏi nhưng chưa duyệt được');
    expect(page.textContent).not.toContain('Đã tạo và duyệt câu hỏi.');
  });

  it('shows the backend message when the question cannot be saved', () => {
    setup(false);
    component.form.patchValue({
      question_text: 'Q?', topic_name: 'Java', difficulty_id: 'd1', question_type: 'technical' as never
    });

    component.submit();
    http.expectOne({ url: '/api/v1/questions', method: 'POST' })
      .flush({ success: false, message: 'Độ khó không tồn tại' }, { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.error-banner')?.textContent).toContain('Độ khó không tồn tại');
  });

  it('lets the topic be typed, with existing topics as suggestions', () => {
    setup(true);
    const topic: HTMLInputElement = fixture.nativeElement.querySelector('#question-topic');
    expect(topic.tagName).toBe('INPUT');
    expect(topic.getAttribute('list')).toBe('question-topic-suggestions');
  });

  for (const isAdmin of [true, false]) {
    it(`has no tag picker, quick-tag box or dead "active in bank" checkbox (admin=${isAdmin})`, () => {
      setup(isAdmin);
      const page: HTMLElement = fixture.nativeElement;
      expect(page.querySelector('#question-tags')).toBeNull();
      expect(page.querySelector('#quick-tag')).toBeNull();
      expect(page.querySelector('mat-checkbox')).toBeNull();
    });
  }
});
