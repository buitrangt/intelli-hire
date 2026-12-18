import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';
import { QuestionDetailComponent } from './question-detail.component';
import { AuthService } from '../../../../core/services/auth.service';
import { QuestionBankService } from '../../services/question-bank.service';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';
import { QuestionType } from '../../../../core/models/question.model';

const QUESTION = {
  id: 'q1', topicId: 't1', topicName: 'Java', difficultyId: 'd1', questionText: 'Q?',
  questionType: QuestionType.TECHNICAL, active: true, status: 'APPROVED', createdAt: '2026-11-26T10:00:00Z',
  // An older API may still send tags: the page must not show them.
  tags: [{ id: 'g1', name: 'concurrency' }]
};

describe('QuestionDetailComponent', () => {
  let fixture: ComponentFixture<QuestionDetailComponent>;
  let page: HTMLElement;
  let deleteResult: Observable<unknown>;
  let deleted: string[];

  function render(isAdmin: boolean): void {
    deleted = [];
    TestBed.configureTestingModule({
      imports: [QuestionDetailComponent],
      providers: [
        provideRouter([]),
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: convertToParamMap({ id: 'q1' }) } } },
        { provide: AuthService, useValue: { isAdmin } },
        {
          provide: QuestionBankService,
          useValue: {
            getById: () => of(QUESTION),
            getRubric: () => of(null),
            delete: (id: string) => { deleted.push(id); return deleteResult; }
          }
        },
        { provide: QuestionTaxonomyService, useValue: { getTopics: () => of([]), getDifficulties: () => of([]) } }
      ]
    });
    fixture = TestBed.createComponent(QuestionDetailComponent);
    fixture.detectChanges();
    page = fixture.nativeElement;
  }

  it('a user gets no edit/delete buttons and goes back to their own submissions', () => {
    render(false);

    expect(page.querySelector('.admin-edit')).toBeNull();
    expect(page.querySelector('.admin-delete')).toBeNull();
    const back = page.querySelector('.back-btn')!;
    expect(back.getAttribute('href')).toBe('/questions/submitted');
    expect(back.textContent).toContain('Quay lại Câu hỏi đã gửi');
  });

  it('an admin gets "Sửa" to the edit page and goes back to the admin list', () => {
    render(true);

    expect(page.querySelector('.admin-edit')!.getAttribute('href')).toBe('/questions/q1/edit');
    expect(page.querySelector('.back-btn')!.getAttribute('href')).toBe('/admin/questions');
    expect(page.textContent).toContain('Java');
  });

  it('shows no tag chips and no related-articles section', () => {
    render(false);

    expect(page.querySelector('[aria-label="Thẻ"]')).toBeNull();
    expect(page.querySelector('.article-card')).toBeNull();
    expect(page.textContent).not.toContain('concurrency');
    expect(page.textContent).not.toContain('Bài học liên quan');
  });

  it('"Xoá" asks in-page first, then deletes and returns to the admin list', () => {
    deleteResult = of(undefined);
    render(true);
    const navigate = spyOn(TestBed.inject(Router), 'navigateByUrl').and.resolveTo(true);

    (page.querySelector('.admin-delete') as HTMLButtonElement).click();
    fixture.detectChanges();
    expect(deleted).toEqual([]);

    (page.querySelector('.confirm-delete') as HTMLButtonElement).click();
    fixture.detectChanges();
    expect(deleted).toEqual(['q1']);
    expect(navigate).toHaveBeenCalledWith('/admin/questions');
  });

  it('shows the error when the delete fails and stays on the page', () => {
    deleteResult = throwError(() => ({ status: 500, error: { message: 'Không xoá được' } }));
    render(true);
    const navigate = spyOn(TestBed.inject(Router), 'navigateByUrl');

    (page.querySelector('.admin-delete') as HTMLButtonElement).click();
    fixture.detectChanges();
    (page.querySelector('.confirm-delete') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(page.querySelector('.delete-error')?.textContent).toContain('Không xoá được');
    expect(navigate).not.toHaveBeenCalled();
  });
});
