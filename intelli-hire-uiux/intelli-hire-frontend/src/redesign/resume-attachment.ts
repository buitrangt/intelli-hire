import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, input, OnDestroy, OnInit, output, signal } from '@angular/core';
import { Api, errorMessage } from './api';

interface ResumeFile {
  originalName: string;
  fileSizeBytes: number;
}

interface ParseJob {
  id: string;
  status: 'QUEUED' | 'RUNNING' | 'SUCCEEDED' | 'FAILED' | 'CANCELED';
  progress: number;
  errorMessage?: string;
}

const jobLabels: Record<ParseJob['status'], string> = {
  QUEUED: 'Đang chờ xử lý', RUNNING: 'Đang đọc CV',
  SUCCEEDED: 'Đã xử lý', FAILED: 'Xử lý thất bại', CANCELED: 'Đã huỷ'
};

@Component({
  selector: 'ih-resume-file',
  template: `
    <section class="card stack" aria-labelledby="resume-file-heading">
      <h2 id="resume-file-heading">Tệp CV</h2>
      @let attachment = file();
      @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
      @if (loading()) {
        <p role="status" class="muted">Đang tải thông tin tệp…</p>
      } @else if (loadFailed()) {
        <div><button class="button secondary" type="button" (click)="load()">Thử lại</button></div>
      } @else if (attachment) {
        <div class="spread">
          <div><strong>{{ attachment.originalName }}</strong><p class="muted">{{ sizeLabel(attachment.fileSizeBytes) }}</p></div>
          <div class="actions">
            <button class="button secondary" type="button" [disabled]="busy()" (click)="download()">Tải xuống</button>
            <button class="button secondary danger-action" type="button" [disabled]="busy() || active()"
                    (click)="confirmDelete.showModal()">Xoá tệp</button>
          </div>
        </div>
        @if (job(); as parsed) {
          <div class="stack">
            <strong>{{ jobLabels[parsed.status] }}</strong>
            @if (active()) {
              <progress max="100" [value]="parsed.progress" aria-label="Tiến độ xử lý CV"></progress>
            }
            @if (parsed.errorMessage && parsed.status === 'FAILED') {
              <p class="notice danger" role="status">{{ parsed.errorMessage }}</p>
            }
          </div>
        }
        <div class="actions">
          @if (job()?.status === 'QUEUED') {
            <button class="button secondary" type="button" [disabled]="busy()" (click)="cancel()">Huỷ xử lý</button>
          }
          @if (!active()) {
            <button class="button secondary" type="button" [disabled]="busy()" (click)="reprocess()">
              {{ job()?.status === 'FAILED' ? 'Thử xử lý lại' : 'Xử lý lại' }}
            </button>
          }
        </div>
      } @else {
        <p class="muted" id="resume-attachment-help">Tải lên một tệp PDF hoặc DOCX, tối đa 5 MB.</p>
        <form class="stack" (submit)="upload($event)">
          <label>Chọn tệp CV
            <input type="file" name="file" accept=".pdf,.docx" aria-describedby="resume-attachment-help" required>
          </label>
          <div><button class="button secondary" type="submit" [disabled]="busy()">
            {{ busy() ? 'Đang tải lên…' : 'Tải tệp lên' }}
          </button></div>
        </form>
      }
    </section>
    <dialog #confirmDelete aria-labelledby="attachment-delete-title">
      <form method="dialog" class="stack">
        <h2 id="attachment-delete-title">Xoá tệp CV?</h2>
        <p>Tệp {{ file()?.originalName }} sẽ bị gỡ khỏi CV này.</p>
        <div class="form-actions">
          <button class="button secondary" value="cancel" autofocus>Huỷ</button>
          <button class="button danger-button" value="confirm" (click)="remove()">Xoá tệp</button>
        </div>
      </form>
    </dialog>
  `
})
export class ResumeAttachment implements OnInit, OnDestroy {
  private readonly api = inject(Api);
  private timer?: ReturnType<typeof setTimeout>;
  private destroyed = false;
  readonly resumeId = input.required<string>();
  readonly changed = output<void>();
  readonly file = signal<ResumeFile | null>(null);
  readonly job = signal<ParseJob | null>(null);
  readonly loading = signal(true);
  readonly loadFailed = signal(false);
  readonly busy = signal(false);
  readonly error = signal('');
  readonly jobLabels = jobLabels;

  ngOnInit(): void { void this.load(); }

  ngOnDestroy(): void {
    this.destroyed = true;
    clearTimeout(this.timer);
  }

  active(): boolean {
    return this.job()?.status === 'QUEUED' || this.job()?.status === 'RUNNING';
  }

  sizeLabel(bytes: number): string {
    return new Intl.NumberFormat('vi', { maximumFractionDigits: 1 }).format(bytes / 1024) + ' KB';
  }

  async load(): Promise<void> {
    this.loading.set(true);
    this.loadFailed.set(false);
    this.error.set('');
    try {
      this.file.set(await this.fetchOptional<ResumeFile>(this.path + '/files'));
      this.acceptJob(this.file() ? await this.fetchOptional<ParseJob>(this.path + '/parse-job') : null);
    } catch (error) {
      this.error.set(errorMessage(error));
      this.loadFailed.set(true);
    } finally {
      this.loading.set(false);
    }
  }

  upload(event: Event): void {
    event.preventDefault();
    const body = new FormData(event.currentTarget as HTMLFormElement);
    const file = body.get('file');
    if (!(file instanceof File) || !file.size || file.size > 5 * 1024 * 1024 || !/\.(pdf|docx)$/i.test(file.name)) {
      this.error.set('Chọn tệp PDF hoặc DOCX có dung lượng tối đa 5 MB.');
      return;
    }
    void this.run(async () => {
      this.file.set(await this.api.request<ResumeFile>('POST', this.path + '/files', { body }));
      this.changed.emit();
      this.acceptJob(await this.fetchOptional<ParseJob>(this.path + '/parse-job'));
    });
  }

  remove(): void {
    void this.run(async () => {
      await this.api.request('DELETE', this.path + '/files');
      this.acceptJob(null);
      this.file.set(null);
      this.changed.emit();
    });
  }

  download(): void {
    void this.run(async () => {
      const filename = this.file()?.originalName ?? 'cv';
      const data = await this.api.request<Blob>('GET', this.path + '/files/download', { blob: true });
      const url = URL.createObjectURL(data);
      const link = document.createElement('a');
      link.href = url;
      link.download = filename;
      link.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    });
  }

  reprocess(): void {
    void this.run(async () => {
      this.acceptJob(await this.api.request<ParseJob>('POST', '/parse-jobs', {
        body: { resumeId: this.resumeId(), jobType: 'REPARSE' }
      }));
      this.changed.emit();
    });
  }

  cancel(): void {
    const job = this.job();
    if (job?.status !== 'QUEUED') return;
    void this.run(async () => {
      this.acceptJob(await this.api.request<ParseJob>('PUT', '/parse-jobs/' + encodeURIComponent(job.id) + '/cancel'));
      this.changed.emit();
    });
  }

  private get path(): string {
    return '/resumes/' + encodeURIComponent(this.resumeId());
  }

  private acceptJob(job: ParseJob | null): void {
    clearTimeout(this.timer);
    this.job.set(job);
    if (job && this.active() && !this.destroyed) {
      this.timer = setTimeout(() => void this.poll(job.id), 2500);
    }
  }

  private async poll(id: string): Promise<void> {
    if (this.busy()) {
      this.acceptJob(this.job());
      return;
    }
    const previous = this.job();
    try {
      const next = await this.api.request<ParseJob>('GET', '/parse-jobs/' + encodeURIComponent(id));
      if (this.destroyed || this.job() !== previous) return;
      this.acceptJob(next);
      if (!this.active()) this.changed.emit();
    } catch (error) {
      if (this.destroyed || this.job() !== previous) return;
      this.error.set(errorMessage(error));
      this.loadFailed.set(true);
    }
  }

  private async fetchOptional<T>(path: string): Promise<T | null> {
    try {
      return await this.api.request<T>('GET', path);
    } catch (error) {
      if (error instanceof HttpErrorResponse && error.status === 404) return null;
      throw error;
    }
  }

  private async run(operation: () => Promise<void>): Promise<void> {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    try {
      await operation();
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }
}
