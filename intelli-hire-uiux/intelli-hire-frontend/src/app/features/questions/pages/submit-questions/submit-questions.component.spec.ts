import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { SubmitQuestionsComponent } from './submit-questions.component';
import { QuestionSubmissionService } from '../../services/question-submission.service';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';
import { QuestionRequest } from '../../../../core/models/question.model';

const EMPTY_ROW = { questionText: '', topicId: '', difficultyId: '', questionType: '' };

describe('SubmitQuestionsComponent (composer inside "Câu hỏi đã gửi")', () => {
  let fixture: ComponentFixture<SubmitQuestionsComponent>;
  let component: SubmitQuestionsComponent;
  let sent: QuestionRequest[] | null;

  beforeEach(async () => {
    sent = null;
    await TestBed.configureTestingModule({
      imports: [SubmitQuestionsComponent],
      providers: [
        provideNoopAnimations(),
        {
          provide: QuestionTaxonomyService,
          useValue: {
            getTopics: () => of([{ id: 't-java', name: 'Java' }, { id: 't-docker', name: 'Docker' }]),
            getDifficulties: () => of([{ id: 'easy', name: 'EASY' }])
          }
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

  const fill = (i: number, v: Partial<typeof EMPTY_ROW>) => component.rows.at(i).patchValue(v);

  it('topic, difficulty and type are the same Material dropdown as the bank page: no free-text topic field', () => {
    component.addRow();
    fixture.detectChanges();
    const el: HTMLElement = fixture.nativeElement;

    const rows = el.querySelectorAll('.question-row');
    expect(rows.length).toBe(2);
    rows.forEach(row => {
      expect(row.querySelectorAll('input, select, datalist').length).toBe(0);
      expect(row.querySelectorAll('mat-select.question-select').length).toBe(3);
    });
    (rows[0].querySelector('mat-select .mat-mdc-select-trigger') as HTMLElement).click();
    fixture.detectChanges();
    const topicChoices = Array.from(document.querySelectorAll('mat-option')).map(o => o.textContent!.trim());
    expect(topicChoices).toEqual(['Docker', 'Java']);
  });

  it('a new row starts empty, not copied from the row above', () => {
    fill(0, { questionText: 'A?', topicId: 't-docker', difficultyId: 'easy', questionType: 'behavioral' });

    component.addRow();

    expect(component.rows.at(1).value).toEqual(EMPTY_ROW);
  });

  it('stops adding rows at the submission limit', () => {
    for (let i = 0; i < component.maxRows + 3; i++) component.addRow();

    expect(component.rows.length).toBe(component.maxRows);
    expect(component.canAddRow).toBeFalse();
  });

  it('sends each question with its own topic id, difficulty and type; skips blank rows; no tags', () => {
    fill(0, { questionText: ' A? ', topicId: 't-java', difficultyId: 'easy', questionType: 'technical' });
    component.addRow();
    fill(1, { questionText: 'B?', topicId: 't-docker', difficultyId: 'hard', questionType: 'coding' });
    component.addRow();

    component.submit();

    expect(sent?.map(q => [q.questionText, q.topicId, q.difficultyId, q.questionType])).toEqual([
      ['A?', 't-java', 'easy', 'technical'],
      ['B?', 't-docker', 'hard', 'coding']
    ]);
    expect(sent?.every(q => q.topicName === undefined && !('tagIds' in q))).toBeTrue();
  });

  it('after sending, tells the list how many were sent and leaves one empty row', () => {
    let count = -1;
    component.submitted.subscribe(n => (count = n));
    fill(0, { questionText: 'A?', topicId: 't-java', difficultyId: 'easy', questionType: 'technical' });

    component.submit();

    expect(count).toBe(1);
    expect(component.rows.length).toBe(1);
    expect(component.rows.at(0).value).toEqual(EMPTY_ROW);
  });

  it('sends when the "Gửi" button is clicked, without reloading the page', () => {
    fill(0, { questionText: 'A?', topicId: 't-java', difficultyId: 'easy', questionType: 'technical' });
    fixture.detectChanges();
    const form: HTMLFormElement = fixture.nativeElement.querySelector('form');
    const event = new Event('submit', { cancelable: true });

    form.dispatchEvent(event);

    expect(sent?.map(q => q.questionText)).toEqual(['A?']);
    expect(event.defaultPrevented).toBeTrue();
  });

  it('does not send a question missing its topic, difficulty or type, and marks each', () => {
    fill(0, { questionText: 'A?' });

    component.submit();
    fixture.detectChanges();

    expect(sent).toBeNull();
    expect(component.error).not.toBe('');
    const errors = Array.from(fixture.nativeElement.querySelectorAll('.question-row .field-error')).map((e: any) => e.textContent.trim());
    expect(errors).toEqual(['Chọn chủ đề.', 'Chọn độ khó.', 'Chọn loại.']);
  });
});
