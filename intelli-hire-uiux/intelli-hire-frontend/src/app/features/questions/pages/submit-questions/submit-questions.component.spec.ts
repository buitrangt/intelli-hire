import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { of } from 'rxjs';
import { SubmitQuestionsComponent } from './submit-questions.component';
import { QuestionSubmissionService } from '../../services/question-submission.service';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';
import { QuestionRequest } from '../../../../core/models/question.model';

describe('SubmitQuestionsComponent', () => {
  let fixture: ComponentFixture<SubmitQuestionsComponent>;
  let component: SubmitQuestionsComponent;
  let submitted: QuestionRequest[] | null;

  beforeEach(async () => {
    submitted = null;
    await TestBed.configureTestingModule({
      imports: [SubmitQuestionsComponent],
      providers: [
        provideRouter([]),
        {
          provide: QuestionTaxonomyService,
          useValue: { getTopicTree: () => of([]), getDifficulties: () => of([]), getTags: () => of([]) }
        },
        {
          provide: QuestionSubmissionService,
          useValue: { submitMany: (list: QuestionRequest[]) => { submitted = list; return of([]); } }
        }
      ]
    }).compileComponents();
    fixture = TestBed.createComponent(SubmitQuestionsComponent);
    component = fixture.componentInstance;
    spyOn(TestBed.inject(Router), 'navigate').and.resolveTo(true);
    fixture.detectChanges();
  });

  it('turns each pasted line into a row, filling the empty row first', () => {
    component.pasteControl.setValue('First?\n\n  Second?  \nThird?');
    component.addPasted();

    expect(component.rows.length).toBe(3);
    expect(component.rows.controls.map(r => r.value.questionText)).toEqual(['First?', 'Second?', 'Third?']);
  });

  it('stops at the submission limit and says so', () => {
    component.pasteControl.setValue(Array.from({ length: component.maxRows + 3 }, (_, i) => `Q${i}?`).join('\n'));
    component.addPasted();

    expect(component.rows.length).toBe(component.maxRows);
    expect(component.error).toContain(String(component.maxRows));
  });

  it('sends only filled rows, with the defaults unless a row overrides them', () => {
    component.defaults.patchValue({ topicId: 'java', difficultyId: 'easy' });
    component.rows.at(0).patchValue({ questionText: 'A?' });
    component.addRow('B?');
    component.rows.at(1).patchValue({ difficultyId: 'hard' });
    component.addRow('   ');

    component.submit();

    expect(submitted?.map(q => [q.questionText, q.topicId, q.difficultyId])).toEqual([
      ['A?', 'java', 'easy'],
      ['B?', 'java', 'hard']
    ]);
  });

  it('does not send without a default topic and difficulty', () => {
    component.rows.at(0).patchValue({ questionText: 'A?' });

    component.submit();

    expect(submitted).toBeNull();
    expect(component.error).not.toBe('');
  });
});
