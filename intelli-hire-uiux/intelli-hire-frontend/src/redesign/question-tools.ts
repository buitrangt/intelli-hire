import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Api, errorMessage } from './api';
import { emptyCatalogues, loadCatalogues, optionName, Question, QuestionCatalogues, questionKind, questionKinds } from './question-contracts';
import { CatalogueSelect, QuestionTags } from './question-pages';

@Component({
  imports: [RouterLink],
  template: `
    <a class="back-link" routerLink="/questions">← Về ngân hàng câu hỏi</a>
    <header class="page-heading">
      <div><h1>Công cụ câu hỏi</h1><p>Chuẩn bị bộ câu hỏi hoặc tìm tài liệu theo chủ đề.</p></div>
      <a class="button primary" routerLink="/questions/create">Tạo câu hỏi</a>
    </header>
    <div class="resume-grid">
      @for (item of tools; track item.url) {
        <article class="card resume-card">
          <span class="material-icons feature-icon" aria-hidden="true">{{ item.icon }}</span>
          <h2><a [routerLink]="item.url">{{ item.label }}</a></h2>
          <p class="muted">{{ item.description }}</p>
        </article>
      }
    </div>
  `
})
export class QuestionTools {
  private readonly api = inject(Api);
  readonly tools = [
    { url: '/questions/random-lab', icon: 'shuffle', label: 'Tạo bộ ngẫu nhiên', description: 'Lấy câu hỏi theo bộ lọc để tự luyện.' },
    { url: '/questions/articles', icon: 'menu_book', label: 'Bài học', description: 'Tài liệu tham khảo theo chủ đề và độ khó.' },
    { url: '/questions/topics', icon: 'account_tree', label: 'Chủ đề', description: 'Duyệt cây chủ đề câu hỏi.' },
    { url: '/questions/difficulties', icon: 'signal_cellular_alt', label: 'Độ khó', description: 'Xem các mức độ khó của câu hỏi.' },
    { url: '/questions/tags', icon: 'label', label: 'Thẻ', description: 'Xem các nhóm nhãn dùng để lọc câu hỏi.' },
    ...(this.api.isAdmin() ? [{ url: '/questions/bulk-import', icon: 'upload_file', label: 'Nhập hàng loạt', description: 'Gửi nhiều câu hỏi bằng một danh sách JSON.' }] : [])
  ];
}

type RandomQuestion = Pick<Question, 'id' | 'questionText' | 'questionType' | 'topicId' | 'difficultyId'>;

@Component({
  imports: [RouterLink, CatalogueSelect, QuestionTags],
  template: `
    <div class="reading-width stack">
      <div><a class="back-link" routerLink="/questions/overview">← Về công cụ câu hỏi</a></div>
      <header class="page-heading"><div><h1>Tạo bộ câu hỏi ngẫu nhiên</h1><p>Chọn điều kiện và số lượng câu cho lượt luyện tiếp theo.</p></div></header>
      <form class="card stack" (submit)="generate($event)">
        <div class="form-columns">
          <label>Số câu hỏi <input name="count" type="number" min="1" max="50" value="5" required></label>
          <ih-catalogue-select name="topic_id" label="Chủ đề" [options]="catalogues().topics" />
          <ih-catalogue-select name="difficulty_id" label="Độ khó" [options]="catalogues().difficulties" />
          <ih-catalogue-select name="type" label="Loại câu hỏi" [options]="kinds" />
        </div>
        <ih-question-tags [options]="catalogues().tags" />
        @if (items()?.length) {
          <label class="check-label"><input type="checkbox" name="exclude" checked> Loại trừ các câu vừa lấy</label>
        }
        <div class="form-actions"><button class="button primary" type="submit" [disabled]="busy()">
          {{ busy() ? 'Đang lấy câu hỏi…' : 'Tạo bộ câu hỏi' }}
        </button></div>
      </form>
      @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
      @if (items(); as questions) {
        <h2>{{ questions.length }} câu hỏi</h2>
        @for (question of questions; track question.id) {
          <article class="card stack">
            <div class="actions">
              <span class="badge">{{ kindLabel(question.questionType) }}</span>
              <span class="badge">{{ optionLabel(catalogues().topics, question.topicId) }}</span>
              <span class="badge">{{ optionLabel(catalogues().difficulties, question.difficultyId) }}</span>
            </div>
            <h3 class="pre-line">{{ question.questionText }}</h3>
            <a [routerLink]="['/questions', question.id]">Xem chi tiết</a>
          </article>
        } @empty { <p class="notice" role="status">Không tìm thấy câu hỏi phù hợp với bộ lọc.</p> }
      }
    </div>
  `
})
export class RandomQuestions implements OnInit {
  private readonly api = inject(Api);
  readonly catalogues = signal<QuestionCatalogues>(emptyCatalogues);
  readonly items = signal<RandomQuestion[] | null>(null);
  readonly error = signal('');
  readonly busy = signal(false);
  readonly kinds = questionKinds;
  readonly kindLabel = questionKind;
  readonly optionLabel = optionName;

  ngOnInit(): void {
    void loadCatalogues(this.api).then(data => this.catalogues.set(data))
      .catch(error => this.error.set(errorMessage(error)));
  }

  async generate(event: Event): Promise<void> {
    event.preventDefault();
    if (this.busy()) return;
    const form = new FormData(event.currentTarget as HTMLFormElement);
    const query: Record<string, string | string[]> = { count: String(form.get('count') ?? '5') };
    for (const name of ['topic_id', 'difficulty_id', 'type']) {
      if (form.get(name)) query[name] = String(form.get(name));
    }
    const tags = form.getAll('tagIds').map(String);
    const previous = this.items();
    if (tags.length) query['tags'] = tags;
    if (form.has('exclude') && previous?.length) query['excludeIds'] = previous.map(item => item.id);
    this.error.set('');
    this.busy.set(true);
    try {
      this.items.set(await this.api.request<RandomQuestion[]>('GET', '/questions/random', { query }));
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }
}

@Component({
  imports: [RouterLink],
  template: `
    <div class="reading-width stack">
      <div><a class="back-link" routerLink="/questions/overview">← Về công cụ câu hỏi</a></div>
      <header class="page-heading"><div><h1>Nhập câu hỏi hàng loạt</h1><p>Nhập từ 1 đến 100 câu hỏi. API xử lý cả danh sách trong cùng một lượt.</p></div></header>
      <form class="card stack" (submit)="submit($event)">
        <label>Danh sách câu hỏi dạng JSON
          <textarea name="source" #editor rows="16" spellcheck="false" class="code-field" required></textarea>
        </label>
        @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
        @if (done() !== null) { <p class="notice success" role="status">Đã nhập {{ done() }} câu hỏi vào hàng chờ duyệt.</p> }
        <div class="spread">
          <button class="button secondary" type="button" [disabled]="busy()" (click)="sample(editor)">Điền cấu trúc mẫu</button>
          <button class="button primary" type="submit" [disabled]="busy()">{{ busy() ? 'Đang nhập…' : 'Nhập câu hỏi' }}</button>
        </div>
      </form>
    </div>
  `
})
export class BulkQuestions {
  private readonly api = inject(Api);
  readonly error = signal('');
  readonly done = signal<number | null>(null);
  readonly busy = signal(false);

  async sample(editor: HTMLTextAreaElement): Promise<void> {
    if (editor.value.trim() || this.busy()) return;
    this.error.set('');
    try {
      const { topics, difficulties } = await loadCatalogues(this.api);
      if (!topics.length || !difficulties.length) throw new Error('Cần có ít nhất một chủ đề và một mức độ khó.');
      if (!editor.value.trim()) editor.value = JSON.stringify([{
        topicId: topics[0].id, difficultyId: difficulties[0].id,
        questionType: 'technical', questionText: '', tagIds: []
      }], null, 2);
    } catch (error) {
      this.error.set(errorMessage(error));
    }
  }

  async submit(event: Event): Promise<void> {
    event.preventDefault();
    if (this.busy()) return;
    const source = String(new FormData(event.currentTarget as HTMLFormElement).get('source') ?? '').trim();
    this.error.set('');
    this.done.set(null);
    this.busy.set(true);
    try {
      let questions: unknown;
      try { questions = JSON.parse(source); } catch { throw new Error('Chưa đọc được JSON. Kiểm tra cấu trúc danh sách.'); }
      if (!Array.isArray(questions) || questions.length < 1 || questions.length > 100) {
        throw new Error('Nhập mảng JSON gồm 1 đến 100 câu hỏi.');
      }
      for (const [index, question] of questions.entries()) {
        if (!question || typeof question !== 'object' || !['topicId', 'difficultyId', 'questionType', 'questionText']
            .every(key => typeof question[key] === 'string' && question[key].trim())) {
          throw new Error('Câu ' + (index + 1) + ' thiếu chủ đề, độ khó, loại hoặc nội dung.');
        }
      }
      const result = await this.api.request<Question[]>('POST', '/questions/bulk', { body: { questions } });
      this.done.set(result.length);
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }
}
