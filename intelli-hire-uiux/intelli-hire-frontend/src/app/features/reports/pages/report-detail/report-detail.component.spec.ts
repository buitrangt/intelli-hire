import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, fakeAsync, TestBed, tick } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { ActivatedRoute, convertToParamMap, Params, provideRouter, Router } from '@angular/router';
import { ReportDetailComponent } from './report-detail.component';

describe('ReportDetailComponent (the detailed grade of each question)', () => {
  let fixture: ComponentFixture<ReportDetailComponent>;
  let http: HttpTestingController;

  const report = {
    id: 'r1', session_id: '7', user_id: 5, topic: 'Java', total_score: 11, max_score: 20, summary: '', roadmap_json: null,
    total_questions: 2, status: 'COMPLETED', skill_scores: [], created_at: '', last_updated_at: '',
    question_scores: [
      { id: 'a', question_id: 'q1', question_text: 'JVM là gì?', answer_text: 'Máy ảo', score: 7, max_score: 10, feedback: 'Đúng ý chính.', skill_name: '', created_at: '' },
      { id: 'b', question_id: 'q2', question_text: 'GC là gì?', answer_text: 'Thu gom rác', score: 4, max_score: 10, feedback: 'Cũ: thiếu ý.', skill_name: '', created_at: '' }
    ]
  };
  const grading = {
    id: 'g1', session_id: '7', user_id: '5', topic: 'Java', status: 'COMPLETED', total_questions: 2, total_score: 11, max_score: 20, created_at: '',
    results: [
      { question_id: 'q1', question_text: 'JVM là gì?', answer_text: 'Máy ảo', skill_name: '', score: 7, max_score: 10, feedback: 'Đúng ý chính.',
        evaluation: { headline: 'Đúng hướng', criteria: { structure: 7, specificity: 6, delivery: 8 }, improvements: ['Nêu rõ cơ chế'], tips: [], sample: { direct: 'JVM chạy bytecode.' } } },
      { question_id: 'q2', question_text: 'GC là gì?', answer_text: 'Thu gom rác', skill_name: '', score: 4, max_score: 10, feedback: 'Cũ: thiếu ý.' }
    ]
  };

  const mount = (params: Params, queryParams: Params = {}) => {
    TestBed.configureTestingModule({
      imports: [ReportDetailComponent],
      providers: [
        provideHttpClient(), provideHttpClientTesting(), provideNoopAnimations(), provideRouter([]),
        { provide: ActivatedRoute, useValue: { snapshot: {
          paramMap: convertToParamMap(params), queryParamMap: convertToParamMap(queryParams), data: {}
        } } }
      ]
    });
    fixture = TestBed.createComponent(ReportDetailComponent);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  };

  const setup = (answerGrading: () => void) => {
    mount({ id: 'r1' });
    http.expectOne(r => r.url.endsWith('/v1/reports/r1')).flush({ success: true, data: report });
    answerGrading();
    fixture.detectChanges();
  };

  afterEach(() => http.verify());

  it('shows the interview answers immediately when its report is missing', () => {
    mount({ sessionId: '7' });
    http.expectOne('/api/v1/reports/session/7').flush(
      { error_code: 'RPT_001' }, { status: 404, statusText: 'Not Found' }
    );
    http.expectOne('/api/v1/interviews/sessions/7').flush({ data: {
      topic: 'Java', status: 'COMPLETED', questions: [
        { question_id: 'q1', question_order: 1, question_text: 'JVM là gì?' },
        { question_id: 'q2', question_order: 2, question_text: 'GC là gì?' }
      ],
      answers: [{ question_id: 'q1', answer_text: 'Máy ảo Java' }]
    } });
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Phiên này hiện chưa có báo cáo.');
    expect(el.textContent).toContain('Máy ảo Java');
    expect(el.textContent).toContain('Chưa trả lời');
    expect(el.querySelector('.btn-regen')).toBeNull();
    const navigate = spyOn(TestBed.inject(Router), 'navigate');
    el.querySelector<HTMLButtonElement>('.back-btn')!.click();
    expect(navigate).toHaveBeenCalledWith(['/interviews']);
  });

  it('waits briefly for a missing report when opened from a just-finished interview', fakeAsync(() => {
    mount({ sessionId: '7' }, { waitForReport: 'true' });
    http.expectOne('/api/v1/reports/session/7').flush(
      { error_code: 'RPT_001' }, { status: 404, statusText: 'Not Found' }
    );
    http.expectNone('/api/v1/interviews/sessions/7');
    tick(2000);
    http.expectOne('/api/v1/reports/session/7').flush({ data: report });
    http.expectOne('/api/v1/gradings/session/7').flush({ data: grading });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Tổng điểm');
  }));

  it('shows a service failure without treating the report as missing or retrying it', fakeAsync(() => {
    mount({ sessionId: '7' }, { waitForReport: 'true' });
    http.expectOne('/api/v1/reports/session/7').flush(null, { status: 503, statusText: 'Unavailable' });
    tick(2000);
    http.expectNone('/api/v1/reports/session/7');
    http.expectNone('/api/v1/interviews/sessions/7');
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Không tải được báo cáo.');
  }));

  it('shows the result card for a question that has a detailed grade, and the plain comment for one that has not', () => {
    setup(() => http.expectOne(r => r.url.endsWith('/v1/gradings/session/7')).flush({ success: true, data: grading }));

    const el = fixture.nativeElement as HTMLElement;
    const cards = el.querySelectorAll('app-answer-result');
    expect(cards.length).toBe(1);
    expect(cards[0].querySelector('.level-chip')?.textContent?.trim()).toBe('Tốt');
    expect(cards[0].querySelectorAll('.criteria li').length).toBe(3);
    expect(cards[0].querySelector('.improve-list li')?.textContent).toContain('Nêu rõ cơ chế');
    // the question without an evaluation keeps the old comment block
    expect(el.querySelector('.q-feedback .feedback-text')?.textContent).toContain('Cũ: thiếu ý.');
    // the user's own answers stay
    expect(el.textContent).toContain('Máy ảo');
  });

  it('keeps the plain comments when the detailed grades cannot be loaded', () => {
    setup(() => http.expectOne(r => r.url.endsWith('/v1/gradings/session/7'))
      .flush({ success: false }, { status: 502, statusText: 'Bad Gateway' }));

    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelectorAll('app-answer-result').length).toBe(0);
    expect(el.querySelectorAll('.q-feedback').length).toBe(2);
  });

  it('requests generation without submitting content and shows the generated practice steps', fakeAsync(() => {
    setup(() => http.expectOne(r => r.url.endsWith('/v1/gradings/session/7')).flush({ data: grading }));
    const el = fixture.nativeElement as HTMLElement;
    const createButton = el.querySelector<HTMLButtonElement>('.btn-regen')!;
    expect(createButton.textContent).toContain('Tạo tóm tắt và lộ trình');
    createButton.click();
    const request = http.expectOne(r => r.url.endsWith('/v1/reports/r1/regenerate') && r.method === 'POST');
    expect(request.request.body).toBeNull();
    request.flush({ success: true }, { status: 202, statusText: 'Accepted' });
    fixture.detectChanges();
    expect(createButton.disabled).toBeTrue();
    expect(el.querySelector('.roadmap-status')?.textContent).toContain('Đang tạo');

    tick(0);
    http.expectOne(r => r.url.endsWith('/v1/reports/r1')).flush({
      data: {
        ...report,
        generation_status: 'COMPLETED',
        summary: 'Cần giải thích rõ hơn về GC.',
        roadmap_json: { version: 1, steps: [
          { skill: 'GC', reason: 'Giải thích các thế hệ', exercise: 'Đọc GC log', success_criterion: 'Phân biệt minor GC và full GC' }
        ] }
      }
    });
    fixture.detectChanges();
    expect(el.querySelector('.summary-text')?.textContent).toContain('Cần giải thích rõ hơn về GC.');
    expect(el.querySelector('ol.roadmap-steps li')?.textContent).toContain('Đọc GC log');
    expect(createButton.disabled).toBeFalse();
  }));
});
