import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Api, errorMessage } from './api';
import { analysisPath, analyzing, GeneratedQuestion, JobAnalysis, JobDescription, jdPath, jdStatus, reading } from './jd-contracts';

interface JdPage {
  content: JobDescription[];
  page: number;
  totalPages: number;
  totalElements: number;
}

@Component({
  selector: 'ih-jd-fields',
  inputs: ['jd', 'fileMode'],
  template: `
    <div class="form-columns">
      <label>Tiêu đề <input name="title" maxlength="255" [value]="jd?.title ?? ''" required></label>
      <label>Công ty <input name="companyName" maxlength="255" [value]="jd?.companyName ?? ''"></label>
    </div>
    @if (fileMode) {
      <label>Chọn tệp PDF hoặc DOCX <input name="file" type="file" accept=".pdf,.docx" required></label>
      <p class="muted">Dung lượng tối đa 5 MB.</p>
    } @else if (!jd || jd.sourceType === 'TEXT') {
      <label>Nội dung mô tả công việc
        <textarea name="rawText" rows="8" maxlength="30000" [value]="jd?.rawText ?? ''" required></textarea>
      </label>
    }
  `,
  host: { class: 'stack' }
})
export class JobDescriptionFields {
  jd: JobDescription | null = null;
  fileMode = false;
}

function fields(form: FormData): { title: string; companyName: string; rawText?: string } {
  const title = String(form.get('title') ?? '').trim();
  const companyName = String(form.get('companyName') ?? '').trim();
  const rawText = form.has('rawText') ? String(form.get('rawText')).trim() : undefined;
  if (!title || rawText === '') throw new Error('Nhập tiêu đề và nội dung mô tả công việc.');
  return { title, companyName, rawText };
}

@Component({
  imports: [RouterLink, DatePipe, JobDescriptionFields],
  template: `
    <header class="page-heading">
      <div><h1>Mô tả công việc</h1><p>Lưu JD và đối chiếu với CV của bạn trước khi luyện tập.</p></div>
      @if (!editing()) {
        <button class="button primary" type="button" (click)="editing.set(true)">
          <span class="material-icons" aria-hidden="true">add</span> Thêm mô tả công việc
        </button>
      }
    </header>
    <div class="stack">
      @if (editing()) {
        <section class="card stack">
          <h2>Thêm mô tả công việc</h2>
          <div class="segmented" role="group" aria-label="Nguồn mô tả công việc">
            <button type="button" [attr.aria-pressed]="!fileMode()" (click)="fileMode.set(false)">Dán văn bản</button>
            <button type="button" [attr.aria-pressed]="fileMode()" (click)="fileMode.set(true)">Tải tệp</button>
          </div>
          @if (saveError()) { <p class="notice danger" role="alert">{{ saveError() }}</p> }
          <form class="stack" (submit)="save($event)">
            <ih-jd-fields [fileMode]="fileMode()" />
            <div class="form-actions">
              <button class="button secondary" type="button" [disabled]="saving()" (click)="closeForm()">Huỷ</button>
              <button class="button primary" type="submit" [disabled]="saving()">{{ saving() ? 'Đang lưu…' : 'Lưu mô tả công việc' }}</button>
            </div>
          </form>
        </section>
      }
      @if (loading()) {
        <p class="notice" role="status">Đang tải mô tả công việc…</p>
      } @else if (error()) {
        <p class="notice danger" role="alert">{{ error() }}</p>
        <div><button class="button secondary" type="button" (click)="load(page)">Thử lại</button></div>
      } @else if (result()?.content?.length) {
        <section class="card table-card" tabindex="0" aria-label="Danh sách mô tả công việc">
          <table>
            <thead><tr><th>Vị trí</th><th>Công ty</th><th>Trạng thái</th><th>Cập nhật</th></tr></thead>
            <tbody>
              @for (item of result()?.content; track item.id) {
                <tr>
                  <td><a [routerLink]="['/job-descriptions', item.id]">{{ item.title }}</a></td>
                  <td>{{ item.companyName || '—' }}</td>
                  <td><span class="badge" [attr.data-status]="item.status">{{ labels[item.status] }}</span></td>
                  <td>{{ item.updatedAt | date:'dd/MM/yyyy' }}</td>
                </tr>
              }
            </tbody>
          </table>
          @if ((result()?.totalPages ?? 0) > 1) {
            <div class="pagination">
              <button class="button secondary" type="button" [disabled]="page === 0" (click)="load(page - 1)">Trang trước</button>
              <span>Trang {{ page + 1 }} / {{ result()?.totalPages }}</span>
              <button class="button secondary" type="button" [disabled]="page + 1 >= (result()?.totalPages ?? 0)" (click)="load(page + 1)">Trang sau</button>
            </div>
          }
        </section>
      } @else {
        <div class="card empty-state">
          <span class="material-icons feature-icon" aria-hidden="true">work_outline</span>
          <h2>Chưa có mô tả công việc</h2>
          <p>Thêm JD cho vị trí bạn muốn ứng tuyển.</p>
        </div>
      }
    </div>
  `
})
export class JobDescriptions implements OnInit {
  private readonly api = inject(Api);
  private readonly router = inject(Router);
  readonly labels = jdStatus;
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly editing = signal(false);
  readonly fileMode = signal(false);
  readonly result = signal<JdPage | null>(null);
  readonly error = signal('');
  readonly saveError = signal('');
  page = 0;

  ngOnInit(): void { void this.load(); }

  closeForm(): void {
    this.editing.set(false);
    this.fileMode.set(false);
    this.saveError.set('');
  }

  async load(page = 0): Promise<void> {
    this.loading.set(true);
    this.error.set('');
    this.page = page;
    try {
      this.result.set(await this.api.request<JdPage>('GET', '/job-descriptions', { query: { page, size: 20 } }));
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }

  async save(event: Event): Promise<void> {
    event.preventDefault();
    if (this.saving()) return;
    const form = new FormData(event.currentTarget as HTMLFormElement);
    this.saving.set(true);
    this.saveError.set('');
    try {
      const values = fields(form);
      let saved: JobDescription;
      if (this.fileMode()) {
        const file = form.get('file');
        if (!(file instanceof File) || !file.size || file.size > 5 * 1024 * 1024 || !/\.(pdf|docx)$/i.test(file.name)) {
          throw new Error('Chọn tệp PDF hoặc DOCX có dung lượng tối đa 5 MB.');
        }
        form.set('title', values.title);
        form.set('companyName', values.companyName);
        saved = await this.api.request<JobDescription>('POST', '/job-descriptions/upload', { body: form });
      } else {
        saved = await this.api.request<JobDescription>('POST', '/job-descriptions', { body: values });
      }
      await this.router.navigate(['/job-descriptions', saved.id]);
    } catch (error) {
      this.saveError.set(errorMessage(error));
    } finally {
      this.saving.set(false);
    }
  }
}

type ResumeOption = { id: string; title: string };

@Component({
  imports: [RouterLink, DatePipe, DecimalPipe, JobDescriptionFields],
  template: `
    <a class="back-link" routerLink="/job-descriptions">← Về mô tả công việc</a>
    @let jd = item();
    @if (loading()) {
      <p class="notice" role="status">Đang tải mô tả công việc…</p>
    } @else if (jd) {
      <header class="page-heading">
        <div><h1>{{ jd.title }}</h1><p>{{ jd.companyName }}</p></div>
        <div class="actions">
          <button class="button secondary" type="button" [disabled]="busy() || reading(jd.status)" (click)="editing.set(!editing())">Chỉnh sửa</button>
          <button class="button secondary danger-action" type="button" [disabled]="busy() || reading(jd.status)" (click)="confirmDelete.showModal()">Xoá JD</button>
        </div>
      </header>
      <div class="stack">
        @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
        @if (editing()) {
          <form class="card stack" (submit)="edit($event)">
            <h2>Chỉnh sửa mô tả công việc</h2>
            <ih-jd-fields [jd]="jd" />
            <div class="form-actions">
              <button class="button secondary" type="button" (click)="editing.set(false)">Huỷ</button>
              <button class="button primary" type="submit" [disabled]="busy()">{{ busy() ? 'Đang lưu…' : 'Lưu thay đổi' }}</button>
            </div>
          </form>
        }
        <section class="card stack">
          <div class="spread">
            <h2>Thông tin vị trí</h2>
            <span class="badge" [attr.data-status]="jd.status" role="status">{{ labels[jd.status] }}</span>
          </div>
          @if (jd.originalName) { <p class="muted">{{ jd.originalName }}</p> }
          @if (jd.errorMessage && jd.status === 'FAILED') { <p class="notice danger" role="status">{{ jd.errorMessage }}</p> }
          @if (jd.status === 'FAILED' || (reading(jd.status) && pollError())) {
            <div>
              @if (jd.status === 'FAILED') {
                <button class="button secondary" type="button" [disabled]="busy()" (click)="reparse()">Đọc lại JD</button>
              } @else {
                <button class="button secondary" type="button" [disabled]="busy()" (click)="check()">Kiểm tra tiến độ</button>
              }
            </div>
          }
          @if (jd.requirements; as needs) {
            <div class="form-columns">
              <div class="stack">
                <h3>Kỹ năng bắt buộc</h3>
                <ul class="compact-list">
                  @for (skill of needs.mustHaveSkills ?? []; track $index) {
                    <li>{{ skill.name }} @if (skill.minYears != null) { <span class="muted">· {{ skill.minYears }} năm</span> }</li>
                  } @empty { <li class="muted">Chưa có dữ liệu</li> }
                </ul>
              </div>
              <div class="stack">
                <h3>Kỹ năng ưu tiên</h3>
                <ul class="compact-list">
                  @for (skill of needs.niceToHaveSkills ?? []; track $index) {
                    <li>{{ skill.name }} @if (skill.minYears != null) { <span class="muted">· {{ skill.minYears }} năm</span> }</li>
                  } @empty { <li class="muted">Chưa có dữ liệu</li> }
                </ul>
              </div>
            </div>
          }
          @if (jd.rawText) {
            <details><summary>Nội dung mô tả công việc</summary><p class="pre-line">{{ jd.rawText }}</p></details>
            @if (jd.textTruncated) { <p class="muted">Nội dung trích xuất đã được rút gọn.</p> }
          }
        </section>
        <section class="card stack">
          <h2>Đối chiếu với CV</h2>
          @if (cvError()) {
            <p class="notice danger" role="alert">{{ cvError() }}</p>
            <div><button class="button secondary" type="button" (click)="loadResumes()">Tải lại danh sách CV</button></div>
          } @else if (cvs() === null) {
            <p class="muted" role="status">Đang tải danh sách CV…</p>
          } @else if (!cvs()?.length) {
            <p>Chưa có CV để phân tích. <a routerLink="/resumes/create">Tạo CV</a></p>
          } @else {
            <form class="filter-row" (submit)="analyze($event)">
              <label>CV dùng để phân tích
                <select name="resumeId" required [disabled]="jd.status !== 'PARSED' || busy()">
                  <option value="">Chọn CV</option>
                  @for (cv of cvs(); track cv.id) { <option [value]="cv.id">{{ cv.title }}</option> }
                </select>
              </label>
              <button class="button primary" type="submit" [disabled]="jd.status !== 'PARSED' || busy()">
                {{ busy() ? 'Đang xử lý…' : 'Phân tích' }}
              </button>
            </form>
          }
          @if (jd.status !== 'PARSED') { <p class="muted">Bạn có thể phân tích CV sau khi JD đã được đọc.</p> }
          @if (analysisError()) {
            <p class="notice danger" role="alert">{{ analysisError() }}</p>
            <div><button class="button secondary" type="button" (click)="check()">Tải lại phân tích</button></div>
          }
        </section>

        @if (analyses().length) {
          <section class="card stack">
            <h2>Kết quả phân tích</h2>
            <label>Lượt phân tích
              <select [value]="shown()?.id ?? ''" (change)="selectedId.set($any($event.target).value)">
                @for (analysis of analyses(); track analysis.id) {
                  <option [value]="analysis.id">
                    {{ cvName(analysis.resumeId) }} · {{ analysis.createdAt | date:'dd/MM/yyyy HH:mm' }} · {{ labels[analysis.status] }}
                  </option>
                }
              </select>
            </label>
            @if (shown(); as analysis) {
              <span class="badge" [attr.data-status]="analysis.status" role="status">{{ labels[analysis.status] }}</span>
              @if (analysis.status === 'FAILED') {
                <p class="notice danger" role="status">{{ analysis.errorMessage || 'Phân tích thất bại. Bạn có thể tạo lượt phân tích mới.' }}</p>
              } @else if (analysis.status === 'COMPLETED') {
                <div class="spread">
                  <div><p class="muted">Độ phù hợp với vị trí</p><p class="score-value">{{ analysis.matchScore | number:'1.0-1' }}%</p></div>
                  <a class="button primary" [routerLink]="['/job-descriptions', 'practice', analysis.id]">Luyện ngay</a>
                </div>
                @if (analysis.summary) { <p class="pre-line">{{ analysis.summary }}</p> }
                <div class="form-columns">
                  <div class="stack">
                    <h3>Kỹ năng phù hợp</h3>
                    <ul class="compact-list">
                      @for (skill of analysis.matchedSkills ?? []; track $index) {
                        <li><strong>{{ skill.skill }}</strong> @if (skill.evidence) { <span class="muted">· {{ skill.evidence }}</span> }</li>
                      } @empty { <li class="muted">Chưa ghi nhận</li> }
                    </ul>
                  </div>
                  <div class="stack">
                    <h3>Kỹ năng còn thiếu hoặc cần cải thiện</h3>
                    <ul class="compact-list">
                      @for (skill of analysis.missingSkills ?? []; track $index) {
                        <li>{{ skill.skill }} @if (skill.required) { <span class="muted">· Bắt buộc</span> }</li>
                      }
                      @for (skill of analysis.weakSkills ?? []; track $index) {
                        <li>{{ skill.skill }} @if (skill.reason) { <span class="muted">· {{ skill.reason }}</span> }</li>
                      }
                    </ul>
                  </div>
                </div>
                @if (analysis.practicePlan?.length) {
                  <h3>Kế hoạch luyện tập</h3>
                  <ol class="compact-list">
                    @for (entry of analysis.practicePlan; track $index) {
                      <li><strong>{{ entry.skill }}</strong> @if (entry.reason) { <span>· {{ entry.reason }}</span> }</li>
                    }
                  </ol>
                }
              } @else {
                <p class="muted" role="status">Bạn có thể rời trang và quay lại xem kết quả sau.</p>
              }
            }
          </section>
        }
      </div>
      <dialog #confirmDelete aria-labelledby="delete-jd-title">
        <form method="dialog" class="stack">
          <h2 id="delete-jd-title">Xoá mô tả công việc?</h2>
          <p>JD “{{ jd.title }}” sẽ bị gỡ khỏi danh sách.</p>
          <div class="form-actions">
            <button class="button secondary" autofocus>Huỷ</button>
            <button class="button danger-button" (click)="remove()">Xoá JD</button>
          </div>
        </form>
      </dialog>
    } @else {
      <p class="notice danger" role="alert">{{ error() }}</p>
      <button class="button secondary" type="button" (click)="load()">Thử lại</button>
    }
  `
})
export class JobDescriptionDetail implements OnInit {
  private readonly api = inject(Api);
  private readonly router = inject(Router);
  private readonly id = inject(ActivatedRoute).snapshot.paramMap.get('id')!;
  private readonly destroyRef = inject(DestroyRef);
  private timer?: ReturnType<typeof setTimeout>;
  private polling = false;
  private destroyed = false;
  readonly loading = signal(true);
  readonly busy = signal(false);
  readonly editing = signal(false);
  readonly item = signal<JobDescription | null>(null);
  readonly cvs = signal<ResumeOption[] | null>(null);
  readonly analyses = signal<JobAnalysis[]>([]);
  readonly selectedId = signal('');
  readonly error = signal('');
  readonly cvError = signal('');
  readonly pollError = signal(false);
  readonly analysisError = signal('');
  readonly labels = jdStatus;
  readonly reading = reading;

  constructor() {
    this.destroyRef.onDestroy(() => {
      this.destroyed = true;
      clearTimeout(this.timer);
    });
  }

  ngOnInit(): void { void this.load(); void this.loadResumes(); }

  get path(): string { return jdPath(this.id); }
  shown(): JobAnalysis | undefined {
    return this.analyses().find(analysis => analysis.id === this.selectedId()) ?? this.analyses()[0];
  }
  anyAnalysisActive(): boolean { return this.analyses().some(analysis => analyzing(analysis.status)); }
  cvName(id: string): string { return this.cvs()?.find(cv => cv.id === id)?.title ?? 'CV'; }

  async load(): Promise<void> {
    this.loading.set(true);
    this.error.set('');
    try {
      this.item.set(await this.api.request<JobDescription>('GET', this.path));
      await this.loadAnalyses();
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.loading.set(false);
      this.schedule();
    }
  }

  async loadResumes(): Promise<void> {
    this.cvError.set('');
    try {
      this.cvs.set(await this.api.request<ResumeOption[]>('GET', '/resumes'));
    } catch (error) {
      this.cvError.set(errorMessage(error));
    }
  }

  async loadAnalyses(): Promise<void> {
    this.analysisError.set('');
    try {
      this.analyses.set(await this.api.request<JobAnalysis[]>('GET', this.path + '/analyses'));
    } catch (error) {
      this.analysisError.set(errorMessage(error));
    }
  }

  edit(event: Event): void {
    event.preventDefault();
    const form = new FormData(event.currentTarget as HTMLFormElement);
    void this.run(async () => {
      this.item.set(await this.api.request<JobDescription>('PUT', this.path, { body: fields(form) }));
      this.editing.set(false);
    });
  }

  reparse(): void {
    void this.run(async () => {
      this.item.set(await this.api.request<JobDescription>('POST', this.path + '/reparse'));
    });
  }

  remove(): void {
    void this.run(async () => {
      await this.api.request('DELETE', this.path);
      await this.router.navigateByUrl('/job-descriptions');
    });
  }

  analyze(event: Event): void {
    event.preventDefault();
    const resumeId = String(new FormData(event.currentTarget as HTMLFormElement).get('resumeId') ?? '');
    if (!resumeId || this.item()?.status !== 'PARSED') return;
    void this.run(async () => {
      const analysis = await this.api.request<JobAnalysis>('POST', this.path + '/analyses', { body: { resumeId } });
      this.analyses.update(items => [analysis, ...items.filter(item => item.id !== analysis.id)]);
      this.selectedId.set(analysis.id);
    });
  }

  check(): void {
    this.error.set('');
    this.pollError.set(false);
    void this.poll(true);
  }

  private schedule(): void {
    clearTimeout(this.timer);
    if (!this.destroyed && !this.pollError() &&
        (reading(this.item()?.status) || this.anyAnalysisActive())) {
      this.timer = setTimeout(() => void this.poll(), 2500);
    }
  }

  private async poll(force = false): Promise<void> {
    if (this.destroyed || this.polling) return;
    if (this.busy()) { this.schedule(); return; }
    this.polling = true;
    clearTimeout(this.timer);
    try {
      if (force || reading(this.item()?.status)) {
        const next = await this.api.request<JobDescription>('GET', this.path);
        if (!this.destroyed && !this.busy()) this.item.set(next);
      }
      if (force || this.anyAnalysisActive()) {
        const updates = force
          ? await this.api.request<JobAnalysis[]>('GET', this.path + '/analyses')
          : await Promise.all(this.analyses().filter(item => analyzing(item.status))
            .map(item => this.api.request<JobAnalysis>('GET', analysisPath(item.id))));
        if (!this.destroyed && !this.busy()) {
          const byId = new Map(updates.map(item => [item.id, item]));
          this.analyses.set(force ? updates : this.analyses().map(item => byId.get(item.id) ?? item));
          this.analysisError.set('');
        }
      }
    } catch (error) {
      this.error.set(errorMessage(error));
      this.pollError.set(true);
      if (this.anyAnalysisActive() || force) this.analysisError.set('Không thể kiểm tra tiến độ phân tích.');
    } finally {
      this.polling = false;
      this.schedule();
    }
  }

  private async run(operation: () => Promise<void>): Promise<void> {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.pollError.set(false);
    try {
      await operation();
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.busy.set(false);
      this.schedule();
    }
  }
}

@Component({
  imports: [RouterLink],
  template: `
    <div class="reading-width stack">
      <div><a class="back-link" [routerLink]="back()">← Về mô tả công việc</a></div>
      <header class="page-heading">
        <div><h1>Luyện câu hỏi theo JD</h1><p>Ôn các kỹ năng được xác định trong kết quả phân tích.</p></div>
      </header>
      @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
      @if (checking()) {
        <p class="notice" role="status">Đang tải lượt phân tích…</p>
      } @else if (analysis()?.status === 'COMPLETED') {
        <section class="card stack">
          <h2>Bộ câu hỏi</h2>
          <form class="filter-row" (submit)="submit($event)">
            <label>Số câu hỏi <input name="count" type="number" min="1" max="20" [value]="count" required></label>
            <label>Ngôn ngữ
              <select name="language" [value]="language"><option value="vi">Tiếng Việt</option><option value="en">Tiếng Anh</option></select>
            </label>
            <button class="button primary" type="submit" [disabled]="busy()">
              {{ busy() ? 'Đang tạo…' : items() ? 'Tạo bộ khác' : 'Tạo bộ câu hỏi' }}
            </button>
          </form>
        </section>
        @if (busy()) { <p class="notice" role="status">Đang tạo câu hỏi từ kết quả phân tích…</p> }
        @if (items(); as questions) {
          @if (usesFallback(questions)) {
            <p class="notice" role="status">Một số câu hỏi được chọn từ ngân hàng câu hỏi theo kỹ năng cần luyện.</p>
          }
          @for (question of questions; track $index) {
            <article class="card stack">
              <div class="actions">
                @if (question.skill) { <span class="badge">{{ question.skill }}</span> }
                @if (question.topicName && question.topicName !== question.skill) { <span class="badge">{{ question.topicName }}</span> }
                @if (question.difficultyName) { <span class="badge">{{ question.difficultyName }}</span> }
              </div>
              <h2 class="pre-line">{{ $index + 1 }}. {{ question.questionText }}</h2>
              @if (question.hints?.length || question.rationale) {
                <details>
                  <summary>Gợi ý luyện tập</summary>
                  @if (question.rationale) { <p class="pre-line">{{ question.rationale }}</p> }
                  @if (question.hints?.length) {
                    <ul class="compact-list">@for (hint of question.hints; track $index) { <li>{{ hint }}</li> }</ul>
                  }
                </details>
              }
            </article>
          } @empty {
            <p class="notice" role="status">Chưa có câu hỏi phù hợp. Bạn có thể thử tạo lại.</p>
          }
        }
      } @else {
        <p class="notice">Lượt phân tích phải hoàn tất trước khi luyện theo JD.</p>
        <div><button class="button secondary" type="button" (click)="load()">Kiểm tra lại</button></div>
      }
    </div>
  `
})
export class JobPractice implements OnInit {
  private readonly api = inject(Api);
  private readonly id = inject(ActivatedRoute).snapshot.paramMap.get('analysisId')!;
  readonly analysis = signal<JobAnalysis | null>(null);
  readonly items = signal<GeneratedQuestion[] | null>(null);
  readonly checking = signal(true);
  readonly busy = signal(false);
  readonly error = signal('');
  count = 8;
  language = 'vi';

  ngOnInit(): void { void this.load(); }

  back(): string[] {
    const id = this.analysis()?.jobDescriptionId;
    return id ? ['/job-descriptions', id] : ['/job-descriptions'];
  }

  usesFallback(questions: GeneratedQuestion[]): boolean { return questions.some(question => question.fallback); }

  async load(): Promise<void> {
    this.checking.set(true);
    this.error.set('');
    try {
      const result = await this.api.request<JobAnalysis>('GET', analysisPath(this.id));
      this.analysis.set(result);
      if (result.status === 'COMPLETED' && !this.items()) void this.generate();
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.checking.set(false);
    }
  }

  submit(event: Event): void {
    event.preventDefault();
    const form = new FormData(event.currentTarget as HTMLFormElement);
    this.count = Number(form.get('count'));
    this.language = String(form.get('language'));
    void this.generate();
  }

  private async generate(): Promise<void> {
    if (this.busy() || this.analysis()?.status !== 'COMPLETED') return;
    this.busy.set(true);
    this.error.set('');
    try {
      this.items.set(await this.api.request<GeneratedQuestion[]>('POST', '/questions/generate', {
        body: { jdAnalysisId: this.id, count: this.count, language: this.language }
      }));
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }
}
