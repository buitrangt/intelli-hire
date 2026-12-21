import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AnswerResultComponent } from './answer-result.component';
import { AnswerEvaluation } from '../../../core/models/interview.model';

describe('AnswerResultComponent', () => {
  let fixture: ComponentFixture<AnswerResultComponent>;
  let el: HTMLElement;

  const render = (inputs: Partial<{ score: number; maxScore: number; feedback: string; sampleAnswer: string; evaluation: AnswerEvaluation }>) => {
    fixture = TestBed.createComponent(AnswerResultComponent);
    Object.entries({ score: 0, maxScore: 10, ...inputs }).forEach(([k, v]) => fixture.componentRef.setInput(k, v));
    fixture.detectChanges();
    el = fixture.nativeElement as HTMLElement;
  };

  beforeEach(() => TestBed.configureTestingModule({ imports: [AnswerResultComponent] }));

  it('shows the score out of its maximum with the level', () => {
    render({ score: 7.5, maxScore: 10, feedback: 'Bạn đúng ý chính.' });

    expect(el.querySelector('.score-num')?.textContent).toBe('7.5');
    expect(el.querySelector('.score-max')?.textContent).toBe('/10');
    expect(el.querySelector('.level-chip')?.textContent?.trim()).toBe('Tốt');
    expect(el.textContent).toContain('Bạn đúng ý chính.');
  });

  it('picks the level from the share of the maximum', () => {
    const level = (score: number, max: number) => {
      render({ score, maxScore: max, feedback: 'x' });
      return el.querySelector('.level-chip')?.textContent?.trim();
    };
    expect(level(7, 10)).toBe('Tốt');
    expect(level(4, 10)).toBe('Khá');
    expect(level(3.9, 10)).toBe('Cần cải thiện');
    expect(level(5, 5)).toBe('Tốt'); // a different maximum
  });

  it('shows the sub-scores, improvements, headline, tips and the sectioned model answer', () => {
    render({
      score: 4, feedback: 'Thiếu GC.',
      evaluation: {
        headline: 'Đúng hướng, còn thiếu',
        criteria: { structure: 7, specificity: 15, delivery: null },
        improvements: ['Nêu rõ cơ chế', 'Thêm ví dụ'],
        tips: ['Trả lời vài câu đầy đủ'],
        sample: { direct: 'JVM chạy bytecode.', reasoning: '', example: 'Cùng file jar chạy mọi nơi.', fit: null }
      }
    });

    const rows = Array.from(el.querySelectorAll('.criteria li')).map(li => li.querySelector('.criteria-label')?.textContent?.trim());
    expect(rows).toEqual(['Cấu trúc', 'Độ cụ thể']); // the missing sub-score is left out
    expect((el.querySelector('.criteria li:nth-child(2) .criteria-bar i') as HTMLElement).style.width).toBe('100%'); // clamped
    expect(Array.from(el.querySelectorAll('.improve-list')[0].querySelectorAll('li')).map(li => li.textContent?.trim()))
      .toEqual(['Nêu rõ cơ chế', 'Thêm ví dụ']);
    expect(el.querySelector('.headline')?.textContent).toContain('Đúng hướng, còn thiếu');
    expect(el.textContent).toContain('Để có nhận xét hữu ích hơn');
    const details = el.querySelector('details.sample-answer') as HTMLDetailsElement;
    expect(details.open).toBeFalse();
    expect(Array.from(details.querySelectorAll('dt')).map(dt => dt.textContent?.trim())).toEqual(['Trả lời trực tiếp', 'Ví dụ']);
  });

  it('shows all five rubric criteria in order when the model rated them', () => {
    render({
      score: 7.1, feedback: 'Khá ổn.',
      evaluation: { criteria: { correctness: 8, completeness: 6, structure: 7, specificity: 5, delivery: 9 } }
    });

    expect(Array.from(el.querySelectorAll('.criteria-label')).map(e => e.textContent?.trim()))
      .toEqual(['Độ đúng kỹ thuật', 'Độ đầy đủ', 'Cấu trúc', 'Độ cụ thể', 'Cách diễn đạt']);
  });

  it('uses English labels all over the card when the evaluation is in English', () => {
    render({
      score: 3, feedback: 'Your answer has no technical content.',
      evaluation: {
        language: 'en',
        headline: 'Not an answer',
        criteria: { structure: 0, specificity: 0, delivery: 0 },
        improvements: ['Explain a concurrency control mechanism'],
        tips: ['Mention database locking'],
        sample: { direct: 'Use an atomic update.', reasoning: 'It avoids races.', example: 'UPDATE with a condition.', fit: 'Prevents overselling.' }
      }
    });

    expect(el.querySelector('.score-label')?.textContent).toBe('score');
    expect(el.querySelector('.level-chip')?.textContent?.trim()).toBe('Needs work');
    expect(Array.from(el.querySelectorAll('.criteria-label')).map(e => e.textContent?.trim()))
      .toEqual(['Structure', 'Specificity', 'Delivery']);
    expect(Array.from(el.querySelectorAll('.block-label')).map(e => e.textContent?.trim()))
      .toEqual(['Areas for improvement', 'Feedback']);
    expect(el.querySelector('.tips-label')?.textContent).toBe('For more useful feedback');
    expect(el.querySelector('details.sample-answer summary')?.textContent).toBe('Show sample answer');
    expect(Array.from(el.querySelectorAll('.sample-parts dt')).map(e => e.textContent?.trim()))
      .toEqual(['Direct answer', 'Reasoning', 'Example', 'Fit for the role']);
    // nothing of the Vietnamese frame is left
    expect(el.textContent).not.toMatch(/Cần cải thiện|Nhận xét|Cấu trúc|điểm|Xem câu trả lời mẫu/);
  });

  it('is only the score and the comment for an answer graded before the evaluation existed', () => {
    render({ score: 6, feedback: 'Khá ổn.' });

    expect(el.querySelector('.criteria')).toBeNull();
    expect(el.querySelector('.improve-list')).toBeNull();
    expect(el.querySelector('details.sample-answer')).toBeNull();
    expect(el.textContent).toContain('Khá ổn.');
  });

  it('shows the plain model answer when there are no sections', () => {
    render({ score: 6, feedback: 'ok', sampleAnswer: 'Câu mẫu dạng chữ.' });

    expect(el.querySelector('details.sample-answer p')?.textContent).toContain('Câu mẫu dạng chữ.');
    expect(el.querySelector('details.sample-answer dl')).toBeNull();
  });
});
