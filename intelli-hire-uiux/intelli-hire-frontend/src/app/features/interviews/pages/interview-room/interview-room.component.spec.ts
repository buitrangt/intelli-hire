import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';
import { MatDialog } from '@angular/material/dialog';
import { Subject, of, throwError } from 'rxjs';
import { InterviewRoomComponent } from './interview-room.component';
import { InterviewWebSocketService } from '../../services/interview-websocket.service';
import { InterviewService } from '../../services/interview.service';
import { GradingService } from '../../services/grading.service';
import { AuthService } from '../../../../core/services/auth.service';
import { QuestionMessage } from '../../../../core/models/interview.model';

describe('InterviewRoomComponent (grade each answer, then the next question)', () => {
  let fixture: ComponentFixture<InterviewRoomComponent>;
  let component: InterviewRoomComponent;
  let question$: Subject<QuestionMessage>;
  let connected$: Subject<boolean>;
  let ws: jasmine.SpyObj<InterviewWebSocketService> & { question$: Subject<QuestionMessage>; connected$: Subject<boolean>; error$: Subject<string> };
  let router: Router;

  const msg = (m: Partial<QuestionMessage>): QuestionMessage => ({
    type: 'QUESTION', question_id: 'q1', question_text: 'JVM là gì?', question_order: 1, total_questions: 2, ...m
  });

  beforeEach(() => {
    question$ = new Subject<QuestionMessage>();
    connected$ = new Subject<boolean>();
    ws = Object.assign(
      jasmine.createSpyObj('InterviewWebSocketService',
        ['connect', 'disconnect', 'startInterview', 'submitAnswer', 'nextQuestion']),
      { question$, connected$, error$: new Subject<string>(), isConnected: true }
    ) as never;

    TestBed.configureTestingModule({
      imports: [InterviewRoomComponent],
      providers: [
        provideNoopAnimations(),
        provideRouter([]),
        { provide: InterviewWebSocketService, useValue: ws },
        { provide: InterviewService, useValue: { getDetail: () => throwError(() => new Error('x')), endSession: () => of({}) } },
        { provide: GradingService, useValue: { getBySessionId: () => throwError(() => new Error('pending')) } },
        { provide: AuthService, useValue: { currentUser: { accountId: 42 } } },
        { provide: MatDialog, useValue: { open: () => ({ afterClosed: () => of(true) }) } },
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: convertToParamMap({ id: '7' }) } } }
      ]
    });
    fixture = TestBed.createComponent(InterviewRoomComponent);
    component = fixture.componentInstance;
    router = TestBed.inject(Router);
    fixture.detectChanges();
    connected$.next(true);
    question$.next(msg({}));
    fixture.detectChanges();
  });

  afterEach(() => fixture.destroy());

  const text = () => (fixture.nativeElement as HTMLElement).textContent ?? '';

  it('waits for the grade after an answer instead of showing the next question', () => {
    component.answerForm.setValue({ answerText: 'Máy ảo Java' });
    component.submitAnswer();
    fixture.detectChanges();

    expect(ws.submitAnswer).toHaveBeenCalled();
    expect(component.state).toBe('submitting');
    expect(text()).toContain('Đang chấm điểm');
  });

  it('shows score, comment and a collapsed model answer, then the next button', () => {
    component.answerForm.setValue({ answerText: 'Máy ảo Java' });
    component.submitAnswer();
    question$.next(msg({
      type: 'FEEDBACK', score: 7, max_score: 10,
      feedback: 'Đúng ý chính, thiếu GC.', sample_answer: 'JVM chạy bytecode, có GC.'
    }));
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(component.state).toBe('feedback');
    expect(el.querySelector('.score-num')?.textContent).toBe('7');
    expect(el.querySelector('.score-max')?.textContent).toBe('/10');
    expect(text()).toContain('Đúng ý chính, thiếu GC.');
    const details = el.querySelector('details.sample-answer') as HTMLDetailsElement;
    expect(details).toBeTruthy();
    expect(details.open).toBeFalse();
    expect(el.querySelector('textarea#ir-answer')).toBeNull();
    expect(el.querySelector('.feedback-card .btn-primary')?.textContent).toContain('Câu tiếp theo');
  });

  it('shows the level, the three sub-scores, what to improve, a headline and the sectioned model answer', () => {
    question$.next(msg({
      type: 'FEEDBACK', score: 6.5, max_score: 10, feedback: 'Bạn đúng ý chính. Thiếu GC.', sample_answer: 'JVM chạy bytecode.',
      evaluation: {
        headline: 'Đúng hướng, còn thiếu',
        criteria: { structure: 7, specificity: 5, delivery: 8 },
        improvements: ['Nêu rõ cơ chế', 'Thêm ví dụ thực tế', 'Nói về GC'],
        tips: [],
        sample: { direct: 'JVM chạy bytecode.', reasoning: 'Bytecode độc lập nền tảng.', example: 'Cùng file jar chạy trên Windows và Linux.', fit: null }
      }
    }));
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('.level-chip')?.textContent?.trim()).toBe('Khá');
    const rows = Array.from(el.querySelectorAll('.criteria li')).map(li => li.querySelector('.criteria-label')?.textContent?.trim());
    expect(rows).toEqual(['Cấu trúc', 'Độ cụ thể', 'Cách diễn đạt']);
    expect((el.querySelector('.criteria li:nth-child(2) .criteria-bar i') as HTMLElement).style.width).toBe('50%');
    expect(Array.from(el.querySelectorAll('.improve-list li')).map(li => li.textContent?.trim()))
      .toEqual(['Nêu rõ cơ chế', 'Thêm ví dụ thực tế', 'Nói về GC']);
    expect(el.querySelector('.headline')?.textContent).toContain('Đúng hướng, còn thiếu');
    expect(text()).toContain('Bạn đúng ý chính. Thiếu GC.');
    expect(text()).not.toContain('Để có nhận xét hữu ích hơn'); // no tips for a decent answer
    // the model answer is in sections, the empty part left out, and collapsed
    const details = el.querySelector('details.sample-answer') as HTMLDetailsElement;
    expect(details.open).toBeFalse();
    expect(Array.from(details.querySelectorAll('dt')).map(dt => dt.textContent?.trim()))
      .toEqual(['Trả lời trực tiếp', 'Giải thích', 'Ví dụ']);
  });

  it('speaks English around the card when the interview is in English', () => {
    question$.next(msg({
      type: 'FEEDBACK', score: 6, max_score: 10, feedback: 'Close.',
      evaluation: { language: 'en', headline: 'On track', improvements: ['Add an example'] }
    }));
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('.feedback-card .btn-primary')?.textContent).toContain('Next question');
    expect(el.querySelector('.block-label')?.textContent).toContain('Areas for improvement');
    expect(el.textContent).not.toContain('Câu tiếp theo');
  });

  it('says in English that an answer could not be graded when the interview is in English', () => {
    component.session = { language: 'en' } as never;
    question$.next(msg({ type: 'FEEDBACK', grading_failed: true }));
    fixture.detectChanges();

    expect(text()).toContain('could not be graded now');
    expect((fixture.nativeElement as HTMLElement).querySelector('.feedback-card .btn-primary')?.textContent)
      .toContain('Next question');
  });

  it('shows tips for an answer too weak to coach', () => {
    question$.next(msg({
      type: 'FEEDBACK', score: 0, max_score: 10, feedback: 'Bạn chưa trả lời nội dung câu hỏi.',
      evaluation: {
        headline: 'Chưa phải câu trả lời',
        criteria: { structure: 0, specificity: 0, delivery: 0 },
        improvements: ['Nêu định nghĩa', 'Thêm ví dụ', 'Giải thích vì sao'],
        tips: ['Trả lời vài câu đầy đủ', 'Nêu một ví dụ thật'],
        sample: { direct: 'JVM là máy ảo Java.' }
      }
    }));
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('.level-chip')?.textContent?.trim()).toBe('Cần cải thiện');
    expect(text()).toContain('Để có nhận xét hữu ích hơn');
    expect(text()).toContain('Nêu một ví dụ thật');
    expect(el.querySelector('.headline')?.textContent).toContain('Chưa phải câu trả lời');
  });

  it('falls back to the plain model answer when there is no structured evaluation', () => {
    question$.next(msg({ type: 'FEEDBACK', score: 8, max_score: 10, feedback: 'tốt', sample_answer: 'Câu mẫu dạng chữ.' }));
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('.level-chip')?.textContent?.trim()).toBe('Tốt');
    expect(el.querySelector('.criteria')).toBeNull();
    expect(el.querySelector('.improve-list')).toBeNull();
    expect(el.querySelector('details.sample-answer p')?.textContent).toContain('Câu mẫu dạng chữ.');
    expect(el.querySelector('details.sample-answer dl')).toBeNull();
  });

  it('goes to the next question only when asked, and shows it', () => {
    question$.next(msg({ type: 'FEEDBACK', score: 5, max_score: 10, feedback: 'ok', sample_answer: 'mẫu' }));
    fixture.detectChanges();

    component.goNext();
    expect(ws.nextQuestion).toHaveBeenCalledOnceWith(7, 'q1', '42');
    component.goNext(); // double click
    expect(ws.nextQuestion).toHaveBeenCalledTimes(1);

    question$.next(msg({ question_id: 'q2', question_text: 'GC là gì?', question_order: 2 }));
    fixture.detectChanges();

    expect(component.state).toBe('question');
    expect(component.feedback).toBeNull();
    expect(component.advancing).toBeFalse();
    expect(text()).toContain('GC là gì?');
  });

  it('offers "Xem kết quả" after the last question and starts the final grading on SESSION_END', () => {
    question$.next(msg({ type: 'FEEDBACK', question_id: 'q2', question_order: 2, total_questions: 2,
      score: 9, max_score: 10, feedback: 'tốt', sample_answer: null }));
    fixture.detectChanges();

    expect(component.isLastQuestion).toBeTrue();
    expect((fixture.nativeElement as HTMLElement).querySelector('.feedback-card .btn-primary')?.textContent)
      .toContain('Xem kết quả');
    expect((fixture.nativeElement as HTMLElement).querySelector('details.sample-answer')).toBeNull();

    question$.next({ type: 'SESSION_END', question_id: null, question_text: null, question_order: null, total_questions: 2 });
    expect(component.state).toBe('grading');
  });

  it('lets the candidate go on when an answer could not be graded', () => {
    question$.next(msg({ type: 'FEEDBACK', grading_failed: true }));
    fixture.detectChanges();

    expect(text()).toContain('Chưa chấm được câu này');
    expect((fixture.nativeElement as HTMLElement).querySelector('.score-num')).toBeNull();
    component.goNext();
    expect(ws.nextQuestion).toHaveBeenCalled();
  });

  it('keeps the feedback and shows a retryable error when the next question fails to load', () => {
    question$.next(msg({ type: 'FEEDBACK', score: 4, max_score: 10, feedback: 'ok' }));
    component.goNext();

    question$.next({ type: 'ERROR', question_id: null, question_text: null, question_order: null, total_questions: null });
    fixture.detectChanges();

    expect(component.state).toBe('feedback');
    expect(component.advancing).toBeFalse();
    expect(component.answerError).toContain('Không chuyển sang câu tiếp theo');
  });

  it('colours the score by how good it is', () => {
    const tone = (score: number) => {
      question$.next(msg({ type: 'FEEDBACK', score, max_score: 10, feedback: 'x' }));
      fixture.detectChanges();
      const classes = (fixture.nativeElement as HTMLElement).querySelector('.feedback-score')!.className;
      return ['good', 'mid', 'low'].find(t => classes.includes('tone-' + t));
    };
    expect(tone(9)).toBe('good');
    expect(tone(5)).toBe('mid');
    expect(tone(2)).toBe('low');
  });

  it('counts the answered question as done in the progress bar once its feedback shows', () => {
    expect(component.doneCount).toBe(0);
    question$.next(msg({ type: 'FEEDBACK', score: 5, max_score: 10, feedback: 'ok' }));
    expect(component.doneCount).toBe(1);
  });

  it('keeps the router untouched while the interview goes on', () => {
    const navigate = spyOn(router, 'navigate');
    question$.next(msg({ type: 'FEEDBACK', score: 5, max_score: 10, feedback: 'ok' }));
    component.goNext();
    expect(navigate).not.toHaveBeenCalled();
  });
});
