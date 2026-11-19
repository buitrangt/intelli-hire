import { Component, inject, OnInit, signal } from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Api, errorMessage } from './api';
import { CatalogueSelect } from './question-pages';
import { emptyCatalogues, loadCatalogues, NamedOption, optionName, QuestionCatalogues } from './question-contracts';

interface CatalogueItem extends NamedOption {
  description?: string;
  parentId?: string;
  order?: number;
  weight?: number;
  children?: CatalogueItem[];
}
type Catalogue = 'topics' | 'tags' | 'difficulties';

const metadata: Record<Catalogue, { title: string; singular: string; limit: number }> = {
  topics: { title: 'Chủ đề', singular: 'chủ đề', limit: 150 },
  tags: { title: 'Thẻ', singular: 'thẻ', limit: 100 },
  difficulties: { title: 'Độ khó', singular: 'mức độ khó', limit: 50 }
};

@Component({
  imports: [RouterLink, NgTemplateOutlet],
  template: `
    <a class="back-link" routerLink="/questions/overview">← Về công cụ câu hỏi</a>
    <header class="page-heading">
      <h1>{{ meta.title }}</h1>
      @if (staff && !loading() && !failed()) {
        <button class="button primary" type="button" (click)="create()">Thêm {{ meta.singular }}</button>
      }
    </header>
    @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
    @if (loading()) {
      <p class="notice" role="status">Đang tải danh mục…</p>
    } @else if (failed()) {
      <button class="button secondary" type="button" (click)="load()">Thử lại</button>
    } @else {
      <div class="content-split">
        <section class="card stack">
          <h2>{{ kind === 'topics' ? 'Cây chủ đề' : 'Danh sách ' + meta.singular }}</h2>
          @let items = kind === 'topics' ? tree() : flat();
          @if (items.length) {
            <ng-container *ngTemplateOutlet="list; context: { $implicit: items }" />
          } @else { <p class="muted">Danh mục chưa có dữ liệu.</p> }
        </section>
        @if (draft(); as active) {
          <form class="card stack" (submit)="save($event)">
            <h2>{{ active.id ? 'Sửa ' + meta.singular : 'Thêm ' + meta.singular }}</h2>
            <label>Tên <input name="name" [attr.maxlength]="meta.limit" [value]="active.name" required></label>
            @if (kind !== 'tags') {
              <label>Mô tả
                <textarea name="description" rows="4" [attr.maxlength]="kind === 'topics' ? 5000 : 255"
                          [value]="active.description ?? ''"></textarea>
              </label>
            }
            @if (kind === 'topics') {
              <label>Chủ đề cha
                <select name="parentId">
                  <option value="" [selected]="!active.parentId">Chủ đề gốc</option>
                  @for (item of flat(); track item.id) {
                    @if (canParent(item.id, active.id)) {
                      <option [selected]="item.id === active.parentId" [value]="item.id">{{ item.name }}</option>
                    }
                  }
                </select>
              </label>
              <label>Thứ tự <input type="number" name="order" min="0" [value]="active.order ?? 0"></label>
            }
            @if (kind === 'difficulties') {
              <label>Trọng số <input type="number" name="weight" min="1" max="10" [value]="active.weight ?? 1" required></label>
            }
            <div class="form-actions">
              <button class="button secondary" type="button" [disabled]="busy()" (click)="draft.set(null)">Huỷ</button>
              <button class="button primary" type="submit" [disabled]="busy()">{{ busy() ? 'Đang lưu…' : 'Lưu' }}</button>
            </div>
          </form>
        }
      </div>
    }

    <ng-template #list let-items>
      <ul class="catalogue-list">
        @for (item of items; track item.id) {
          <li>
            <div class="spread">
              <div><strong>{{ item.name }}</strong>
                @if (item.description) { <p class="muted pre-line">{{ item.description }}</p> }
                @if (item.weight != null) { <p class="muted">Trọng số {{ item.weight }}</p> }
              </div>
              @if (staff) {
                <div class="actions">
                  <button type="button" class="button secondary" [disabled]="busy()" [attr.aria-label]="'Sửa ' + item.name" (click)="edit(item.id)">Sửa</button>
                  <button type="button" class="button secondary danger-action" [disabled]="busy()" [attr.aria-label]="'Xoá ' + item.name"
                          (click)="pending.set(item); deletion.showModal()">Xoá</button>
                </div>
              }
            </div>
            @if (item.children?.length) { <ng-container *ngTemplateOutlet="list; context: { $implicit: item.children }" /> }
          </li>
        }
      </ul>
    </ng-template>
    <dialog #deletion aria-labelledby="delete-catalogue-title">
      <form method="dialog" class="stack">
        <h2 id="delete-catalogue-title">Xoá {{ meta.singular }}?</h2>
        <p>“{{ pending()?.name }}” sẽ bị gỡ khỏi danh mục.</p>
        <div class="form-actions">
          <button class="button secondary" autofocus>Huỷ</button>
          <button class="button danger-button" (click)="remove()">Xoá</button>
        </div>
      </form>
    </dialog>
  `
})
export class CataloguePage implements OnInit {
  private readonly api = inject(Api);
  readonly kind = inject(ActivatedRoute).snapshot.data['kind'] as Catalogue;
  readonly meta = metadata[this.kind];
  readonly staff = this.api.isAdmin();
  readonly flat = signal<CatalogueItem[]>([]);
  readonly tree = signal<CatalogueItem[]>([]);
  readonly draft = signal<CatalogueItem | null>(null);
  readonly pending = signal<CatalogueItem | null>(null);
  readonly loading = signal(true);
  readonly busy = signal(false);
  readonly failed = signal(false);
  readonly error = signal('');

  private get path(): string { return '/' + this.kind; }

  ngOnInit(): void { void this.load(); }

  async load(): Promise<void> {
    this.loading.set(true);
    this.error.set('');
    this.failed.set(false);
    try {
      const [items, tree] = await Promise.all([
        this.api.request<CatalogueItem[]>('GET', this.path),
        this.kind === 'topics' ? this.api.request<CatalogueItem[]>('GET', this.path + '/tree') : Promise.resolve([])
      ]);
      this.flat.set(items);
      this.tree.set(tree);
    } catch (error) {
      this.failed.set(true);
      this.error.set(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }

  create(): void { this.draft.set({ id: '', name: '' }); }

  edit(id: string): void {
    const item = this.flat().find(item => item.id === id);
    if (item) this.draft.set(item);
  }

  canParent(parent: string, item: string): boolean {
    const visited = new Set<string>();
    let id: string | undefined = parent;
    while (id && !visited.has(id)) {
      if (id === item) return false;
      visited.add(id);
      const ancestor = this.flat().find(option => option.id === id);
      id = ancestor?.parentId;
    }
    return true;
  }

  save(event: Event): void {
    event.preventDefault();
    const form = new FormData(event.currentTarget as HTMLFormElement);
    const id = this.draft()?.id;
    const value = (name: string) => String(form.get(name) ?? '').trim();
    const body: Record<string, string | number | null> = { name: value('name') };
    if (this.kind !== 'tags') body['description'] = value('description');
    if (this.kind === 'topics') {
      body['parentId'] = value('parentId') || null;
      body['order'] = Number(value('order') || '0');
    }
    if (this.kind === 'difficulties') body['weight'] = Number(value('weight'));
    void this.mutate(async () => {
      if (!body['name']) throw new Error('Nhập tên ' + this.meta.singular + '.');
      await this.api.request(id ? 'PUT' : 'POST', id ? this.path + '/' + encodeURIComponent(id) : this.path, { body });
      this.draft.set(null);
    });
  }

  remove(): void {
    const id = this.pending()?.id;
    if (!id) return;
    void this.mutate(async () => {
      await this.api.request('DELETE', this.path + '/' + encodeURIComponent(id));
      if (this.draft()?.id === id) this.draft.set(null);
    });
  }

  private async mutate(operation: () => Promise<void>): Promise<void> {
    if (!this.staff || this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    try {
      await operation();
      await this.load();
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }
}

interface Article {
  id: string;
  topicId: string;
  difficultyId?: string;
  title: string;
  url: string;
  source?: string;
}

interface ArticlePage {
  content: Article[];
  totalPages: number;
}

function webLink(raw: string): string | null {
  try {
    const parsed = new URL(raw);
    return ['https:', 'http:'].includes(parsed.protocol) ? parsed.href : null;
  } catch {
    return null;
  }
}

@Component({
  imports: [RouterLink, CatalogueSelect],
  template: `
    <a class="back-link" routerLink="/questions/overview">← Về công cụ câu hỏi</a>
    <header class="page-heading">
      <div><h1>Bài học</h1><p>Tìm tài liệu đọc thêm theo chủ đề và độ khó.</p></div>
      @if (staff) { <button class="button primary" type="button" (click)="create()">Thêm bài học</button> }
    </header>
    <div class="stack">
      <form class="card filter-row" (submit)="filter($event)">
        <ih-catalogue-select name="topicId" label="Chủ đề" [options]="catalogues().topics" />
        <ih-catalogue-select name="difficultyId" label="Độ khó" [options]="catalogues().difficulties" />
        <button class="button secondary" type="reset" (click)="clear()">Đặt lại</button>
        <button class="button primary" type="submit">Lọc bài học</button>
      </form>
      @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
      @if (draft(); as item) {
        <form class="card stack" (submit)="save($event)">
          <h2>{{ item.id ? 'Sửa bài học' : 'Thêm bài học' }}</h2>
          <div class="form-columns">
            <label>Tiêu đề <input name="title" [value]="item.title" maxlength="255" required></label>
            <label>Nguồn <input name="source" [value]="item.source ?? ''" maxlength="100"></label>
            <ih-catalogue-select name="topicId" label="Chủ đề" [options]="catalogues().topics" [selected]="item.topicId" [required]="true" />
            <ih-catalogue-select name="difficultyId" label="Độ khó" [options]="catalogues().difficulties" [selected]="item.difficultyId ?? ''" />
          </div>
          <label>Đường dẫn <input name="url" type="url" [value]="item.url" maxlength="1000" required></label>
          <div class="form-actions">
            <button class="button secondary" type="button" [disabled]="busy()" (click)="draft.set(null)">Huỷ</button>
            <button class="button primary" type="submit" [disabled]="busy()">{{ busy() ? 'Đang lưu…' : 'Lưu bài học' }}</button>
          </div>
        </form>
      }
      @if (loading()) {
        <p class="notice" role="status">Đang tải bài học…</p>
      } @else if (failed()) {
        <div><button class="button secondary" type="button" (click)="load(page)">Thử lại</button></div>
      } @else {
        @for (item of result()?.content; track item.id) {
          <article class="card stack">
            <div class="spread">
              <h2>
                @if (href(item.url); as url) {
                  <a [href]="url" target="_blank" rel="noopener noreferrer">{{ item.title }}</a>
                } @else { {{ item.title }} }
              </h2>
              @if (staff) {
                <div class="actions">
                  <button class="button secondary" type="button" [disabled]="busy()" (click)="draft.set(item)">Sửa</button>
                  <button class="button secondary danger-action" type="button" [disabled]="busy()"
                          (click)="pending.set(item); deletion.showModal()">Xoá</button>
                </div>
              }
            </div>
            <div class="actions">
              <span class="badge">{{ label(catalogues().topics, item.topicId) }}</span>
              @if (item.difficultyId) { <span class="badge">{{ label(catalogues().difficulties, item.difficultyId) }}</span> }
              @if (item.source) { <span class="muted">{{ item.source }}</span> }
            </div>
          </article>
        } @empty { <p class="card empty-state">Không tìm thấy bài học.</p> }
        @if ((result()?.totalPages ?? 0) > 1) {
          <div class="pagination">
            <button class="button secondary" type="button" [disabled]="page === 0" (click)="load(page - 1)">Trang trước</button>
            <span>Trang {{ page + 1 }} / {{ result()?.totalPages }}</span>
            <button class="button secondary" type="button" [disabled]="page + 1 >= (result()?.totalPages ?? 0)" (click)="load(page + 1)">Trang sau</button>
          </div>
        }
      }
    </div>
    <dialog #deletion aria-labelledby="article-delete-title">
      <form method="dialog" class="stack">
        <h2 id="article-delete-title">Xoá bài học?</h2>
        <p>“{{ pending()?.title }}” sẽ bị gỡ khỏi danh sách.</p>
        <div class="form-actions">
          <button class="button secondary" autofocus>Huỷ</button>
          <button class="button danger-button" (click)="remove()">Xoá bài học</button>
        </div>
      </form>
    </dialog>
  `
})
export class StudyArticles implements OnInit {
  private readonly api = inject(Api);
  readonly staff = this.api.isAdmin();
  readonly catalogues = signal<QuestionCatalogues>(emptyCatalogues);
  readonly result = signal<ArticlePage | null>(null);
  readonly draft = signal<Article | null>(null);
  readonly pending = signal<Article | null>(null);
  readonly loading = signal(true);
  readonly busy = signal(false);
  readonly failed = signal(false);
  readonly error = signal('');
  readonly href = webLink;
  readonly label = optionName;
  private filters: Record<string, string> = {};
  page = 0;

  ngOnInit(): void {
    void this.load();
    void loadCatalogues(this.api).then(data => this.catalogues.set(data)).catch(error => this.error.set(errorMessage(error)));
  }

  create(): void { this.draft.set({ id: '', title: '', url: '', topicId: '' }); }

  filter(event: Event): void {
    event.preventDefault();
    const form = new FormData(event.currentTarget as HTMLFormElement);
    this.filters = {};
    for (const key of ['topicId', 'difficultyId']) {
      if (form.get(key)) this.filters[key] = String(form.get(key));
    }
    void this.load();
  }

  clear(): void { this.filters = {}; void this.load(); }

  async load(page = 0): Promise<void> {
    this.loading.set(true);
    this.error.set('');
    this.failed.set(false);
    this.page = page;
    try {
      this.result.set(await this.api.request<ArticlePage>('GET', '/study-articles', {
        query: { ...this.filters, page, size: 20 }
      }));
    } catch (error) {
      this.failed.set(true);
      this.error.set(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }

  save(event: Event): void {
    event.preventDefault();
    const form = new FormData(event.currentTarget as HTMLFormElement);
    const id = this.draft()?.id;
    const value = (name: string) => String(form.get(name) ?? '').trim();
    void this.mutate(async () => {
      const url = webLink(value('url'));
      if (!url || !value('title')) throw new Error('Nhập tiêu đề và đường dẫn HTTP hoặc HTTPS.');
      const body = {
        url, title: value('title'), topicId: value('topicId'),
        difficultyId: value('difficultyId') || null, source: value('source')
      };
      await this.api.request(id ? 'PUT' : 'POST', id ? '/study-articles/' + encodeURIComponent(id) : '/study-articles', { body });
      this.draft.set(null);
    });
  }

  remove(): void {
    const id = this.pending()?.id;
    if (!id) return;
    void this.mutate(async () => {
      await this.api.request('DELETE', '/study-articles/' + encodeURIComponent(id));
      if (this.draft()?.id === id) this.draft.set(null);
    });
  }

  private async mutate(operation: () => Promise<void>): Promise<void> {
    if (this.busy() || !this.staff) return;
    this.busy.set(true);
    this.error.set('');
    try {
      await operation();
      await this.load();
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }
}
