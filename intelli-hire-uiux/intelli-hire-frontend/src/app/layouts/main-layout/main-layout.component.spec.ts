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

  for (const page of ['overview', 'topics', 'tags', 'difficulties', 'articles', 'bulk-import']) {
    it(`keeps "Câu hỏi" lit on the admin catalog page ${page} (reached from its "Danh mục" button)`, () => {
      expect(activeLabel(`/questions/${page}`, true)).toBe('Câu hỏi');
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
