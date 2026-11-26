import { Router } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { AdminQuestionService } from '../../core/services/admin-question.service';
import { ThemeService } from '../../core/services/theme.service';
import { MainLayoutComponent } from './main-layout.component';

/** Which sidebar entry lights up for a URL; built without a template, only the navigation logic. */
describe('MainLayoutComponent active sidebar link', () => {
  function activeLabel(url: string, isAdmin: boolean): string | undefined {
    const auth = { isAdmin, isSuperAdmin: false, hasPermission: () => true } as unknown as AuthService;
    const router = { url } as Router;
    const layout = new MainLayoutComponent(auth, {} as AdminQuestionService, {} as ThemeService, router);
    return layout.activeLink?.label;
  }

  it('shows the question catalog in the admin menu', () => {
    expect(activeLabel('/questions/overview', true)).toBe('Danh mục câu hỏi');
  });

  for (const page of ['topics', 'tags', 'difficulties', 'articles', 'random-lab', 'bulk-import']) {
    it(`keeps "Danh mục câu hỏi" lit on the admin ${page} tool`, () => {
      expect(activeLabel(`/questions/${page}`, true)).toBe('Danh mục câu hỏi');
    });
  }

  it('keeps "Câu hỏi" lit while an admin creates or opens a question', () => {
    expect(activeLabel('/questions/create', true)).toBe('Câu hỏi');
    expect(activeLabel('/questions/q1', true)).toBe('Câu hỏi');
  });

  it('keeps "Câu hỏi đã gửi" lit for a user on the create page', () => {
    expect(activeLabel('/questions/create', false)).toBe('Câu hỏi đã gửi');
  });
});
