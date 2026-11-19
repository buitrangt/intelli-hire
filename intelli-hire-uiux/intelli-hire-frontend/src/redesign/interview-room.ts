import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Api, errorMessage } from './api';
import { InterviewDetail, InterviewQuestion, interviewIsOpen, interviewLabels, interviewPath, questionOrder } from './interview-contracts';
import { Grading, optionalResult, Report } from './report-contracts';

@Component({
  imports: [RouterLink],
  template: `
    <div class="reading-width">
      <a class="back-link" routerLink="/interviews">← Về danh sách phỏng vấn</a>
      <header class="page-heading">
        <div><h1>Phòng phỏng vấn</h1>@if (session()) { <p>{{ session()?.topic }}</p> }</div>
        @if (session() && active()) {
          <button class="button secondary danger-action" type="button" [disabled]="busy()"
                  (click)="endError.set(''); confirmation.showModal()">Kết thúc phiên</button>
        }
      </header>

      @if (error()) {
        <div class="notice danger stack" role="alert">
          <p>{{ error() }}</p>
          @if (!session()) {
            <div><button type="button" class="button secondary" (click)="load()">Thử tải lại phiên</button></div>
          }
        </div>
      }
      @if (loading()) {
        <p class="notice" role="status">Đang tải phiên phỏng vấn…</p>
      } @else if (session()) {
        @if (active() && !started()) {
          <section class="card stack">
            <h2>Sẵn sàng bắt đầu</h2>
            <p>Phiên gồm {{ questions().length }} câu hỏi. Câu trả lời được lưu sau mỗi lần gửi.</p>
            <div><button class="button primary" type="button" [disabled]="busy()" (click)="start()">Bắt đầu phỏng vấn</button></div>
          </section>
        } @else if (active()) {
          <div class="stack">
            <section class="card interview-progress" aria-label="Tiến độ làm bài">
              <div class="spread">
                <strong>Tiến độ</strong><span class="muted" role="status">{{ answered() }} / {{ questions().length }} đã trả lời</span>
              </div>
              <progress [max]="questions().length || 1" [value]="answered()" aria-label="Số câu đã trả lời"></progress>
            </section>
            @if (current(); as question) {
              <section class="card stack">
                <p class="muted">Câu {{ question.question_order }} / {{ questions().length }}</p>
                <h2 id="active-interview-question" class="pre-line" aria-live="polite">{{ question.question_text }}</h2>
                <form class="stack" (submit)="submit($event)" aria-labelledby="active-interview-question">
                  <label>Câu trả lời
                    <textarea rows="9" maxlength="10000" required [value]="draft()" [readOnly]="busy()"
                              (input)="draft.set($any($event.target).value)"></textarea>
                  </label>
                  <div class="form-actions">
                    <button class="button primary" type="submit" [disabled]="busy() || !draft().trim()">
                      {{ busy() ? 'Đang gửi…' : 'Gửi câu trả lời' }}
                    </button>
                  </div>
                </form>
              </section>
            } @else {
              <section class="card stack">
                <h2>Đã hoàn tất phần trả lời</h2>
                <p>Kết thúc phiên để chuyển các câu trả lời sang chấm điểm.</p>
                <div><button class="button primary" type="button" [disabled]="busy()" (click)="finish()">
                  {{ busy() ? 'Đang kết thúc…' : 'Hoàn tất phiên' }}
                </button></div>
              </section>
            }
          </div>
        } @else {
          <section class="card stack">
            <h2>{{ session()?.status === 'EXPIRED' ? 'Phiên đã hết hạn' :
                gradingState() === 'waiting' ? 'Đang chấm điểm' :
                gradingState() === 'failed' ? 'Chấm điểm thất bại' : 'Đã kết thúc phiên' }}</h2>
            @switch (gradingState()) {
              @case ('waiting') { <p role="status">Các câu trả lời đã được lưu. Bạn có thể xem chi tiết phiên và quay lại xem báo cáo sau.</p> }
              @case ('delayed') { <p role="status">Kết quả vẫn đang được xử lý. Bạn có thể kiểm tra lại hoặc xem chi tiết phiên.</p> }
              @case ('failed') { <p role="status">Chưa có điểm cho phiên này.</p> }
            }
            <div class="actions">
              <a class="button primary" [routerLink]="['/interviews', id, 'detail']">Xem kết quả</a>
              @if (gradingState() === 'delayed') {
                <button class="button secondary" type="button" (click)="checkGrading()">Kiểm tra lại</button>
              }
            </div>
          </section>
        }
      }

      <dialog #confirmation aria-labelledby="room-end-title">
        <form class="stack" (submit)="confirmEnd($event, confirmation)">
          <h2 id="room-end-title">Kết thúc phiên phỏng vấn?</h2>
          <p>Câu chưa gửi sẽ không được tính điểm. Các câu đã gửi vẫn được lưu.</p>
          @if (endError()) { <p class="notice danger" role="alert">{{ endError() }}</p> }
          <div class="form-actions">
            <button class="button secondary" type="button" autofocus [disabled]="busy()" (click)="confirmation.close()">Huỷ</button>
            <button class="button danger-button" type="submit" [disabled]="busy()">
              {{ busy() ? 'Đang kết thúc…' : 'Kết thúc phiên' }}
            </button>
          </div>
        </form>
      </dialog>
    </div>
  `
})
export class InterviewRoom implements OnInit {
  private readonly api = inject(Api);
  private readonly destroyRef = inject(DestroyRef);
  readonly id = inject(ActivatedRoute).snapshot.paramMap.get('id')!;
  readonly session = signal<InterviewDetail | null>(null);
  readonly loading = signal(true);
  readonly busy = signal(false);
  readonly started = signal(false);
  readonly error = signal('');
  readonly endError = signal('');
  readonly draft = signal('');
  readonly gradingState = signal<'idle' | 'waiting' | 'delayed' | 'ready' | 'failed'>('idle');
  readonly questions = computed(() => this.session() ? questionOrder(this.session()!) : []);
  readonly active = computed(() => interviewIsOpen(this.session()?.status ?? ''));
  private readonly completed = computed(() => new Set(this.session()?.answers.map(answer => answer.question_id) ?? []));
  readonly answered = computed(() => this.questions().filter(question => this.completed().has(question.question_id)).length);
  readonly current = computed(() => this.questions().find(question => !this.completed().has(question.question_id)));
  private timer?: ReturnType<typeof setTimeout>;
  private disposed = false;

  constructor() {
    this.destroyRef.onDestroy(() => {
      this.disposed = true;
      clearTimeout(this.timer);
    });
  }

  ngOnInit(): void { void this.load(); }

  async load(): Promise<void> {
    this.loading.set(true);
    this.error.set('');
    try {
      const session = await this.read();
      this.session.set(session);
      this.started.set(session.answers.length > 0);
      if (session.status === 'COMPLETED') this.checkGrading();
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }

  start(): void { this.started.set(true); }

  async submit(event: Event): Promise<void> {
    event.preventDefault();
    const question = this.current();
    const answerText = this.draft().trim();
    if (!question || !answerText || this.busy() || !this.active()) return;
    this.busy.set(true);
    this.error.set('');
    try {
      await this.api.request('POST', interviewPath(this.id) + '/answers', {
        body: { question_id: question.question_id, answer_text: answerText }
      });
      this.session.update(item => item && ({
        ...item, answers: [...item.answers, { question_id: question.question_id, answer_text: answerText }]
      }));
      this.draft.set('');
      if (!this.current()) await this.closeSession();
    } catch (error) {
      const accepted = await this.reconcile(question);
      if (!accepted || (this.active() && !this.current())) this.error.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }

  confirmEnd(event: Event, dialog: HTMLDialogElement): void {
    event.preventDefault();
    void this.finish(dialog);
  }

  async finish(dialog?: HTMLDialogElement): Promise<void> {
    if (this.busy() || !this.active()) return;
    this.busy.set(true);
    this.error.set('');
    this.endError.set('');
    try {
      await this.closeSession();
      dialog?.close();
    } catch (error) {
      await this.reconcile();
      if (!this.active()) dialog?.close();
      else (dialog?.open ? this.endError : this.error).set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }

  checkGrading(): void {
    clearTimeout(this.timer);
    this.gradingState.set('waiting');
    void this.pollGrading(0);
  }

  private async read(): Promise<InterviewDetail> {
    return this.api.request<InterviewDetail>('GET', interviewPath(this.id));
  }

  private async reconcile(question?: InterviewQuestion): Promise<boolean> {
    try {
      const fresh = await this.read();
      this.session.set(fresh);
      const accepted = !!question && fresh.answers.some(answer => answer.question_id === question.question_id);
      if (accepted) this.draft.set('');
      if (fresh.status === 'COMPLETED') this.checkGrading();
      return accepted || !this.active();
    } catch {
      return false;
    }
  }

  private async closeSession(): Promise<void> {
    await this.api.request('PUT', interviewPath(this.id) + '/end');
    this.session.update(item => item && ({ ...item, status: 'COMPLETED' }));
    this.checkGrading();
  }

  private async pollGrading(attempt: number): Promise<void> {
    try {
      const report = await optionalResult<Report>(this.api, '/reports/session/' + encodeURIComponent(this.id));
      if (this.disposed) return;
      if (report?.status === 'COMPLETED') { this.gradingState.set('ready'); return; }
      if (report?.status === 'FAILED') { this.gradingState.set('failed'); return; }
      const grading = await optionalResult<Grading>(this.api, '/gradings/session/' + encodeURIComponent(this.id));
      if (this.disposed) return;
      if (grading?.status === 'COMPLETED') { this.gradingState.set('ready'); return; }
      if (grading?.status === 'FAILED') { this.gradingState.set('failed'); return; }
    } catch {
      if (this.disposed) return;
    }
    if (attempt >= 11) this.gradingState.set('delayed');
    else this.timer = setTimeout(() => void this.pollGrading(attempt + 1), 5000);
  }
}

@Component({
  imports: [RouterLink, DatePipe, DecimalPipe],
  template: `
    <div class="reading-width">
      <a class="back-link" routerLink="/interviews">← Về danh sách phỏng vấn</a>
      @let item = session();
      @let linked = report();
      @if (loading()) {
        <p class="notice" role="status">Đang tải chi tiết phiên…</p>
      } @else if (item) {
        <header class="page-heading">
          <div><h1>{{ item.topic }}</h1><p>{{ item.started_at | date:'dd/MM/yyyy HH:mm' }}</p></div>
          @if (active(item.status)) {
            <a class="button primary" [routerLink]="['/interviews', id, 'room']">Tiếp tục phiên</a>
          } @else if (linked) {
            <a class="button primary" [routerLink]="['/reports', linked.id]">Xem báo cáo</a>
          }
        </header>
        <div class="stack">
          <section class="card spread">
            <div class="stack">
              <h2>Tổng quan phiên</h2>
              <span class="badge" [attr.data-status]="item.status">{{ labels[item.status] || item.status }}</span>
            </div>
            @if (total(); as score) {
              <div><p class="muted">Điểm tổng</p>
                <p class="score-value">{{ score.total_score | number:'1.0-2' }} / {{ score.max_score | number:'1.0-2' }}</p>
              </div>
            }
          </section>
          @if (!active(item.status) && !report()) {
            @if (resultError()) { <p class="notice danger" role="alert">{{ resultError() }}</p> }
            @if (checking()) { <p class="muted" role="status">Đang kiểm tra kết quả…</p> }
            @else if (item.status === 'COMPLETED') {
              <div class="spread">
                <p class="muted">Báo cáo chưa sẵn sàng.</p>
                <button class="button secondary" type="button" (click)="loadResult()">Kiểm tra lại</button>
              </div>
            }
          }
          @for (question of questions(); track question.question_id) {
            <article class="card stack">
              <p class="muted">Câu {{ question.question_order }}</p>
              <h2 class="pre-line">{{ question.question_text }}</h2>
              <div><h3>Câu trả lời</h3><p class="pre-line">{{ answer(question.question_id) ?? 'Chưa trả lời.' }}</p></div>
              @if (scoreFor(question.question_id); as score) {
                <div class="cv-entry stack">
                  <h3>Điểm chấm {{ score.score | number:'1.0-2' }} / {{ score.max_score | number:'1.0-2' }}</h3>
                  @if (score.feedback) { <p class="pre-line">{{ score.feedback }}</p> }
                </div>
              }
            </article>
          } @empty { <section class="card empty-state"><p>Phiên chưa có câu hỏi.</p></section> }
        </div>
      } @else {
        <p class="notice danger" role="alert">{{ error() }}</p>
        <button class="button secondary" type="button" (click)="load()">Thử lại</button>
      }
    </div>
  `
})
export class InterviewDetailPage implements OnInit {
  private readonly api = inject(Api);
  readonly id = inject(ActivatedRoute).snapshot.paramMap.get('id')!;
  readonly session = signal<InterviewDetail | null>(null);
  readonly report = signal<Report | null>(null);
  readonly grading = signal<Grading | null>(null);
  readonly loading = signal(true);
  readonly checking = signal(false);
  readonly error = signal('');
  readonly resultError = signal('');
  readonly active = interviewIsOpen;
  readonly labels = interviewLabels;
  readonly questions = computed(() => this.session() ? questionOrder(this.session()!) : []);
  readonly total = computed(() => {
    const result = this.report() ?? this.grading();
    return result && result.total_score != null && result.max_score != null ? result : null;
  });

  ngOnInit(): void { void this.load(); }

  answer(id: string): string | undefined {
    return this.session()?.answers.find(answer => answer.question_id === id)?.answer_text;
  }

  scoreFor(id: string) {
    return (this.report()?.question_scores ?? this.grading()?.results)?.find(score => score.question_id === id);
  }

  async load(): Promise<void> {
    this.loading.set(true);
    this.error.set('');
    try {
      const session = await this.api.request<InterviewDetail>('GET', interviewPath(this.id));
      this.session.set(session);
      if (!interviewIsOpen(session.status)) void this.loadResult();
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }

  async loadResult(): Promise<void> {
    if (this.checking()) return;
    this.checking.set(true);
    this.resultError.set('');
    const id = encodeURIComponent(this.id);
    const [report, grading] = await Promise.allSettled([
      optionalResult<Report>(this.api, '/reports/session/' + id),
      optionalResult<Grading>(this.api, '/gradings/session/' + id)
    ]);
    if (report.status === 'fulfilled') this.report.set(report.value);
    if (grading.status === 'fulfilled') this.grading.set(grading.value);
    if (report.status === 'rejected' && grading.status === 'rejected') this.resultError.set(errorMessage(report.reason));
    this.checking.set(false);
  }
}
