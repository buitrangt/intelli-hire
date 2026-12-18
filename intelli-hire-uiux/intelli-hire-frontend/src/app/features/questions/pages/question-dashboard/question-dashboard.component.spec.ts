import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { QuestionDashboardComponent } from './question-dashboard.component';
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
            getDifficulties: () => throwError(() => new Error('down'))
          }
        }
      ]
    });
    const fixture = TestBed.createComponent(QuestionDashboardComponent);
    fixture.detectChanges();
    return fixture.nativeElement;
  }

  it('is a compact list of the catalogs, with no activity feed or metric cards', () => {
    const page = render();
    const rows = Array.from(page.querySelectorAll('.catalog-row')).map(row => row.querySelector('.catalog-name')!.textContent!.trim());

    expect(rows).toEqual(['Chủ đề', 'Mức độ khó']);
    expect(page.textContent).not.toContain('Hoạt động gần đây');
  });

  it('shows each catalog size, and a dash when one could not be read', () => {
    const counts = Array.from(render().querySelectorAll('.catalog-count')).map(c => c.textContent!.trim());

    expect(counts).toEqual(['3 chủ đề', '— mức']);
  });
});
