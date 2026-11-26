import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { of } from 'rxjs';
import { AdminQuestionsComponent } from './admin-questions.component';
import { AdminQuestionService } from '../../../../core/services/admin-question.service';
import { QuestionTaxonomyService } from '../../../questions/services/question-taxonomy.service';
import { QuestionResponse, QuestionType } from '../../../../core/models/question.model';

const LONG_TEXT = 'Giải thích chi tiết cơ chế hoạt động của synchronized trong Java, '
  + 'so sánh với ReentrantLock và cho ví dụ khi nào nên dùng từng loại trong một hệ thống thật.';

const PENDING: QuestionResponse = {
  id: 'q1', topicId: 't1', difficultyId: 'd1', questionText: LONG_TEXT, questionType: QuestionType.TECHNICAL,
  tags: [{ id: 'g1', name: 'concurrency' } as never], active: true, status: 'PENDING',
  submittedBy: 'son', createdAt: '2026-11-26T10:00:00Z'
};

describe('AdminQuestionsComponent review detail', () => {
  let fixture: ComponentFixture<AdminQuestionsComponent>;
  let el: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AdminQuestionsComponent],
      providers: [
        provideRouter([]),
        provideNoopAnimations(),
        {
          provide: AdminQuestionService,
          useValue: {
            listAll: () => of({ content: [PENDING], page: 0, size: 20, totalElements: 1, totalPages: 1 }),
            refreshPendingCount: () => {}
          }
        },
        {
          provide: QuestionTaxonomyService,
          useValue: {
            getTopicTree: () => of([{ id: 't1', name: 'Java', children: [] }]),
            getDifficulties: () => of([{ id: 'd1', name: 'HARD' }])
          }
        }
      ]
    }).compileComponents();
    fixture = TestBed.createComponent(AdminQuestionsComponent);
    fixture.detectChanges();
    el = fixture.nativeElement;
  });

  afterEach(() => fixture.destroy());

  it('shows only a cut-down question until the row is opened', () => {
    expect(el.textContent).not.toContain(LONG_TEXT);
    expect(el.querySelector('.detail-row')).toBeNull();
  });

  it('"Xem" opens the full question with its difficulty, tags and approve/reject buttons', () => {
    const view = Array.from(el.querySelectorAll<HTMLButtonElement>('.action-btn.view'))[0];
    view.click();
    fixture.detectChanges();

    const detail = el.querySelector('.detail-row') as HTMLElement;
    expect(detail.textContent).toContain(LONG_TEXT);
    expect(detail.textContent).toContain('HARD');
    expect(detail.textContent).toContain('concurrency');
    expect(detail.querySelector('.action-btn.approve')).not.toBeNull();
    expect(detail.querySelector('.action-btn.reject')).not.toBeNull();

    view.click();
    fixture.detectChanges();
    expect(el.querySelector('.detail-row')).toBeNull();
  });
});
