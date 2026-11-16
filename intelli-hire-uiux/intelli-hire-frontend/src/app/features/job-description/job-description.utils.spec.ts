import { HttpErrorResponse } from '@angular/common/http';
import { describeJdError, scoreClass } from './job-description.utils';
import { clampCount } from './pages/jd-practice/jd-practice.component';

describe('job-description utils', () => {
  it('describeJdError maps backend codes to Vietnamese and falls back otherwise', () => {
    const err = (code: string) => new HttpErrorResponse({ status: 400, error: { code } });

    expect(describeJdError(err('JD_004'))).toContain('30000');
    expect(describeJdError(err('JD_005'))).toContain('CV');
    expect(describeJdError(err('OTHER'), 'fallback')).toBe('fallback');
  });

  it('scoreClass colours the 0-100 match score', () => {
    expect(scoreClass(80)).toBe('score-good');
    expect(scoreClass(60)).toBe('score-warn');
    expect(scoreClass(20)).toBe('score-danger');
    expect(scoreClass(null)).toBe('');
  });

  it('clampCount keeps the question count in 1..20', () => {
    expect(clampCount(0)).toBe(1);
    expect(clampCount(50)).toBe(20);
    expect(clampCount(Number('x'))).toBe(8);
  });
});
