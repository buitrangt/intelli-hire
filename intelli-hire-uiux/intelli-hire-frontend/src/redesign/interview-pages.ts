import { DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Api, errorMessage } from './api';
import { GeneratedQuestion } from './jd-contracts';
import { difficultyLabels, Interview, InterviewPage, interviewIsOpen, interviewLabels, interviewPath } from './interview-contracts';

@Component({
  imports: [RouterLink, DatePipe],
  template: `
    <header class="page-heading">
      <div><h1>Phỏng vấn</h1><p>Thực hành trả lời và xem phản hồi theo từng phiên.</p></div>
      <a class="button primary" routerLink="/interviews/create">
        <span class="material-icons" aria-hidden="true">add</span> Tạo phiên phỏng vấn
      </a>
    </header>
    @if (notice()) { <p class="notice success" role="status">{{ notice() }}</p> }
    @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
    @if (loading()) {
      <p class="notice" role="status">Đang tải phiên phỏng vấn…</p>
    } @else if (failed()) {
      <button class="button secondary" type="button" (click)="load(page)">Thử lại</button>
    } @else if (result()?.content?.length) {
      <section class="card table-card" tabindex="0" aria-label="Danh sách phiên phỏng vấn">
        <table>
          <thead><tr><th>Trạng thái</th><th>Chủ đề</th><th>Độ khó</th><th>Ngày tạo</th><th>Thao tác</th></tr></thead>
          <tbody>
            @for (item of result()?.content; track item.id) {
              <tr>
                <td><span class="badge" [attr.data-status]="item.status">{{ labels[item.status] || item.status }}</span></td>
                <td>{{ item.topic }}</td>
                <td>{{ difficulties[item.difficulty ?? ''] || item.difficulty || '—' }}</td>
                <td>{{ item.created_at | date:'dd/MM/yyyy HH:mm' }}</td>
                <td>
                  <div class="actions">
                    <a class="button secondary" [routerLink]="['/interviews', item.id, isOpen(item.status) ? 'room' : 'detail']">
                      {{ isOpen(item.status) ? 'Mở phiên' : 'Xem chi tiết' }}
                    </a>
                    @if (isOpen(item.status)) {
                      <button class="button secondary" type="button" [disabled]="busy()"
                              (click)="open(item, 'end', confirmation)">Kết thúc</button>
                    }
                    <button class="button secondary danger-action" type="button" [disabled]="busy()"
                            (click)="open(item, 'delete', confirmation)">Xoá</button>
                  </div>
                </td>
              </tr>
            }
          </tbody>
        </table>
        @if ((result()?.total_pages ?? 0) > 1) {
          <div class="pagination">
            <button class="button secondary" type="button" [disabled]="page === 0" (click)="load(page - 1)">Trang trước</button>
            <span>Trang {{ page + 1 }} / {{ result()?.total_pages }}</span>
            <button class="button secondary" type="button" [disabled]="page + 1 >= (result()?.total_pages ?? 0)" (click)="load(page + 1)">Trang sau</button>
          </div>
        }
      </section>
    } @else {
      <section class="card empty-state">
        <span class="material-icons feature-icon" aria-hidden="true">forum</span>
        <h2>Chưa có phiên phỏng vấn</h2><p>Tạo một phiên để thực hành trả lời câu hỏi.</p>
      </section>
    }
    <dialog #confirmation aria-labelledby="interview-list-dialog-title">
      <form class="stack" (submit)="apply($event, confirmation)">
        <h2 id="interview-list-dialog-title">{{ action() === 'end' ? 'Kết thúc phiên?' : 'Xoá phiên phỏng vấn?' }}</h2>
        <p>{{ action() === 'end' ? 'Các câu trả lời đã gửi sẽ được chuyển sang chấm điểm.' : 'Phiên sẽ bị gỡ khỏi danh sách phỏng vấn.' }}</p>
        <p>Phiên “{{ selected()?.topic }}”</p>
        @if (dialogError()) { <p class="notice danger" role="alert">{{ dialogError() }}</p> }
        <div class="form-actions">
          <button class="button secondary" type="button" autofocus [disabled]="busy()" (click)="confirmation.close()">Huỷ</button>
          <button class="button danger-button" type="submit" [disabled]="busy()">{{ action() === 'end' ? 'Kết thúc phiên' : 'Xoá phiên' }}</button>
        </div>
      </form>
    </dialog>
  `
})
export class InterviewList implements OnInit {
  private readonly api = inject(Api);
  readonly result = signal<InterviewPage | null>(null);
  readonly loading = signal(true);
  readonly failed = signal(false);
  readonly error = signal('');
  readonly notice = signal('');
  readonly labels = interviewLabels;
  readonly difficulties = difficultyLabels;
  readonly isOpen = interviewIsOpen;
  readonly selected = signal<Interview | null>(null);
  readonly action = signal<'end' | 'delete'>('end');
  readonly busy = signal(false);
  readonly dialogError = signal('');
  page = 0;

  ngOnInit(): void { void this.load(); }

  async load(page = 0): Promise<void> {
    this.loading.set(true);
    this.failed.set(false);
    this.error.set('');
    this.page = page;
    try {
      const data = await this.api.request<InterviewPage>('GET', '/interviews/sessions', { query: { page, size: 20 } });
      if (page > 0 && !data.content.length) { await this.load(page - 1); return; }
      this.result.set(data);
    } catch (error) {
      this.failed.set(true);
      this.error.set(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }

  open(item: Interview, action: 'end' | 'delete', dialog: HTMLDialogElement): void {
    this.selected.set(item);
    this.action.set(action);
    this.dialogError.set('');
    dialog.showModal();
  }

  async apply(event: Event, dialog: HTMLDialogElement): Promise<void> {
    event.preventDefault();
    const item = this.selected();
    if (!item || this.busy()) return;
    const ending = this.action() === 'end';
    this.busy.set(true);
    this.dialogError.set('');
    try {
      await this.api.request(ending ? 'PUT' : 'DELETE', interviewPath(item.id) + (ending ? '/end' : ''));
      dialog.close();
      this.notice.set(ending ? 'Đã kết thúc phiên phỏng vấn.' : 'Đã xoá phiên phỏng vấn.');
      await this.load(this.page);
    } catch (error) {
      this.dialogError.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }
}

interface ResumeOption { id: string; title: string; status: string }

@Component({
  imports: [RouterLink],
  template: `
    <div class="focused">
      <a class="back-link" routerLink="/interviews">← Về danh sách phỏng vấn</a>
      <header class="page-heading"><div><h1>Tạo phiên phỏng vấn</h1><p>Chọn nguồn câu hỏi để bắt đầu luyện tập.</p></div></header>
      <section class="card stack" aria-label="Thiết lập phỏng vấn">
        <div class="segmented" role="group" aria-label="Nguồn câu hỏi">
          <button type="button" [disabled]="saving()" [attr.aria-pressed]="source() === 'bank'" (click)="switchSource('bank')">Ngân hàng câu hỏi</button>
          <button type="button" [disabled]="saving()" [attr.aria-pressed]="source() === 'cv'" (click)="switchSource('cv')">CV</button>
        </div>
        @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
        @if (source() === 'bank') {
          <form class="stack" (submit)="create($event)">
            <h2>Phiên phỏng vấn có chấm điểm</h2>
            <label>Chủ đề phiên <input name="topic" maxlength="255" required></label>
            <div class="form-columns">
              <label>Độ khó ghi nhận cho phiên
                <select name="difficulty">
                  @for (difficulty of difficulties; track difficulty.value) {
                    <option [value]="difficulty.value" [selected]="difficulty.value === 'MEDIUM'">{{ difficulty.label }}</option>
                  }
                </select>
              </label>
              <label>Số câu hỏi <input name="questionCount" type="number" min="1" max="20" value="5" required></label>
            </div>
            <p class="muted">Câu hỏi được lấy ngẫu nhiên từ ngân hàng. Chủ đề và độ khó dùng để nhận diện phiên hiện tại.</p>
            <div class="form-actions">
              <a class="button secondary" routerLink="/interviews">Huỷ</a>
              <button class="button primary" type="submit" [disabled]="saving()">{{ saving() ? 'Đang tạo…' : 'Tạo phiên' }}</button>
            </div>
          </form>
        } @else {
          <form class="stack" (submit)="generate($event)">
            <h2>Tự luyện theo CV</h2>
            <p class="muted">Sinh bộ câu hỏi dựa trên CV để tự luyện. Lịch sử chấm điểm dành cho các phiên từ ngân hàng.</p>
            @if (cvLoading()) {
              <p role="status">Đang tải CV đã xử lý…</p>
            } @else if (cvError()) {
              <p class="notice danger" role="alert">{{ cvError() }}</p>
              <div><button class="button secondary" type="button" (click)="loadCvs()">Thử lại</button></div>
            } @else if (!cvs().length) {
              <p>Chưa có CV đã xử lý. <a routerLink="/resumes">Mở thư viện CV</a></p>
            } @else {
              <label>CV dùng để luyện
                <select name="resumeId" required>
                  <option value="">Chọn CV</option>
                  @for (cv of cvs(); track cv.id) { <option [value]="cv.id">{{ cv.title }}</option> }
                </select>
              </label>
              <div class="form-columns">
                <label>Số câu hỏi <input name="count" type="number" min="1" max="20" value="8" required></label>
                <label>Ngôn ngữ <select name="language"><option value="vi">Tiếng Việt</option><option value="en">Tiếng Anh</option></select></label>
              </div>
              <div class="form-actions">
                <button class="button primary" type="submit" [disabled]="saving()">{{ saving() ? 'Đang tạo…' : 'Tạo bộ câu hỏi' }}</button>
              </div>
            }
          </form>
        }
      </section>
      @if (source() === 'cv') {
        @if (questions(); as items) {
          <div class="stack section-space">
            <h2>{{ items.length }} câu hỏi theo CV</h2>
            @for (question of items; track $index) {
              <article class="card stack">
                <h3 class="pre-line">{{ $index + 1 }}. {{ question.questionText }}</h3>
                @if (question.topicName || question.difficultyName) {
                  <p class="muted">{{ question.topicName }} {{ question.difficultyName }}</p>
                }
                @if (question.hints?.length || question.rationale) {
                  <details>
                    <summary>Gợi ý luyện tập</summary>
                    @if (question.rationale) { <p class="pre-line">{{ question.rationale }}</p> }
                    <ul class="compact-list">@for (hint of question.hints; track $index) { <li>{{ hint }}</li> }</ul>
                  </details>
                }
              </article>
            } @empty { <p class="notice" role="status">Chưa sinh được câu hỏi phù hợp.</p> }
          </div>
        }
      }
    </div>
  `
})
export class InterviewCreate {
  private readonly api = inject(Api);
  private readonly router = inject(Router);
  readonly source = signal<'bank' | 'cv'>('bank');
  readonly saving = signal(false);
  readonly error = signal('');
  readonly cvError = signal('');
  readonly cvLoading = signal(false);
  readonly cvs = signal<ResumeOption[]>([]);
  readonly questions = signal<GeneratedQuestion[] | null>(null);
  readonly difficulties = Object.entries(difficultyLabels).map(([value, label]) => ({ value, label }));

  switchSource(value: 'bank' | 'cv'): void {
    this.source.set(value);
    this.error.set('');
    if (value === 'cv' && !this.cvs().length && !this.cvLoading()) void this.loadCvs();
  }

  async loadCvs(): Promise<void> {
    this.cvLoading.set(true);
    this.cvError.set('');
    try {
      const items = await this.api.request<ResumeOption[]>('GET', '/resumes');
      this.cvs.set(items.filter(item => item.status === 'COMPLETED'));
    } catch (error) {
      this.cvError.set(errorMessage(error));
    } finally {
      this.cvLoading.set(false);
    }
  }

  create(event: Event): void {
    event.preventDefault();
    const form = new FormData(event.currentTarget as HTMLFormElement);
    void this.run(async () => {
      const topic = String(form.get('topic') ?? '').trim();
      if (!topic) throw new Error('Nhập chủ đề phiên.');
      const session = await this.api.request<Interview>('POST', '/interviews/sessions', { body: {
        topic, difficulty: form.get('difficulty'), question_count: Number(form.get('questionCount'))
      } });
      await this.router.navigate(['/interviews', session.id, 'room']);
    });
  }

  generate(event: Event): void {
    event.preventDefault();
    const form = new FormData(event.currentTarget as HTMLFormElement);
    void this.run(async () => {
      const items = await this.api.request<GeneratedQuestion[]>('POST', '/questions/generate', { body: {
        resumeId: form.get('resumeId'), count: Number(form.get('count')), language: form.get('language')
      } });
      this.questions.set(items);
    });
  }

  private async run(operation: () => Promise<void>): Promise<void> {
    if (this.saving()) return;
    this.saving.set(true);
    this.error.set('');
    try {
      await operation();
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.saving.set(false);
    }
  }
}
