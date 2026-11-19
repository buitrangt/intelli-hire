import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Api, errorMessage } from './api';
import {
  emptyCatalogues, loadCatalogues, NamedOption, optionName, Question, QuestionCatalogues, QuestionPage, questionKind,
  questionKinds, questionPath, questionStatuses, Rubric
} from './question-contracts';

@Component({
  selector: 'ih-catalogue-select',
  inputs: ['name', 'label', 'options', 'selected', 'required'],
  template: `
    <label>{{ label }}
      <select [name]="name" [required]="required">
        @if (!required || !selected) {
          <option value="" [selected]="!selected">{{ required ? 'Chọn ' + label.toLowerCase() : 'Tất cả' }}</option>
        }
        @for (option of options; track option.id) {
          <option [value]="option.id" [selected]="option.id === selected">{{ option.name }}</option>
        }
      </select>
    </label>
  `
})
export class CatalogueSelect {
  name = '';
  label = '';
  options: NamedOption[] = [];
  selected = '';
  required = false;
}

@Component({
  selector: 'ih-question-tags',
  inputs: ['options', 'selected'],
  template: `
    @if (options.length) {
      <details>
        <summary>Thẻ @if (selected.length) { · {{ selected.length }} đã chọn }</summary>
        <div class="tag-choices">
          @for (candidate of options; track candidate.id) {
            <label class="check-label">
              <input type="checkbox" name="tagIds" [value]="candidate.id" [checked]="selected.includes(candidate.id)">
              {{ candidate.name }}
            </label>
          }
        </div>
      </details>
    }
  `
})
export class QuestionTags {
  options: NamedOption[] = [];
  selected: string[] = [];
}

@Component({
  imports: [RouterLink, DatePipe, CatalogueSelect, QuestionTags],
  template: `
    <header class="page-heading">
      <div><h1>{{ submitted ? 'Câu hỏi đã gửi' : 'Ngân hàng câu hỏi' }}</h1>
        <p>{{ submitted ? 'Theo dõi kết quả duyệt và gửi lại câu hỏi cần chỉnh sửa.' : 'Tìm câu hỏi theo chủ đề, độ khó và nội dung cần luyện.' }}</p>
      </div>
      <div class="actions">
        @if (!submitted) { <a class="button secondary" routerLink="/questions/overview">Công cụ câu hỏi</a> }
        <a class="button primary" routerLink="/questions/create">Tạo câu hỏi</a>
      </div>
    </header>
    <div class="stack">
      @if (!submitted) {
        <form class="card stack" (submit)="search($event)">
          <h2>Bộ lọc</h2>
          @if (catalogueError()) {
            <p class="notice danger" role="alert">{{ catalogueError() }}</p>
            <div><button class="button secondary" type="button" (click)="loadOptions()">Tải lại danh mục</button></div>
          }
          <div class="question-filters">
            <label>Từ khoá <input name="keyword" type="search"></label>
            <ih-catalogue-select name="topicId" label="Chủ đề" [options]="catalogues().topics" />
            <ih-catalogue-select name="difficultyId" label="Độ khó" [options]="catalogues().difficulties" />
            <ih-catalogue-select name="type" label="Loại câu hỏi" [options]="kinds" />
          </div>
          <ih-question-tags [options]="catalogues().tags" />
          <div class="form-actions">
            <button class="button secondary" type="reset" [disabled]="loading()" (click)="clear()">Đặt lại</button>
            <button class="button primary" type="submit" [disabled]="loading()">Tìm câu hỏi</button>
          </div>
        </form>
      }
      @if (loading()) {
        <p class="notice" role="status">Đang tải câu hỏi…</p>
      } @else if (error()) {
        <p class="notice danger" role="alert">{{ error() }}</p>
        <div><button class="button secondary" type="button" (click)="load(page)">Thử lại</button></div>
      } @else if (result()?.content?.length) {
        <p class="muted" role="status">{{ result()?.totalElements }} câu hỏi</p>
        @for (question of result()?.content; track question.id) {
          <article class="card stack">
            <div class="spread">
              <div class="actions">
                <span class="badge">{{ kindLabel(question.questionType) }}</span>
                <span class="badge">{{ optionLabel(catalogues().topics, question.topicId) }}</span>
                <span class="badge">{{ optionLabel(catalogues().difficulties, question.difficultyId) }}</span>
                @if (submitted) { <span class="badge" [attr.data-status]="question.status">{{ statuses[question.status] || 'Đang cập nhật' }}</span> }
              </div>
              @if (submitted) { <span class="muted">{{ question.createdAt | date:'dd/MM/yyyy' }}</span> }
            </div>
            <h2 class="question-preview"><a [routerLink]="['/questions', question.id]">{{ question.questionText }}</a></h2>
            @if (question.tags?.length) {
              <div class="actions">@for (tag of question.tags; track tag.id) { <span class="muted">{{ tag.name }}</span> }</div>
            }
            @if (submitted && question.status === 'REJECTED') {
              @if (question.rejectionReason) { <p class="notice danger">{{ question.rejectionReason }}</p> }
              <div><a class="button secondary" [routerLink]="['/questions', question.id, 'edit']">Chỉnh sửa và gửi lại</a></div>
            }
          </article>
        }
        @if ((result()?.totalPages ?? 0) > 1) {
          <div class="pagination">
            <button class="button secondary" type="button" [disabled]="page === 0" (click)="load(page - 1)">Trang trước</button>
            <span>Trang {{ page + 1 }} / {{ result()?.totalPages }}</span>
            <button class="button secondary" type="button" [disabled]="page + 1 >= (result()?.totalPages ?? 0)" (click)="load(page + 1)">Trang sau</button>
          </div>
        }
      } @else {
        <div class="card empty-state">
          <span class="material-icons feature-icon" aria-hidden="true">quiz</span>
          <h2>{{ submitted ? 'Chưa gửi câu hỏi' : 'Không tìm thấy câu hỏi' }}</h2>
          <p>{{ submitted ? 'Bạn có thể đóng góp một câu hỏi mới để chờ duyệt.' : 'Thử đổi từ khoá hoặc đặt lại bộ lọc.' }}</p>
        </div>
      }
    </div>
  `
})
export class QuestionList implements OnInit {
  private readonly api = inject(Api);
  readonly submitted = inject(ActivatedRoute).snapshot.data['submitted'] === true;
  readonly result = signal<QuestionPage | null>(null);
  readonly catalogues = signal<QuestionCatalogues>(emptyCatalogues);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly catalogueError = signal('');
  readonly kinds = questionKinds;
  readonly statuses = questionStatuses;
  readonly kindLabel = questionKind;
  readonly optionLabel = optionName;
  private filters: Record<string, string | string[]> = {};
  page = 0;

  ngOnInit(): void { void this.load(); void this.loadOptions(); }

  async loadOptions(): Promise<void> {
    this.catalogueError.set('');
    try {
      this.catalogues.set(await loadCatalogues(this.api));
    } catch (error) {
      this.catalogueError.set(errorMessage(error));
    }
  }

  search(event: Event): void {
    event.preventDefault();
    const form = new FormData(event.currentTarget as HTMLFormElement);
    this.filters = {};
    for (const key of ['keyword', 'topicId', 'difficultyId', 'type']) {
      const value = String(form.get(key) ?? '').trim();
      if (value) this.filters[key] = value;
    }
    const tags = form.getAll('tagIds').map(String);
    if (tags.length) this.filters['tagIds'] = tags;
    void this.load(0);
  }

  clear(): void { this.filters = {}; void this.load(0); }

  async load(page = 0): Promise<void> {
    this.loading.set(true);
    this.error.set('');
    this.page = page;
    try {
      this.result.set(await this.api.request<QuestionPage>('GET', this.submitted ? '/questions/submitted' : '/questions/search', {
        query: { ...this.filters, page, size: 20 }
      }));
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }
}

async function rubricFor(api: Api, id: string): Promise<Rubric | null> {
  try {
    return await api.request<Rubric>('GET', questionPath(id) + '/rubric');
  } catch (error) {
    if (error instanceof HttpErrorResponse && error.status === 404) return null;
    throw error;
  }
}

function canResubmit(api: Api, item: Question): boolean {
  return item.status === 'REJECTED' && String(item.submittedById) === String(api.session()?.account_id);
}

@Component({
  imports: [RouterLink],
  template: `
    <div class="reading-width">
      <a class="back-link" [routerLink]="back()">← {{ staff ? 'Về kiểm duyệt câu hỏi' : 'Về danh sách câu hỏi' }}</a>
      <header class="page-heading">
        <h1>Chi tiết câu hỏi</h1>
        @if (question() && canEdit()) {
          <div class="actions">
            @if (staff) {
              <button class="button secondary danger-action" type="button" [disabled]="removing()" (click)="deleteDialog.showModal()">Xoá câu hỏi</button>
            }
            <a class="button primary" [routerLink]="['/questions', id, 'edit']">{{ staff ? 'Sửa câu hỏi' : 'Chỉnh sửa và gửi lại' }}</a>
          </div>
        }
      </header>
      <div class="stack">
        @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
        @let item = question();
        @if (loading()) {
          <p class="notice" role="status">Đang tải câu hỏi…</p>
        } @else if (item) {
          <article class="card stack">
            <div class="actions">
              <span class="badge">{{ kindLabel(item.questionType) }}</span>
              <span class="badge">{{ optionLabel(catalogues().topics, item.topicId) }}</span>
              <span class="badge">{{ optionLabel(catalogues().difficulties, item.difficultyId) }}</span>
              <span class="badge" [attr.data-status]="item.status">{{ statuses[item.status] || 'Đang cập nhật' }}</span>
            </div>
            <h2 class="pre-line">{{ item.questionText }}</h2>
            @if (item.rejectionReason) { <p class="notice danger">Lý do từ chối: {{ item.rejectionReason }}</p> }
            @if (item.tags?.length) {
              <div class="actions">@for (tag of item.tags; track tag.id) { <span class="badge">{{ tag.name }}</span> }</div>
            }
          </article>
          <section class="card stack">
            <h2>Lời giải và tiêu chí chấm</h2>
            @let guide = rubric();
            @if (rubricError()) {
              <p class="notice danger" role="alert">{{ rubricError() }}</p>
              <div><button class="button secondary" type="button" (click)="loadRubric()">Thử lại</button></div>
            } @else if (guide) {
              @if (guide.exampleAnswer) {
                <details><summary>Câu trả lời tham khảo</summary><p class="pre-line">{{ guide.exampleAnswer }}</p></details>
              }
              <p class="pre-line">{{ guide.criteria }}</p>
              @if (guide.maxScore != null) { <p class="muted">Điểm tối đa {{ guide.maxScore }}</p> }
              @for (block of rubricLists(guide); track block.label) {
                @if (block.items?.length) {
                  <h3>{{ block.label }}</h3>
                  <ul class="compact-list">@for (entry of block.items; track $index) { <li>{{ entry }}</li> }</ul>
                }
              }
            } @else { <p class="muted">{{ rubricLoading() ? 'Đang tải tiêu chí…' : 'Chưa có lời giải hoặc tiêu chí.' }}</p> }
          </section>
        } @else {
          <div><button class="button secondary" type="button" (click)="load()">Thử lại</button></div>
        }
      </div>
      <dialog #deleteDialog aria-labelledby="delete-question-title">
        <form method="dialog" class="stack">
          <h2 id="delete-question-title">Xoá câu hỏi?</h2>
          <p>Câu hỏi và tiêu chí chấm sẽ bị gỡ khỏi ngân hàng.</p>
          <div class="form-actions">
            <button class="button secondary" autofocus>Huỷ</button>
            <button class="button danger-button" (click)="remove()">Xoá câu hỏi</button>
          </div>
        </form>
      </dialog>
    </div>
  `
})
export class QuestionDetail implements OnInit {
  private readonly api = inject(Api);
  private readonly router = inject(Router);
  readonly id = inject(ActivatedRoute).snapshot.paramMap.get('id')!;
  readonly staff = this.api.isAdmin();
  readonly question = signal<Question | null>(null);
  readonly rubric = signal<Rubric | null>(null);
  readonly rubricLoading = signal(true);
  readonly rubricError = signal('');
  readonly catalogues = signal<QuestionCatalogues>(emptyCatalogues);
  readonly loading = signal(true);
  readonly removing = signal(false);
  readonly error = signal('');
  readonly statuses = questionStatuses;
  readonly kindLabel = questionKind;
  readonly optionLabel = optionName;

  ngOnInit(): void {
    void this.load();
    void loadCatalogues(this.api).then(data => this.catalogues.set(data)).catch(() => undefined);
  }

  back(): string {
    if (this.staff) return '/admin/questions';
    const item = this.question();
    return item && String(item.submittedById) === String(this.api.session()?.account_id)
      ? '/questions/submitted' : '/questions';
  }

  canEdit(): boolean {
    const item = this.question();
    return this.staff || !!item && canResubmit(this.api, item);
  }

  rubricLists(rubric: Rubric) {
    return [
      { label: 'Từ khoá', items: rubric.keywords },
      { label: 'Gợi ý', items: rubric.hints },
      { label: 'Lỗi thường gặp', items: rubric.commonMistakes }
    ];
  }

  async load(): Promise<void> {
    this.loading.set(true);
    this.error.set('');
    try {
      const path = this.staff ? '/admin' + questionPath(this.id) : questionPath(this.id);
      this.question.set(await this.api.request<Question>('GET', path));
      void this.loadRubric();
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }

  async loadRubric(): Promise<void> {
    this.rubricError.set('');
    this.rubricLoading.set(true);
    try {
      this.rubric.set(await rubricFor(this.api, this.id));
    } catch (error) {
      this.rubricError.set(errorMessage(error));
    } finally {
      this.rubricLoading.set(false);
    }
  }

  async remove(): Promise<void> {
    if (!this.staff || this.removing()) return;
    this.removing.set(true);
    this.error.set('');
    try {
      await this.api.request('DELETE', questionPath(this.id));
      await this.router.navigateByUrl(this.back());
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.removing.set(false);
    }
  }
}

@Component({
  imports: [RouterLink, CatalogueSelect, QuestionTags],
  template: `
    <div class="focused">
      <a class="back-link" [routerLink]="back">← Quay lại</a>
      <header class="page-heading"><h1>{{ id ? staff ? 'Sửa câu hỏi' : 'Gửi lại câu hỏi' : 'Tạo câu hỏi' }}</h1></header>
      @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
      @if (loading()) {
        <p class="notice" role="status">Đang tải dữ liệu câu hỏi…</p>
      } @else if (ready()) {
        @let item = question();
        @let guide = rubric();
        <form class="stack" (submit)="save($event)">
          <section class="card stack">
            <h2>Nội dung câu hỏi</h2>
            @if (item?.rejectionReason) { <p class="notice danger">Lý do từ chối: {{ item?.rejectionReason }}</p> }
            <label>Câu hỏi
              <textarea name="questionText" maxlength="5000" rows="7" [value]="item?.questionText ?? ''" required></textarea>
            </label>
          </section>
          <section class="card stack">
            <h2>Phân loại</h2>
            <div class="form-columns">
              <ih-catalogue-select name="topicId" label="Chủ đề" [options]="catalogues().topics" [selected]="item?.topicId ?? ''" [required]="true" />
              <ih-catalogue-select name="difficultyId" label="Độ khó" [options]="catalogues().difficulties" [selected]="item?.difficultyId ?? ''" [required]="true" />
              <ih-catalogue-select name="questionType" label="Loại câu hỏi" [options]="kinds" [selected]="item?.questionType?.toLowerCase() ?? ''" [required]="true" />
            </div>
            <ih-question-tags [options]="catalogues().tags" [selected]="tags(item)" />
          </section>
          @if (staff || !id) {
            <section class="card stack">
              <div class="spread">
                <h2>Lời giải và tiêu chí chấm</h2>
                <label class="check-label">
                  <input type="checkbox" [checked]="rubricEnabled()" [disabled]="!!guide"
                         (change)="rubricEnabled.set($any($event.target).checked)">
                  Thêm tiêu chí
                </label>
              </div>
              @if (rubricEnabled()) {
                <label>Tiêu chí <textarea name="criteria" rows="4" maxlength="5000" [value]="guide?.criteria ?? ''" required></textarea></label>
                <label>Câu trả lời tham khảo
                  <textarea name="exampleAnswer" rows="4" maxlength="10000" [value]="guide?.exampleAnswer ?? ''"></textarea>
                </label>
                <label>Điểm tối đa <input name="maxScore" type="number" min="1" max="100" [value]="guide?.maxScore ?? 10"></label>
                @for (field of rubricFields; track field.key) {
                  <label>{{ field.label }} (mỗi dòng một mục)
                    <textarea [name]="field.key" rows="2" [value]="guide?.[field.key]?.join(newline) ?? ''"></textarea>
                  </label>
                }
              }
            </section>
          }
          <div class="form-actions">
            <a class="button secondary" [routerLink]="back">Huỷ</a>
            <button class="button primary" type="submit" [disabled]="saving()">
              {{ saving() ? 'Đang lưu…' : id && staff ? 'Lưu thay đổi' : 'Gửi duyệt' }}
            </button>
          </div>
        </form>
      } @else {
        <button class="button secondary" type="button" (click)="load()">Tải lại</button>
      }
    </div>
  `
})
export class QuestionEditor implements OnInit {
  private readonly api = inject(Api);
  private readonly router = inject(Router);
  readonly id = inject(ActivatedRoute).snapshot.paramMap.get('id');
  readonly staff = this.api.isAdmin();
  readonly back = this.id ? ['/questions', this.id] : this.staff ? ['/admin/questions'] : ['/questions'];
  readonly catalogues = signal<QuestionCatalogues>(emptyCatalogues);
  readonly question = signal<Question | null>(null);
  readonly rubric = signal<Rubric | null>(null);
  readonly rubricEnabled = signal(false);
  readonly loading = signal(true);
  readonly ready = signal(false);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly kinds = questionKinds;
  readonly newline = '\n';
  readonly rubricFields = [
    { key: 'keywords', label: 'Từ khoá' },
    { key: 'hints', label: 'Gợi ý' },
    { key: 'commonMistakes', label: 'Lỗi thường gặp' }
  ] as const;

  ngOnInit(): void { void this.load(); }

  tags(question: Question | null): string[] { return question?.tags?.map(tag => tag.id) ?? []; }

  async load(): Promise<void> {
    this.loading.set(true);
    this.ready.set(false);
    this.error.set('');
    try {
      const [catalogues, question] = await Promise.all([
        loadCatalogues(this.api),
        this.id ? this.api.request<Question>('GET', (this.staff ? '/admin' : '') + questionPath(this.id)) : Promise.resolve(null)
      ]);
      if (question && !this.staff && !canResubmit(this.api, question)) {
        throw new Error('Bạn chỉ có thể chỉnh sửa để gửi lại câu hỏi của mình đã bị từ chối.');
      }
      this.catalogues.set(catalogues);
      this.question.set(question);
      if (this.id && this.staff) {
        this.rubric.set(await rubricFor(this.api, this.id));
        this.rubricEnabled.set(!!this.rubric());
      }
      this.ready.set(true);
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
    const value = (key: string) => String(form.get(key) ?? '').trim();
    const request = {
      topicId: value('topicId'), difficultyId: value('difficultyId'),
      questionType: value('questionType'), questionText: value('questionText'),
      tagIds: form.getAll('tagIds').map(String)
    };
    this.error.set('');
    this.saving.set(true);
    try {
      if (!request.questionText) throw new Error('Nhập nội dung câu hỏi.');
      if (request.tagIds.length > 20) throw new Error('Chọn tối đa 20 thẻ.');
      const rubric = this.rubricEnabled() ? this.readRubric(value) : undefined;
      if (!this.id) {
        await this.api.request<Question>('POST', '/questions', { body: { ...request, rubric } });
        await this.router.navigateByUrl(this.staff ? '/admin/questions' : '/questions/submitted');
      } else if (this.staff) {
        await this.api.request('PUT', questionPath(this.id), { body: request });
        if (rubric) await this.api.request(this.rubric() ? 'PUT' : 'POST', questionPath(this.id) + '/rubric', { body: rubric });
        await this.router.navigate(['/questions', this.id]);
      } else {
        await this.api.request('PATCH', questionPath(this.id) + '/moderation-status', { body: request });
        await this.router.navigateByUrl('/questions/submitted');
      }
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.saving.set(false);
    }
  }

  private readRubric(value: (key: string) => string): Rubric {
    const criteria = value('criteria');
    if (!criteria) throw new Error('Nhập tiêu chí chấm.');
    const result: Rubric = { criteria, exampleAnswer: value('exampleAnswer'), maxScore: Number(value('maxScore') || '10') };
    for (const field of this.rubricFields) {
      const lines = value(field.key).split(/\r?\n/).map(line => line.trim()).filter(Boolean);
      if (lines.length > 50 || lines.some(line => line.length > (field.key === 'keywords' ? 200 : 500))) {
        throw new Error(field.label + ' vượt quá số lượng hoặc độ dài cho phép.');
      }
      result[field.key] = lines;
    }
    return result;
  }
}
