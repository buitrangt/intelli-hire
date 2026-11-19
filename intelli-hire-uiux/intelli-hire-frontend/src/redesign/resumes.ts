import { DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Api, errorMessage } from './api';
import { ResumeAttachment } from './resume-attachment';
import { ResumeSection } from './resume-sections';
import { ResumeProfile, ResumeReviewPanel } from './resume-assessments';

interface Resume {
  id: string;
  title: string;
  status: string;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

const endpoint = (id: string) => '/resumes/' + encodeURIComponent(id);
const labels: Record<string, string> = {
  UPLOADED: 'Chờ xử lý', PARSING: 'Đang xử lý', COMPLETED: 'Đã xử lý',
  FAILED: 'Xử lý thất bại', DELETED: 'Đã xoá'
};

@Component({
  selector: 'ih-resume-status',
  inputs: ['status'],
  template: '<span class="badge" [attr.data-status]="status">{{ label }}</span>'
})
export class ResumeStatus {
  status = '';
  get label(): string { return labels[this.status] ?? 'Đang cập nhật'; }
}

@Component({
  imports: [DatePipe, RouterLink, ResumeStatus],
  template: `
    <header class="page-heading">
      <div><h1>Thư viện CV</h1><p>Quản lý CV dùng để luyện phỏng vấn và phân tích mô tả công việc.</p></div>
      <a class="button primary" routerLink="/resumes/create">
        <span class="material-icons" aria-hidden="true">add</span> Tạo CV
      </a>
    </header>

    @if (loading()) {
      <p class="notice" role="status">Đang tải thư viện CV…</p>
    } @else if (error()) {
      <p class="notice danger" role="alert">{{ error() }}</p>
      <button class="button secondary" type="button" (click)="load()">Thử lại</button>
    } @else if (!items().length) {
      <section class="card empty-state">
        <span class="material-icons feature-icon" aria-hidden="true">description</span>
        <h2>Chưa có CV</h2>
        <p>Tạo CV đầu tiên để lưu kinh nghiệm, học vấn và kỹ năng của bạn.</p>
        <a class="button secondary" routerLink="/resumes/create">Tạo CV đầu tiên</a>
      </section>
    } @else {
      <div class="resume-grid">
        @for (item of items(); track item.id) {
          <article class="card resume-card">
            <div class="spread">
              <span class="material-icons feature-icon" aria-hidden="true">description</span>
              <ih-resume-status [status]="item.status" />
            </div>
            <h2><a [routerLink]="['/resumes', item.id]">{{ item.title }}</a></h2>
            <p class="muted">Cập nhật {{ item.updatedAt | date:'dd/MM/yyyy' }}</p>
            <a class="row-link" [routerLink]="['/resumes', item.id]">
              Mở CV <span class="material-icons" aria-hidden="true">arrow_forward</span>
            </a>
          </article>
        }
      </div>
    }
  `
})
export class ResumeLibrary implements OnInit {
  private readonly api = inject(Api);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly items = signal<Resume[]>([]);

  ngOnInit(): void { void this.load(); }

  async load(): Promise<void> {
    this.loading.set(true);
    this.error.set('');
    try {
      this.items.set(await this.api.request<Resume[]>('GET', '/resumes'));
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }
}

@Component({
  imports: [RouterLink],
  template: `
    <div class="focused">
      <a class="back-link" [routerLink]="back">← {{ id ? 'Về chi tiết CV' : 'Về thư viện CV' }}</a>
      <header class="page-heading"><h1>{{ id ? 'Sửa CV' : 'Tạo CV' }}</h1></header>
      @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
      @if (loading()) {
        <p class="notice" role="status">Đang tải CV…</p>
      } @else if (!id || existing()) {
        <form class="card stack" (submit)="submit($event)">
          <label>Tên CV <input name="title" [value]="existing()?.title ?? ''" maxlength="255" required></label>
          <p class="muted">Dùng tên giúp bạn nhận ra vị trí hoặc phiên bản của CV.</p>
          <div class="form-actions">
            <a class="button secondary" [routerLink]="back">Huỷ</a>
            <button class="button primary" type="submit" [disabled]="saving()">
              {{ saving() ? 'Đang lưu…' : id ? 'Lưu thay đổi' : 'Tạo CV' }}
            </button>
          </div>
        </form>
      } @else {
        <button class="button secondary" type="button" (click)="load()">Thử lại</button>
      }
    </div>
  `
})
export class ResumeEditor implements OnInit {
  private readonly api = inject(Api);
  private readonly router = inject(Router);
  readonly id = inject(ActivatedRoute).snapshot.paramMap.get('id');
  readonly back = this.id ? ['/resumes', this.id] : ['/resumes'];
  readonly existing = signal<Resume | null>(null);
  readonly loading = signal(!!this.id);
  readonly saving = signal(false);
  readonly error = signal('');

  ngOnInit(): void { if (this.id) void this.load(); }

  async load(): Promise<void> {
    if (!this.id) return;
    this.loading.set(true);
    this.error.set('');
    try {
      this.existing.set(await this.api.request<Resume>('GET', endpoint(this.id)));
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }

  async submit(event: Event): Promise<void> {
    event.preventDefault();
    if (this.saving()) return;
    const title = String(new FormData(event.currentTarget as HTMLFormElement).get('title') ?? '').trim();
    if (!title) {
      this.error.set('Nhập tên CV.');
      return;
    }
    this.saving.set(true);
    this.error.set('');
    try {
      const saved = await this.api.request<Resume>(
        this.id ? 'PUT' : 'POST', this.id ? endpoint(this.id) : '/resumes', { body: { title } }
      );
      await this.router.navigate(['/resumes', saved.id]);
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.saving.set(false);
    }
  }
}

@Component({
  imports: [DatePipe, RouterLink, ResumeStatus, ResumeAttachment, ResumeSection, ResumeProfile, ResumeReviewPanel],
  template: `
    <a class="back-link" routerLink="/resumes">← Về thư viện CV</a>
    @let resume = item();
    @if (loading()) {
      <p class="notice" role="status">Đang tải CV…</p>
    } @else if (resume) {
      <header class="page-heading">
        <div><h1>{{ resume.title }}</h1><ih-resume-status [status]="resume.status" /></div>
        <div class="actions">
          <button class="button secondary danger-action" type="button" [disabled]="deleting()" (click)="deletion.showModal()">Xoá CV</button>
          <a class="button primary" [routerLink]="['/resumes', resume.id, 'edit']">Sửa CV</a>
        </div>
      </header>
      @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
      <div class="stack">
        <ih-resume-file [resumeId]="resume.id" (changed)="refresh()" />
        <ih-resume-section [resumeId]="resume.id" kind="contact" [revision]="revision()" />
        <ih-resume-section [resumeId]="resume.id" kind="experiences" [revision]="revision()" />
        <ih-resume-section [resumeId]="resume.id" kind="educations" [revision]="revision()" />
        <ih-resume-section [resumeId]="resume.id" kind="skills" [revision]="revision()" />
        <ih-resume-profile [resumeId]="resume.id" />
        <ih-resume-review [resumeId]="resume.id" />
        <p class="muted">Ngày tạo {{ resume.createdAt | date:'dd/MM/yyyy' }} · Cập nhật {{ resume.updatedAt | date:'dd/MM/yyyy' }}</p>
      </div>
      <dialog #deletion aria-labelledby="delete-resume-title">
        <form method="dialog" class="stack">
          <h2 id="delete-resume-title">Xoá CV?</h2>
          <p>“{{ resume.title }}” sẽ bị gỡ khỏi thư viện CV.</p>
          <div class="form-actions">
            <button class="button secondary" autofocus>Huỷ</button>
            <button class="button danger-button" (click)="remove()">Xoá CV</button>
          </div>
        </form>
      </dialog>
    } @else {
      <p class="notice danger" role="alert">{{ error() }}</p>
      <button class="button secondary" type="button" (click)="load()">Thử lại</button>
    }
  `
})
export class ResumeDetail implements OnInit {
  private readonly api = inject(Api);
  private readonly router = inject(Router);
  private readonly id = inject(ActivatedRoute).snapshot.paramMap.get('id')!;
  readonly item = signal<Resume | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly deleting = signal(false);
  readonly revision = signal(0);

  ngOnInit(): void { void this.load(); }

  async refresh(): Promise<void> {
    try {
      this.item.set(await this.api.request<Resume>('GET', endpoint(this.id)));
      this.revision.update(value => value + 1);
    } catch (error) {
      this.error.set(errorMessage(error));
    }
  }

  async remove(): Promise<void> {
    if (this.deleting()) return;
    this.deleting.set(true);
    this.error.set('');
    try {
      await this.api.request('DELETE', endpoint(this.id));
      await this.router.navigateByUrl('/resumes');
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.deleting.set(false);
    }
  }

  async load(): Promise<void> {
    this.loading.set(true);
    this.error.set('');
    try {
      this.item.set(await this.api.request<Resume>('GET', endpoint(this.id)));
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }
}
