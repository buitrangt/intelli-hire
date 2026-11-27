import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { Observable, of, throwError } from 'rxjs';
import { AdminQuestionsComponent } from './admin-questions.component';
import { AdminQuestionService } from '../../../../core/services/admin-question.service';
import { QuestionTaxonomyService } from '../../../questions/services/question-taxonomy.service';
import { PageResponse, QuestionResponse, QuestionType } from '../../../../core/models/question.model';

const LONG_TEXT = 'Giải thích chi tiết cơ chế hoạt động của synchronized trong Java, '
  + 'so sánh với ReentrantLock và cho ví dụ khi nào nên dùng từng loại trong một hệ thống thật.';

const PENDING: QuestionResponse = {
  id: 'q1', topicId: 't1', difficultyId: 'd1', questionText: LONG_TEXT, questionType: QuestionType.TECHNICAL,
  tags: [{ id: 'g1', name: 'concurrency' } as never], active: true, status: 'PENDING',
  submittedBy: 'son', createdAt: '2026-11-26T10:00:00Z'
};

const pageOf = (...content: QuestionResponse[]): PageResponse<QuestionResponse> =>
  ({ content, page: 0, size: 20, totalElements: content.length, totalPages: 1 });

describe('AdminQuestionsComponent', () => {
  let fixture: ComponentFixture<AdminQuestionsComponent>;
  let el: HTMLElement;

  function render(listAll: () => Observable<PageResponse<QuestionResponse>>): void {
    TestBed.configureTestingModule({
      imports: [AdminQuestionsComponent],
      providers: [
        provideRouter([]),
        provideNoopAnimations(),
        { provide: AdminQuestionService, useValue: { listAll, refreshPendingCount: () => {} } },
        {
          provide: QuestionTaxonomyService,
          useValue: {
            getTopics: () => of([{ id: 't1', name: 'Java', description: null, order: 0, active: true }]),
            getDifficulties: () => of([{ id: 'd1', name: 'HARD' }])
          }
        }
      ]
    });
    fixture = TestBed.createComponent(AdminQuestionsComponent);
    fixture.detectChanges();
    el = fixture.nativeElement;
  }

  afterEach(() => fixture.destroy());

  it('shows only a cut-down question until the row is opened', () => {
    render(() => of(pageOf(PENDING)));
    expect(el.textContent).not.toContain(LONG_TEXT);
    expect(el.querySelector('.detail-row')).toBeNull();
  });

  it('"Xem" opens the full question with its difficulty, tags and approve/reject buttons', () => {
    render(() => of(pageOf(PENDING)));
    const view = Array.from(el.querySelectorAll<HTMLButtonElement>('.action-btn.view'))[0];
    view.click();
    fixture.detectChanges();

    const detail = el.querySelector('.detail-row') as HTMLElement;
    expect(detail.textContent).toContain(LONG_TEXT);
    expect(detail.textContent).toContain('HARD');
    expect(detail.textContent).toContain('Java');
    expect(detail.textContent).toContain('concurrency');
    expect(detail.querySelector('.action-btn.approve')).not.toBeNull();
    expect(detail.querySelector('.action-btn.reject')).not.toBeNull();

    view.click();
    fixture.detectChanges();
    expect(el.querySelector('.detail-row')).toBeNull();
  });

  it('offers "Lưu trữ" for an approved question but not for a rejected one (no way round to APPROVED)', () => {
    render(() => of(pageOf({ ...PENDING, id: 'a', status: 'APPROVED' }, { ...PENDING, id: 'r', status: 'REJECTED' })));
    const rows = Array.from(el.querySelectorAll('tbody tr:not(.detail-row)'));

    expect(rows[0].querySelector('.action-btn.archive')).not.toBeNull();
    expect(rows[1].querySelector('.action-btn.archive')).toBeNull();
    expect(rows[1].querySelector('.action-btn.restore')).toBeNull();
  });

  it('shows an error state, not "no questions", when the list cannot be loaded', () => {
    render(() => throwError(() => ({ status: 500, error: { message: 'Máy chủ lỗi' } })));

    expect(el.querySelector('.load-error')?.textContent).toContain('Máy chủ lỗi');
    expect(el.textContent).not.toContain('Không tìm thấy câu hỏi nào.');
  });
});
