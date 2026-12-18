import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';
import { QuestionEditComponent } from './question-edit.component';
import { AuthService } from '../../../../core/services/auth.service';

describe('QuestionEditComponent', () => {
  let fixture: ComponentFixture<QuestionEditComponent>;
  let component: QuestionEditComponent;
  let http: HttpTestingController;
  let navigate: jasmine.Spy;

  function setup(isAdmin: boolean, status: string): void {
    TestBed.configureTestingModule({
      imports: [QuestionEditComponent],
      providers: [
        provideHttpClient(), provideHttpClientTesting(), provideNoopAnimations(), provideRouter([]),
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: convertToParamMap({ id: 'q1' }) } } },
        { provide: AuthService, useValue: { isAdmin } }
      ]
    });
    navigate = spyOn(TestBed.inject(Router), 'navigate').and.resolveTo(true);
    fixture = TestBed.createComponent(QuestionEditComponent);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    http.expectOne('/api/v1/topics').flush({ success: true, data: [] });
    http.expectOne('/api/v1/difficulties').flush({ success: true, data: [] });
    http.expectOne('/api/v1/questions/q1').flush({
      success: true,
      data: { id: 'q1', topicId: 't1', topicName: 'Java', difficultyId: 'd1', questionText: 'Q?', questionType: 'technical', status }
    });
    http.expectOne('/api/v1/questions/q1/rubric')
      .flush({ success: false }, { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();
  }

  afterEach(() => http.verify());

  it('lets an admin edit an approved question and prefills the topic name from the response', () => {
    setup(true, 'APPROVED');

    expect(navigate).not.toHaveBeenCalled();
    expect(component.form.value.topic_name).toBe('Java');
  });

  it('still sends a non-admin away from an approved question', () => {
    setup(false, 'APPROVED');

    expect(navigate).toHaveBeenCalledWith(['/questions', 'q1']);
  });

  it('saves the rubric in the camelCase RubricRequest reads, and shows a rubric save error', () => {
    setup(true, 'ARCHIVED');
    component.form.patchValue({
      criteria: 'Đúng khái niệm', example_answer: 'Mẫu', common_mistakes: 'Nhầm A\nNhầm B', max_score: 8
    });

    component.submit();
    http.expectOne({ url: '/api/v1/questions/q1', method: 'PUT' }).flush({ success: true, data: { id: 'q1' } });
    const rubric = http.expectOne({ url: '/api/v1/questions/q1/rubric', method: 'POST' });
    expect(rubric.request.body).toEqual({
      criteria: 'Đúng khái niệm', keywords: [], exampleAnswer: 'Mẫu', commonMistakes: ['Nhầm A', 'Nhầm B'], hints: [], maxScore: 8
    });
    rubric.flush({ success: false, message: 'maxScore không hợp lệ' }, { status: 400, statusText: 'Bad Request' });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.error-banner')?.textContent).toContain('maxScore không hợp lệ');
    expect(navigate).not.toHaveBeenCalled();
  });
});
