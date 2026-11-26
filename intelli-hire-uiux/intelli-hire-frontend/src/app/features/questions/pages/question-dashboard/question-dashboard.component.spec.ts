import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { QuestionDashboardComponent } from './question-dashboard.component';
import { QuestionStudyArticleService } from '../../services/question-study-article.service';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';

describe('QuestionDashboardComponent (admin "Danh mục")', () => {
  function render(): HTMLElement {
    TestBed.configureTestingModule({
      imports: [QuestionDashboardComponent],
      providers: [
        provideRouter([]),
        {
          provide: QuestionTaxonomyService,
          useValue: {
            getTopics: () => of([{}, {}, {}]),
            getTags: () => throwError(() => new Error('down')),
            getDifficulties: () => of([{}, {}])
          }
        },
        { provide: QuestionStudyArticleService, useValue: { getAll: () => of({ totalElements: 7 }) } }
      ]
    });
    const fixture = TestBed.createComponent(QuestionDashboardComponent);
    fixture.detectChanges();
    return fixture.nativeElement;
  }

  it('is a compact list of the catalogs, with no activity feed or metric cards', () => {
    const page = render();
    const rows = Array.from(page.querySelectorAll('.catalog-row')).map(row => row.querySelector('.catalog-name')!.textContent!.trim());

    expect(rows).toEqual(['Chủ đề', 'Thẻ', 'Mức độ khó', 'Bài học', 'Nhập hàng loạt']);
    expect(page.textContent).not.toContain('Hoạt động gần đây');
  });

  it('shows each catalog size, and a dash when one could not be read', () => {
    const counts = Array.from(render().querySelectorAll('.catalog-count')).map(c => c.textContent!.trim());

    expect(counts).toEqual(['3 chủ đề', '— thẻ', '2 mức', '7 bài']);
  });
});
