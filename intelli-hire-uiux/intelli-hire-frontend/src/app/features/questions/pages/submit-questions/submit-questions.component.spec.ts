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

  const fill = (i: number, v: Partial<{ questionText: string; topicName: string; difficultyId: string; questionType: string }>) =>
    component.rows.at(i).patchValue(v);

  it('gives every question its own topic, difficulty and type, with no shared header', () => {
    component.addRow();
    fixture.detectChanges();
    const el: HTMLElement = fixture.nativeElement;

    expect(el.querySelector('#default-topic')).toBeNull();
    expect(el.textContent).not.toContain('Thẻ');
    const rows = el.querySelectorAll('.question-row');
    expect(rows.length).toBe(2);
    rows.forEach(row => {
      expect(row.querySelector('input[list="topic-suggestions"]')).not.toBeNull();
      expect(row.querySelectorAll('select').length).toBe(2);
    });
  });

  it('a new row starts with the topic, difficulty and type of the row above', () => {
    fill(0, { topicName: 'Docker', difficultyId: 'easy', questionType: 'behavioral' });

    component.addRow();

    expect(component.rows.at(1).value).toEqual({ questionText: '', topicName: 'Docker', difficultyId: 'easy', questionType: 'behavioral' });
  });

  it('stops adding rows at the submission limit', () => {
    for (let i = 0; i < component.maxRows + 3; i++) component.addRow();

    expect(component.rows.length).toBe(component.maxRows);
    expect(component.canAddRow).toBeFalse();
  });

  it('sends each question with its own topic, difficulty and type; skips blank rows; no tags', () => {
    fill(0, { questionText: 'A?', topicName: '  Java ', difficultyId: 'easy' });
    component.addRow();
    fill(1, { questionText: 'B?', topicName: 'Docker', difficultyId: 'hard', questionType: 'coding' });
    component.addRow();

    component.submit();

    expect(sent?.map(q => [q.questionText, q.topicName, q.difficultyId, q.questionType])).toEqual([
      ['A?', 'Java', 'easy', 'technical'],
      ['B?', 'Docker', 'hard', 'coding']
    ]);
    expect(sent?.every(q => q.topicId === undefined && !('tagIds' in q))).toBeTrue();
  });

  it('stays on the page: tells the list how many were sent and leaves one empty row with the last topic', () => {
    let count = -1;
    component.submitted.subscribe(n => (count = n));
    fill(0, { questionText: 'A?', topicName: 'Java', difficultyId: 'easy' });

    component.submit();

    expect(count).toBe(1);
    expect(component.rows.length).toBe(1);
    expect(component.rows.at(0).value).toEqual(jasmine.objectContaining({ questionText: '', topicName: 'Java', difficultyId: 'easy' }));
  });

  it('sends when the "Gửi" button is clicked, without reloading the page', () => {
    fill(0, { questionText: 'A?', topicName: 'Java', difficultyId: 'easy' });
    fixture.detectChanges();
    const form: HTMLFormElement = fixture.nativeElement.querySelector('form');
    const event = new Event('submit', { cancelable: true });

    form.dispatchEvent(event);

    expect(sent?.map(q => q.questionText)).toEqual(['A?']);
    expect(event.defaultPrevented).toBeTrue();
  });

  it('a new composer starts from the topic, difficulty and type last sent', () => {
    fill(0, { questionText: 'A?', topicName: 'Docker', difficultyId: 'easy', questionType: 'behavioral' });
    component.submit();

    const next = TestBed.createComponent(SubmitQuestionsComponent);
    next.detectChanges();

    expect(next.componentInstance.rows.at(0).value).toEqual({ questionText: '', topicName: 'Docker', difficultyId: 'easy', questionType: 'behavioral' });
  });

  it('forgets a remembered difficulty that no longer exists', () => {
    localStorage.setItem(LAST_DEFAULTS_KEY, JSON.stringify({ topicName: 'Java', difficultyId: 'gone' }));

    const next = TestBed.createComponent(SubmitQuestionsComponent);
    next.detectChanges();

    expect(next.componentInstance.rows.at(0).value.topicName).toBe('Java');
    expect(next.componentInstance.rows.at(0).value.difficultyId).toBe('');
  });

  afterEach(() => localStorage.removeItem(LAST_DEFAULTS_KEY));

  it('does not send a question that is missing its topic or difficulty, and marks it', () => {
    fill(0, { questionText: 'A?' });

    component.submit();
    fixture.detectChanges();

    expect(sent).toBeNull();
    expect(component.error).not.toBe('');
    const errors = Array.from(fixture.nativeElement.querySelectorAll('.question-row .field-error')).map((e: any) => e.textContent.trim());
    expect(errors).toEqual(['Nhập chủ đề.', 'Chọn độ khó.']);
  });
});
