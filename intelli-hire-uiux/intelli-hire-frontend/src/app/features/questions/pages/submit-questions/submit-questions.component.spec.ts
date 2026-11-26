import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { SubmitQuestionsComponent } from './submit-questions.component';
import { QuestionSubmissionService } from '../../services/question-submission.service';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';
import { QuestionRequest } from '../../../../core/models/question.model';

describe('SubmitQuestionsComponent (composer inside "Câu hỏi đã gửi")', () => {
  let fixture: ComponentFixture<SubmitQuestionsComponent>;
  let component: SubmitQuestionsComponent;
  let sent: QuestionRequest[] | null;

  beforeEach(async () => {
    sent = null;
    await TestBed.configureTestingModule({
      imports: [SubmitQuestionsComponent],
      providers: [
        {
          provide: QuestionTaxonomyService,
          useValue: { getTopicTree: () => of([]), getDifficulties: () => of([]) }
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

  it('turns each pasted line into a row, filling the empty row first', () => {
    component.pasteControl.setValue('First?\n\n  Second?  \nThird?');
    component.addPasted();

    expect(component.rows.controls.map(r => r.value.questionText)).toEqual(['First?', 'Second?', 'Third?']);
  });

  it('stops at the submission limit and says so', () => {
    component.pasteControl.setValue(Array.from({ length: component.maxRows + 3 }, (_, i) => `Q${i}?`).join('\n'));
    component.addPasted();

    expect(component.rows.length).toBe(component.maxRows);
    expect(component.error).toContain(String(component.maxRows));
  });

  it('sends typed topic names, no tags, the default unless a row overrides it', () => {
    component.defaults.patchValue({ topicName: '  Java ', difficultyId: 'easy' });
    component.rows.at(0).patchValue({ questionText: 'A?' });
    component.addRow('B?');
    component.rows.at(1).patchValue({ topicName: 'Docker', difficultyId: 'hard' });
    component.addRow('   ');

    component.submit();

    expect(sent?.map(q => [q.questionText, q.topicName, q.difficultyId, q.tagIds.length])).toEqual([
      ['A?', 'Java', 'easy', 0],
      ['B?', 'Docker', 'hard', 0]
    ]);
    expect(sent?.every(q => q.topicId === undefined)).toBeTrue();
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
  });

  it('does not send without a topic and a difficulty', () => {
    component.rows.at(0).patchValue({ questionText: 'A?' });

    component.submit();

    expect(sent).toBeNull();
    expect(component.error).not.toBe('');
  });
});
