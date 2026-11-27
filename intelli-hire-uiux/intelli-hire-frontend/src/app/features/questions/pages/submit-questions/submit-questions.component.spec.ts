import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { LAST_DEFAULTS_KEY, SubmitQuestionsComponent } from './submit-questions.component';
import { QuestionSubmissionService } from '../../services/question-submission.service';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';
import { QuestionRequest } from '../../../../core/models/question.model';

describe('SubmitQuestionsComponent (composer inside "Câu hỏi đã gửi")', () => {
  let fixture: ComponentFixture<SubmitQuestionsComponent>;
  let component: SubmitQuestionsComponent;
  let sent: QuestionRequest[] | null;

  beforeEach(async () => {
    sent = null;
    localStorage.removeItem(LAST_DEFAULTS_KEY);
    await TestBed.configureTestingModule({
      imports: [SubmitQuestionsComponent],
      providers: [
        {
          provide: QuestionTaxonomyService,
          useValue: { getTopics: () => of([]), getDifficulties: () => of([{ id: 'easy', name: 'EASY' }]) }
        },
        {
          provide: QuestionSubmissionService,
          useValue: {
            submitMany: (list: QuestionRequest[]) => {
              sent = list;
              return of(list.map((_, i) => ({ id: `q${i}` })));
            }
          }
        }
      ]
    }).compileComponents();
    fixture = TestBed.createComponent(SubmitQuestionsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('has no tag picker and a typed topic box', () => {
    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).not.toContain('Thẻ');
    expect(el.querySelector('input#default-topic[list="topic-suggestions"]')).not.toBeNull();
  });

  it('has no paste box and no per-question topic or difficulty', () => {
    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).not.toContain('Dán nhiều câu');
    expect(el.querySelectorAll('.question-row input, .question-row select').length).toBe(0);
  });

  it('stops adding rows at the submission limit', () => {
    for (let i = 0; i < component.maxRows + 3; i++) component.addRow();

    expect(component.rows.length).toBe(component.maxRows);
    expect(component.canAddRow).toBeFalse();
  });

  it('sends every question with the shared topic name and difficulty, no tags', () => {
    component.defaults.patchValue({ topicName: '  Java ', difficultyId: 'easy' });
    component.rows.at(0).patchValue({ questionText: 'A?' });
    component.addRow('B?');
    component.addRow('   ');

    component.submit();

    expect(sent?.map(q => [q.questionText, q.topicName, q.difficultyId])).toEqual([
      ['A?', 'Java', 'easy'],
      ['B?', 'Java', 'easy']
    ]);
    expect(sent?.every(q => q.topicId === undefined)).toBeTrue();
    expect(sent?.every(q => !('tagIds' in q))).toBeTrue();
  });

  it('stays on the page: tells the list how many were sent and clears the rows', () => {
    let count = -1;
    component.submitted.subscribe(n => (count = n));
    component.defaults.patchValue({ topicName: 'Java', difficultyId: 'easy' });
    component.rows.at(0).patchValue({ questionText: 'A?' });

    component.submit();

    expect(count).toBe(1);
    expect(component.rows.length).toBe(1);
    expect(component.rows.at(0).value.questionText).toBe('');
    expect(component.defaults.value).toEqual(jasmine.objectContaining({ topicName: 'Java', difficultyId: 'easy' }));
  });

  it('sends when the "Gửi" button is clicked, without reloading the page', () => {
    component.defaults.patchValue({ topicName: 'Java', difficultyId: 'easy' });
    component.rows.at(0).patchValue({ questionText: 'A?' });
    fixture.detectChanges();
    const form: HTMLFormElement = fixture.nativeElement.querySelector('form');
    const event = new Event('submit', { cancelable: true });

    form.dispatchEvent(event);

    expect(sent?.map(q => q.questionText)).toEqual(['A?']);
    expect(event.defaultPrevented).toBeTrue();
  });

  it('a new composer starts from the topic, difficulty and type last sent', () => {
    component.defaults.patchValue({ topicName: 'Docker', difficultyId: 'easy', questionType: 'behavioral' });
    component.rows.at(0).patchValue({ questionText: 'A?' });
    component.submit();

    const next = TestBed.createComponent(SubmitQuestionsComponent);
    next.detectChanges();

    expect(next.componentInstance.defaults.value).toEqual({ topicName: 'Docker', difficultyId: 'easy', questionType: 'behavioral' });
  });

  it('forgets a remembered difficulty that no longer exists', () => {
    localStorage.setItem(LAST_DEFAULTS_KEY, JSON.stringify({ topicName: 'Java', difficultyId: 'gone' }));

    const next = TestBed.createComponent(SubmitQuestionsComponent);
    next.detectChanges();

    expect(next.componentInstance.defaults.value.topicName).toBe('Java');
    expect(next.componentInstance.defaults.value.difficultyId).toBe('');
  });

  afterEach(() => localStorage.removeItem(LAST_DEFAULTS_KEY));

  it('does not send without a topic and a difficulty', () => {
    component.rows.at(0).patchValue({ questionText: 'A?' });

    component.submit();

    expect(sent).toBeNull();
    expect(component.error).not.toBe('');
  });
});
