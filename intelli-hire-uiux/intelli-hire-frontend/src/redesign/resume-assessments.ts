import { DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, input, OnInit, signal } from '@angular/core';
import { Api, errorMessage } from './api';

interface SkillProfile {
  seniority?: string;
  yearsEstimated?: number;
  practiceMonths?: number;
  codeLevel?: string;
  codeLevelReason?: string;
  topSkills?: { name: string; category?: string }[];
  summary?: string;
}
interface SectionScore { score: number; feedback?: string }
interface Review {
  overallScore: number;
  sections?: Record<string, SectionScore>;
  strengths?: string[];
  weaknesses?: string[];
  priorityActions?: string[];
  claimChecks?: { claim: string; repo?: string; verdict: string; evidence?: string }[];
}

const seniority: Record<string, string> = {
  INTERN: 'Thực tập', JUNIOR: 'Sơ cấp', MID: 'Trung cấp', SENIOR: 'Cao cấp', LEAD: 'Trưởng nhóm', PRINCIPAL: 'Chuyên gia'
};
const sectionLabels = [
  { key: 'contact', label: 'Liên hệ' }, { key: 'experience', label: 'Kinh nghiệm' },
  { key: 'education', label: 'Học vấn' }, { key: 'skills', label: 'Kỹ năng' },
  { key: 'presentation', label: 'Trình bày' }
];
const verdictLabels: Record<string, string> = {
  CONFIRMED: 'Có bằng chứng', PARTLY: 'Có bằng chứng một phần', NOT_FOUND: 'Chưa tìm thấy bằng chứng'
};

async function loadOptional<T>(api: Api, path: string): Promise<T | null> {
  try {
    return await api.request<T>('GET', path);
  } catch (error) {
    if (error instanceof HttpErrorResponse && error.status === 404) return null;
    throw error;
  }
}

@Component({
  selector: 'ih-resume-profile',
  imports: [DecimalPipe],
  template: `
    <section class="card stack" aria-labelledby="skill-profile-title">
      <div class="spread">
        <h2 id="skill-profile-title">Hồ sơ kỹ năng</h2>
        @if (!loading() && !failed()) {
          <button class="button secondary" type="button" [disabled]="busy()" (click)="generate()">
            {{ busy() ? 'Đang cập nhật…' : profile() ? 'Tạo lại hồ sơ' : 'Tạo hồ sơ kỹ năng' }}
          </button>
        }
      </div>
      @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
      @if (notice()) { <p class="notice success" role="status">{{ notice() }}</p> }
      @let current = profile();
      @if (loading()) {
        <p class="muted" role="status">Đang tải hồ sơ kỹ năng…</p>
      } @else if (failed()) {
        <div><button class="button secondary" type="button" (click)="load()">Thử lại</button></div>
      } @else if (current) {
        <dl class="definition-list">
          @if (current.seniority) { <div><dt>Cấp độ nghề nghiệp</dt><dd>{{ labels[current.seniority] || current.seniority }}</dd></div> }
          @if (current.yearsEstimated != null) { <div><dt>Kinh nghiệm ước tính</dt><dd>{{ current.yearsEstimated | number:'1.0-1' }} năm</dd></div> }
          @if (current.practiceMonths != null) { <div><dt>Thời gian thực hành</dt><dd>{{ current.practiceMonths }} tháng</dd></div> }
        </dl>
        @if (current.summary) { <p class="pre-line">{{ current.summary }}</p> }
        @if (current.codeLevelReason) { <p class="muted pre-line">{{ current.codeLevelReason }}</p> }
        @if (current.topSkills?.length) {
          <div class="actions">
            @for (skill of current.topSkills; track $index) { <span class="badge">{{ skill.name }}</span> }
          </div>
        }
        @if (editing()) {
          <form class="cv-entry stack" (submit)="save($event)">
            <h3>Chỉnh sửa hồ sơ kỹ năng</h3>
            <label>Cấp độ nghề nghiệp
              <select name="seniority" [value]="current.seniority ?? ''">
                <option value="">Chọn cấp độ</option>
                @for (option of seniorityCodes; track option) { <option [value]="option">{{ labels[option] }}</option> }
              </select>
            </label>
            <label>Tóm tắt <textarea name="summary" rows="4" maxlength="2000" [value]="current.summary ?? ''"></textarea></label>
            <div class="form-actions">
              <button class="button secondary" type="button" [disabled]="busy()" (click)="editing.set(false)">Huỷ</button>
              <button class="button primary" type="submit" [disabled]="busy()">{{ busy() ? 'Đang lưu…' : 'Lưu thay đổi' }}</button>
            </div>
          </form>
        } @else {
          <div><button class="button secondary" type="button" [disabled]="busy()" (click)="editing.set(true)">Sửa hồ sơ kỹ năng</button></div>
        }
      } @else {
        <p class="muted">Chưa có hồ sơ kỹ năng cho CV này.</p>
      }
    </section>
  `
})
export class ResumeProfile implements OnInit {
  private readonly api = inject(Api);
  readonly resumeId = input.required<string>();
  readonly profile = signal<SkillProfile | null>(null);
  readonly loading = signal(true);
  readonly busy = signal(false);
  readonly editing = signal(false);
  readonly failed = signal(false);
  readonly error = signal('');
  readonly notice = signal('');
  readonly labels = seniority;
  readonly seniorityCodes = Object.keys(seniority);

  private get path(): string { return '/resumes/' + encodeURIComponent(this.resumeId()) + '/skill-profile'; }

  ngOnInit(): void { void this.load(); }

  async load(): Promise<void> {
    this.loading.set(true);
    this.failed.set(false);
    this.error.set('');
    try {
      this.profile.set(await loadOptional<SkillProfile>(this.api, this.path));
    } catch (error) {
      this.error.set(errorMessage(error));
      this.failed.set(true);
    } finally {
      this.loading.set(false);
    }
  }

  generate(): void { void this.mutate('POST', this.path + '/generate'); }

  save(event: Event): void {
    event.preventDefault();
    const form = new FormData(event.currentTarget as HTMLFormElement);
    void this.mutate('PUT', this.path, {
      seniority: form.get('seniority') || null,
      summary: String(form.get('summary') ?? '').trim()
    });
  }

  private async mutate(method: string, path: string, body?: unknown): Promise<void> {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.notice.set('');
    try {
      this.profile.set(await this.api.request<SkillProfile>(method, path, { body }));
      this.editing.set(false);
      this.notice.set('Đã cập nhật hồ sơ kỹ năng.');
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }
}

@Component({
  selector: 'ih-resume-review',
  imports: [DecimalPipe],
  template: `
    <section class="card stack" aria-labelledby="review-title">
      <div class="spread">
        <h2 id="review-title">Đánh giá CV</h2>
        @if (!loading() && !failed()) {
          <button class="button secondary" type="button" [disabled]="busy()" (click)="generate()">
            {{ busy() ? 'Đang đánh giá…' : review() ? 'Đánh giá lại' : 'Tạo đánh giá' }}
          </button>
        }
      </div>
      @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
      @if (busy()) { <p class="notice" role="status">Đang phân tích nội dung CV. Quá trình này có thể mất vài phút.</p> }
      @let result = review();
      @if (loading()) {
        <p class="muted" role="status">Đang tải đánh giá…</p>
      } @else if (failed()) {
        <div><button class="button secondary" type="button" (click)="load()">Thử lại</button></div>
      } @else if (result) {
        <div>
          <p class="muted">Điểm tổng</p><p class="score-value">{{ result.overallScore | number:'1.0-1' }}/10</p>
        </div>
        <div class="form-columns">
          @for (group of sectionLabels; track group.key) {
            @if (result.sections?.[group.key]; as score) {
              <div class="cv-entry stack">
                <h3>{{ group.label }} · {{ score.score | number:'1.0-1' }}/10</h3>
                @if (score.feedback) { <p class="pre-line">{{ score.feedback }}</p> }
              </div>
            }
          }
        </div>
        @if (result.strengths?.length) {
          <h3>Điểm mạnh</h3>
          <ul class="compact-list">@for (item of result.strengths; track $index) { <li>{{ item }}</li> }</ul>
        }
        @if (result.weaknesses?.length) {
          <h3>Điểm cần cải thiện</h3>
          <ul class="compact-list">@for (item of result.weaknesses; track $index) { <li>{{ item }}</li> }</ul>
        }
        @if (result.priorityActions?.length) {
          <h3>Việc nên ưu tiên</h3>
          <ol class="compact-list">@for (item of result.priorityActions; track $index) { <li>{{ item }}</li> }</ol>
        }
        @if (result.claimChecks?.length) {
          <details class="stack">
            <summary>Đối chiếu với mã nguồn trong CV</summary>
            @for (check of result.claimChecks; track $index) {
              <div class="cv-entry stack">
                <strong>{{ check.claim }}</strong>
                <p>{{ verdicts[check.verdict] || 'Chưa xác định' }}</p>
                @if (check.repo) { <p class="muted">{{ check.repo }}</p> }
                @if (check.evidence) { <p class="pre-line">{{ check.evidence }}</p> }
              </div>
            }
          </details>
        }
      } @else {
        <p class="muted">Tạo đánh giá sau khi tệp CV đã được xử lý.</p>
      }
    </section>
  `
})
export class ResumeReviewPanel implements OnInit {
  private readonly api = inject(Api);
  readonly resumeId = input.required<string>();
  readonly review = signal<Review | null>(null);
  readonly loading = signal(true);
  readonly busy = signal(false);
  readonly failed = signal(false);
  readonly error = signal('');
  readonly sectionLabels = sectionLabels;
  readonly verdicts = verdictLabels;

  private get path(): string { return '/resumes/' + encodeURIComponent(this.resumeId()) + '/review'; }

  ngOnInit(): void { void this.load(); }

  async load(): Promise<void> {
    this.loading.set(true);
    this.failed.set(false);
    this.error.set('');
    try {
      this.review.set(await loadOptional<Review>(this.api, this.path));
    } catch (error) {
      this.error.set(errorMessage(error));
      this.failed.set(true);
    } finally {
      this.loading.set(false);
    }
  }

  async generate(): Promise<void> {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    try {
      this.review.set(await this.api.request<Review>('POST', this.path + '/generate'));
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }
}
