import { DatePipe, DecimalPipe, JsonPipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Api, errorMessage } from './api';
import { Report, ReportPage, ReportStats, ReportSummary, reportLabels, SkillProgress } from './report-contracts';

const reportStatuses = Object.entries(reportLabels).map(([value, label]) => ({ value, label }));

function accountKey(api: Api): string {
  return encodeURIComponent(String(api.session()?.account_id ?? ''));
}

@Component({
  imports: [RouterLink, DecimalPipe],
  template: `
    <header class="page-heading">
      <div><h1>Báo cáo</h1><p>Theo dõi kết quả phỏng vấn và kỹ năng cần luyện thêm.</p></div>
      <a class="button primary" routerLink="/reports/history">Xem lịch sử</a>
    </header>
    @if (loading()) {
      <p class="notice" role="status">Đang tải tổng quan…</p>
    } @else if (error()) {
      <p class="notice danger" role="alert">{{ error() }}</p>
      <button class="button secondary" type="button" (click)="load()">Thử lại</button>
    } @else {
      @let data = stats();
      @if (data && data.total_sessions === 0) {
        <section class="card empty-state">
          <span class="material-icons feature-icon" aria-hidden="true">bar_chart</span>
          <h2>Chưa có báo cáo</h2><p>Kết quả sẽ xuất hiện sau khi bạn hoàn thành phiên phỏng vấn.</p>
          <a class="button secondary" routerLink="/interviews">Mở phỏng vấn</a>
        </section>
      } @else if (data) {
        <div class="stack">
          <div class="metrics-grid" aria-label="Chỉ số tổng quan">
            <article class="card metric"><p>Số phiên</p><strong>{{ data.total_sessions | number }}</strong></article>
            <article class="card metric"><p>Điểm trung bình</p><strong>{{ data.average_score | number:'1.0-1' }}%</strong></article>
            <article class="card metric"><p>Điểm cao nhất</p><strong>{{ data.highest_score | number:'1.0-1' }}%</strong></article>
            <article class="card metric"><p>Điểm thấp nhất</p><strong>{{ data.lowest_score | number:'1.0-1' }}%</strong></article>
          </div>
          <div class="form-columns">
            <section class="card stack">
              <h2>Kỹ năng nổi bật</h2>
              @for (skill of data.top_skills; track skill.skill_name) {
                <div class="spread cv-entry"><strong>{{ skill.skill_name }}</strong><span>{{ skill.average_score | number:'1.0-2' }} điểm</span></div>
              } @empty { <p class="muted">Chưa có dữ liệu kỹ năng.</p> }
            </section>
            <section class="card stack">
              <h2>Kỹ năng cần cải thiện</h2>
              @for (skill of data.weak_skills; track skill.skill_name) {
                <div class="spread cv-entry"><strong>{{ skill.skill_name }}</strong><span>{{ skill.average_score | number:'1.0-2' }} điểm</span></div>
              } @empty { <p class="muted">Chưa có dữ liệu kỹ năng.</p> }
            </section>
          </div>
          <section class="card stack">
            <h2>Tiến độ kỹ năng</h2>
            @if (progressError()) { <p class="notice danger" role="alert">{{ progressError() }}</p> }
            @for (skill of progress(); track skill.id) {
              <article class="cv-entry stack">
                <div class="spread">
                  <h3>{{ skill.skill_name }}</h3>
                  <span class="muted">{{ skill.total_attempts | number }} lượt</span>
                </div>
                <div class="actions">
                  <span>Gần nhất <strong>{{ skill.latest_score | number:'1.0-2' }}</strong></span>
                  <span class="muted">·</span>
                  <span>Trung bình <strong>{{ skill.average_score | number:'1.0-2' }}</strong></span>
                </div>
                @if (skill.score_trend?.length) {
                  <div class="trend-bars" aria-hidden="true">
                    @for (score of recent(skill); track $index) {
                      <span [style.height.%]="barHeight(score, skill)" [title]="score | number:'1.0-2'"></span>
                    }
                  </div>
                  <details><summary>Điểm {{ recent(skill).length }} lượt gần nhất</summary>
                    <p>{{ scoresText(skill) }}</p>
                  </details>
                }
              </article>
            } @empty {
              @if (!progressError()) { <p class="muted">Chưa có tiến độ kỹ năng để hiển thị.</p> }
            }
          </section>
        </div>
      }
    }
  `
})
export class ReportDashboard implements OnInit {
  private readonly api = inject(Api);
  readonly stats = signal<ReportStats | null>(null);
  readonly progress = signal<SkillProgress[]>([]);
  readonly error = signal('');
  readonly progressError = signal('');
  readonly loading = signal(true);

  ngOnInit(): void { void this.load(); }

  async load(): Promise<void> {
    this.loading.set(true);
    this.error.set('');
    this.progressError.set('');
    const user = accountKey(this.api);
    const [stats, progress] = await Promise.allSettled([
      this.api.request<ReportStats>('GET', '/reports/stats/' + user),
      this.api.request<SkillProgress[]>('GET', '/reports/progress/' + user)
    ]);
    if (stats.status === 'fulfilled') this.stats.set(stats.value);
    else this.error.set(errorMessage(stats.reason));
    if (progress.status === 'fulfilled') this.progress.set(progress.value);
    else this.progressError.set(errorMessage(progress.reason));
    this.loading.set(false);
  }

  recent(skill: SkillProgress): number[] { return skill.score_trend?.slice(-12) ?? []; }

  barHeight(score: number, skill: SkillProgress): number {
    const scale = Math.max(1, ...this.recent(skill));
    return Math.max(0, Math.min(100, score * 100 / scale));
  }

  scoresText(skill: SkillProgress): string {
    const number = new Intl.NumberFormat('vi', { maximumFractionDigits: 2 });
    return this.recent(skill).map(value => number.format(value)).join(' · ');
  }
}

@Component({
  imports: [RouterLink, DatePipe, DecimalPipe],
  template: `
    <a class="back-link" routerLink="/reports">← Về tổng quan báo cáo</a>
    <header class="page-heading"><div><h1>Lịch sử báo cáo</h1><p>Xem lại kết quả chấm theo từng phiên phỏng vấn.</p></div></header>
    <div class="stack">
      <form class="card filter-row" (submit)="filter($event)">
        <label>Trạng thái
          <select name="status"><option value="">Tất cả</option>
            @for (status of statuses; track status.value) { <option [value]="status.value">{{ status.label }}</option> }
          </select>
        </label>
        <label>Sắp xếp
          <select name="sort"><option value="createdAt,desc">Mới nhất</option><option value="createdAt,asc">Cũ nhất</option></select>
        </label>
        <button class="button secondary" type="reset" (click)="clear()">Đặt lại</button>
        <button class="button primary" type="submit">Lọc báo cáo</button>
      </form>
      @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
      @if (notice()) { <p class="notice success" role="status">{{ notice() }}</p> }
      @if (loading()) {
        <p class="notice" role="status">Đang tải báo cáo…</p>
      } @else if (failed()) {
        <div><button class="button secondary" type="button" (click)="load(page)">Thử lại</button></div>
      } @else if (result()?.content?.length) {
        <section class="card table-card" tabindex="0" aria-label="Danh sách báo cáo">
          <table>
            <thead><tr><th>Phiên</th><th>Trạng thái</th><th>Điểm</th><th>Thời gian</th><th>Thao tác</th></tr></thead>
            <tbody>
              @for (item of result()?.content; track item.id) {
                <tr>
                  <td><a [routerLink]="['/reports', item.id]">{{ item.topic || 'Phiên phỏng vấn' }}</a></td>
                  <td><span class="badge" [attr.data-status]="item.status">{{ labels[item.status] || item.status }}</span></td>
                  <td>
                    @if (item.total_score != null && item.max_score != null) {
                      {{ item.total_score | number:'1.0-2' }} / {{ item.max_score | number:'1.0-2' }}
                    } @else { — }
                  </td>
                  <td>{{ item.created_at | date:'dd/MM/yyyy HH:mm' }}</td>
                  <td><button class="button secondary danger-action" type="button" [disabled]="busy()" (click)="open(item, deletion)">Xoá báo cáo</button></td>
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
        <section class="card empty-state"><h2>Không tìm thấy báo cáo</h2><p>Thử bộ lọc khác hoặc hoàn thành một phiên phỏng vấn.</p></section>
      }
    </div>
    <dialog #deletion aria-labelledby="report-delete-title">
      <form class="stack" (submit)="remove($event, deletion)">
        <h2 id="report-delete-title">Xoá báo cáo?</h2>
        <p>Báo cáo cho phiên “{{ selected()?.topic || 'Phỏng vấn' }}” sẽ bị gỡ khỏi lịch sử.</p>
        @if (dialogError()) { <p class="notice danger" role="alert">{{ dialogError() }}</p> }
        <div class="form-actions">
          <button class="button secondary" type="button" autofocus [disabled]="busy()" (click)="deletion.close()">Huỷ</button>
          <button class="button danger-button" type="submit" [disabled]="busy()">Xoá báo cáo</button>
        </div>
      </form>
    </dialog>
  `
})
export class ReportHistory implements OnInit {
  private readonly api = inject(Api);
  readonly result = signal<ReportPage | null>(null);
  readonly selected = signal<ReportSummary | null>(null);
  readonly loading = signal(true);
  readonly busy = signal(false);
  readonly failed = signal(false);
  readonly error = signal('');
  readonly dialogError = signal('');
  readonly notice = signal('');
  readonly labels = reportLabels;
  readonly statuses = reportStatuses;
  private status = '';
  private sort = 'createdAt,desc';
  private loadId = 0;
  page = 0;

  ngOnInit(): void { void this.load(); }

  filter(event: Event): void {
    event.preventDefault();
    const form = new FormData(event.currentTarget as HTMLFormElement);
    this.status = String(form.get('status') ?? '');
    this.sort = String(form.get('sort') ?? 'createdAt,desc');
    void this.load();
  }

  clear(): void { this.status = ''; this.sort = 'createdAt,desc'; void this.load(); }

  async load(page = 0): Promise<void> {
    const id = ++this.loadId;
    this.loading.set(true);
    this.error.set('');
    this.failed.set(false);
    this.page = page;
    try {
      const result = await this.api.request<ReportPage>('GET', '/reports/history/' + accountKey(this.api), {
        query: { page, size: 10, sort: this.sort, ...(this.status ? { status: this.status } : {}) }
      });
      if (id !== this.loadId) return;
      if (!result.content.length && page > 0) { await this.load(page - 1); return; }
      this.result.set(result);
    } catch (error) {
      if (id === this.loadId) { this.failed.set(true); this.error.set(errorMessage(error)); }
    } finally {
      if (id === this.loadId) this.loading.set(false);
    }
  }

  open(item: ReportSummary, dialog: HTMLDialogElement): void {
    this.selected.set(item);
    this.dialogError.set('');
    dialog.showModal();
  }

  async remove(event: Event, dialog: HTMLDialogElement): Promise<void> {
    event.preventDefault();
    const item = this.selected();
    if (this.busy() || !item) return;
    this.busy.set(true);
    this.dialogError.set('');
    this.notice.set('');
    try {
      await this.api.request('DELETE', '/reports/session/' + encodeURIComponent(item.session_id));
      dialog.close();
      this.notice.set('Đã xoá báo cáo.');
      await this.load(this.page);
    } catch (error) {
      this.dialogError.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }
}

@Component({
  imports: [RouterLink, DecimalPipe, DatePipe, JsonPipe],
  template: `
    <div class="reading-width">
      <a class="back-link" routerLink="/reports/history">← Về lịch sử báo cáo</a>
      @let item = report();
      @if (loading()) {
        <p class="notice" role="status">Đang tải báo cáo…</p>
      } @else if (item) {
        <header class="page-heading">
          <div><h1>{{ item.topic || 'Báo cáo phỏng vấn' }}</h1><p>{{ item.created_at | date:'dd/MM/yyyy HH:mm' }}</p></div>
          <a class="button secondary" [routerLink]="['/interviews', item.session_id, 'detail']">Xem phiên phỏng vấn</a>
        </header>
        <div class="stack">
          <section class="card stack">
            <div class="spread">
              <div>
                <h2>Điểm tổng</h2>
                @if (item.total_score != null && item.max_score != null) {
                  <p class="score-value">{{ item.total_score | number:'1.0-2' }} / {{ item.max_score | number:'1.0-2' }}</p>
                } @else { <p class="muted">Chưa có điểm.</p> }
              </div>
              <span class="badge" [attr.data-status]="item.status">{{ labels[item.status] || item.status }}</span>
            </div>
            @if (item.summary) { <p class="pre-line">{{ item.summary }}</p> }
            @if (item.status === 'PENDING') {
              <div><button class="button secondary" type="button" (click)="load()">Kiểm tra lại</button></div>
            }
          </section>
          @if (item.skill_scores?.length) {
            <section class="card stack">
              <h2>Điểm theo kỹ năng</h2>
              @for (skill of item.skill_scores; track skill.id) {
                <div class="cv-entry stack">
                  <div class="spread"><h3>{{ skill.skill_name }}</h3><strong>{{ skill.score | number:'1.0-2' }} / {{ skill.max_score | number:'1.0-2' }}</strong></div>
                  @if (skill.question_count != null) { <p class="muted">{{ skill.question_count }} câu</p> }
                  @if (skill.feedback) { <p class="pre-line">{{ skill.feedback }}</p> }
                </div>
              }
            </section>
          }
          @if (item.question_scores?.length) {
            <section class="card stack">
              <h2>Nhận xét theo câu hỏi</h2>
              @for (entry of item.question_scores; track entry.id) {
                <article class="cv-entry stack">
                  <div class="spread">
                    <h3 class="pre-line">{{ entry.question_text || 'Câu ' + ($index + 1) }}</h3>
                    <span class="badge">{{ entry.score | number:'1.0-2' }} / {{ entry.max_score | number:'1.0-2' }}</span>
                  </div>
                  @if (entry.skill_name) { <p class="muted">{{ entry.skill_name }}</p> }
                  @if (entry.answer_text) { <div><strong>Câu trả lời</strong><p class="pre-line">{{ entry.answer_text }}</p></div> }
                  @if (entry.feedback) { <div><strong>Nhận xét</strong><p class="pre-line">{{ entry.feedback }}</p></div> }
                </article>
              }
            </section>
          }
          @if (item.roadmap_json; as roadmap) {
            <section class="card stack">
              <h2>Lộ trình học</h2>
              @if (roadmapText(roadmap); as roadmapText) {
                <ul class="compact-list">@for (step of roadmapText; track $index) { <li class="pre-line">{{ step }}</li> }</ul>
              } @else {
                <details><summary>Xem dữ liệu lộ trình</summary><pre class="pre-line">{{ roadmap | json }}</pre></details>
              }
            </section>
          }
        </div>
      } @else {
        <p class="notice danger" role="alert">{{ error() }}</p>
        <button class="button secondary" type="button" (click)="load()">Thử lại</button>
      }
    </div>
  `
})
export class ReportDetail implements OnInit {
  private readonly api = inject(Api);
  private readonly id = inject(ActivatedRoute).snapshot.paramMap.get('id')!;
  readonly report = signal<Report | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly labels = reportLabels;

  ngOnInit(): void { void this.load(); }

  roadmapText(value: unknown): string[] | null {
    if (typeof value === 'string') return value.trim() ? [value] : null;
    if (!value || typeof value !== 'object') return null;
    const values = Array.isArray(value) ? value : Object.values(value);
    const lines = values.flatMap(entry => typeof entry === 'string' ? [entry] :
      Array.isArray(entry) ? entry.filter(item => typeof item === 'string') : []);
    return lines.length ? lines : null;
  }

  async load(): Promise<void> {
    this.loading.set(true);
    this.error.set('');
    this.report.set(null);
    try {
      const report = await this.api.request<Report & { user_id?: number }>('GET', '/reports/' + encodeURIComponent(this.id));
      if (report.user_id != null && String(report.user_id) !== String(this.api.session()?.account_id)) {
        throw new Error('Bạn không có quyền xem báo cáo này.');
      }
      this.report.set(report);
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }
}
