import { DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Api, errorMessage } from './api';
import { emptyCatalogues, loadCatalogues, optionName, Question, QuestionPage, questionKind, questionKinds, questionStatuses } from './question-contracts';
import { CatalogueSelect } from './question-pages';
import { ModerationCount } from './moderation-count';

@Component({
  imports: [DatePipe, RouterLink, CatalogueSelect],
  template: `
    <header class="page-heading">
      <div><h1>Kiểm duyệt câu hỏi</h1><p>Xem đóng góp và quyết định câu hỏi nào được đưa vào ngân hàng.</p></div>
      <div class="actions">
        <a class="button secondary" routerLink="/questions/overview">Công cụ câu hỏi</a>
        <a class="button primary" routerLink="/questions/create">Tạo câu hỏi</a>
      </div>
    </header>
    <div class="stack">
      <div class="segmented" role="group" aria-label="Trạng thái kiểm duyệt">
        @for (tab of tabs; track tab.value) {
          <button type="button" [attr.aria-pressed]="status() === tab.value" (click)="switchStatus(tab.value)">{{ tab.label }}</button>
        }
      </div>
      <form class="card filter-row" (submit)="search($event)">
        <label>Từ khoá <input type="search" name="keyword"></label>
        <ih-catalogue-select name="topicId" label="Chủ đề" [options]="catalogues().topics" />
        <ih-catalogue-select name="difficultyId" label="Độ khó" [options]="catalogues().difficulties" />
        <ih-catalogue-select name="type" label="Loại câu hỏi" [options]="kinds" />
        <button class="button secondary" type="reset" (click)="clear()">Đặt lại</button>
        <button class="button primary" type="submit">Lọc câu hỏi</button>
      </form>
      @if (notice()) { <p class="notice success" role="status">{{ notice() }}</p> }
      @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
      @if (loading()) {
        <p class="notice" role="status">Đang tải câu hỏi…</p>
      } @else if (failed()) {
        <div><button class="button secondary" type="button" (click)="load(page)">Thử lại</button></div>
      } @else if (result()?.content?.length) {
        <section class="card table-card" tabindex="0" aria-label="Hàng kiểm duyệt câu hỏi">
          <table class="moderation-table">
            <thead><tr><th>Trạng thái</th><th>Câu hỏi</th><th>Chủ đề</th><th>Loại</th><th>Người gửi</th><th>Thao tác</th></tr></thead>
            <tbody>
              @for (item of result()?.content; track item.id) {
                <tr>
                  <td>
                    <span class="badge" [attr.data-status]="item.status">{{ labels[item.status] || 'Đang cập nhật' }}</span>
                    @if (!item.active) { <p class="muted">Đã xoá</p> }
                  </td>
                  <td>
                    <a class="table-question" [routerLink]="['/questions', item.id]">{{ item.questionText }}</a>
                    @if (item.rejectionReason) { <p class="muted table-question">{{ item.rejectionReason }}</p> }
                  </td>
                  <td>{{ topicLabel(catalogues().topics, item.topicId) }}</td>
                  <td>{{ kindLabel(item.questionType) }}</td>
                  <td>{{ item.submittedBy || '—' }}<p class="muted">{{ item.createdAt | date:'dd/MM/yyyy' }}</p></td>
                  <td>
                    @if (item.active) {
                      <div class="actions">
                        @for (action of actions(item.status); track action.value) {
                          <button class="button secondary" type="button" [disabled]="busy()"
                                  (click)="open(item, action, changeDialog)">{{ action.label }}</button>
                        }
                      </div>
                    }
                  </td>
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
        <section class="card empty-state"><h2>Không tìm thấy câu hỏi</h2><p>Thử chọn trạng thái hoặc bộ lọc khác.</p></section>
      }
    </div>
    <dialog #changeDialog aria-labelledby="moderation-dialog-title">
      <form class="stack" (submit)="apply($event, changeDialog)">
        <h2 id="moderation-dialog-title">{{ target()?.action?.label }} câu hỏi?</h2>
        <p class="table-question">{{ target()?.item?.questionText }}</p>
        @if (target()?.action?.value === 'REJECTED') {
          <label>Lý do từ chối <textarea name="rejectionReason" maxlength="2000" rows="4"></textarea></label>
        }
        @if (dialogError()) { <p class="notice danger" role="alert">{{ dialogError() }}</p> }
        <div class="form-actions">
          <button class="button secondary" type="button" autofocus [disabled]="busy()" (click)="changeDialog.close()">Huỷ</button>
          <button class="button primary" type="submit" [disabled]="busy()">{{ busy() ? 'Đang cập nhật…' : target()?.action?.label }}</button>
        </div>
      </form>
    </dialog>
  `
})
export class AdminQuestions implements OnInit {
  private readonly api = inject(Api);
  private readonly count = inject(ModerationCount);
  private filters: Record<string, string> = {};
  private requestIndex = 0;
  readonly status = signal('PENDING');
  readonly target = signal<{ item: Question; action: Action } | null>(null);
  readonly catalogues = signal(emptyCatalogues);
  readonly result = signal<QuestionPage | null>(null);
  readonly loading = signal(true);
  readonly failed = signal(false);
  readonly busy = signal(false);
  readonly error = signal('');
  readonly notice = signal('');
  readonly dialogError = signal('');
  readonly labels = questionStatuses;
  readonly kinds = questionKinds;
  readonly kindLabel = questionKind;
  readonly topicLabel = optionName;
  readonly tabs = [{ value: '', label: 'Tất cả' }, ...Object.entries(questionStatuses).map(([value, label]) => ({ value, label }))];
  page = 0;

  ngOnInit(): void {
    void this.load();
    void loadCatalogues(this.api).then(data => this.catalogues.set(data)).catch(() => undefined);
  }

  actions(status: string): Action[] {
    if (status === 'PENDING') return [{ value: 'APPROVED', label: 'Duyệt' }, { value: 'REJECTED', label: 'Từ chối' }];
    if (status === 'ARCHIVED') return [{ value: 'PENDING', label: 'Khôi phục' }];
    return [{ value: 'ARCHIVED', label: 'Lưu trữ' }];
  }

  switchStatus(status: string): void {
    this.status.set(status);
    this.notice.set('');
    void this.load();
  }

  search(event: Event): void {
    event.preventDefault();
    const form = new FormData(event.currentTarget as HTMLFormElement);
    this.filters = {};
    for (const key of ['keyword', 'topicId', 'difficultyId', 'type']) {
      const value = String(form.get(key) ?? '').trim();
      if (value) this.filters[key] = value;
    }
    this.notice.set('');
    void this.load();
  }

  clear(): void { this.filters = {}; this.notice.set(''); void this.load(); }

  async load(page = 0): Promise<void> {
    const index = ++this.requestIndex;
    this.loading.set(true);
    this.failed.set(false);
    this.error.set('');
    this.page = page;
    try {
      const status = this.status();
      const result = await this.api.request<QuestionPage>('GET', '/admin/questions', {
        query: { ...this.filters, ...(status ? { status } : {}), page, size: 20 }
      });
      if (index !== this.requestIndex) return;
      if (page > 0 && !result.content.length) {
        await this.load(page - 1);
        return;
      }
      this.result.set(result);
    } catch (error) {
      if (index !== this.requestIndex) return;
      this.failed.set(true);
      this.error.set(errorMessage(error));
    } finally {
      if (index === this.requestIndex) this.loading.set(false);
    }
  }

  open(item: Question, action: Action, dialog: HTMLDialogElement): void {
    this.dialogError.set('');
    this.target.set({ item, action });
    dialog.querySelector('form')?.reset();
    dialog.showModal();
  }

  async apply(event: Event, dialog: HTMLDialogElement): Promise<void> {
    event.preventDefault();
    const target = this.target();
    if (!target || this.busy()) return;
    const status = target.action.value;
    const rejectionReason = String(new FormData(event.currentTarget as HTMLFormElement).get('rejectionReason') ?? '').trim();
    this.busy.set(true);
    this.dialogError.set('');
    try {
      await this.api.request('PATCH', '/admin/questions/' + encodeURIComponent(target.item.id) + '/moderation-status', {
        body: { status, ...(status === 'REJECTED' && rejectionReason ? { rejectionReason } : {}) }
      });
      dialog.close();
      this.notice.set('Đã cập nhật trạng thái câu hỏi.');
      await Promise.all([this.load(this.page), this.count.refresh()]);
    } catch (error) {
      this.dialogError.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }
}

type Action = { value: string; label: string };
