import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, input, OnChanges, signal } from '@angular/core';
import { Api, errorMessage } from './api';

type Value = string | number | boolean | null;
type Entry = Record<string, Value>;
type Choice = { value: string; label: string };
interface Field {
  key: string;
  label: string;
  type?: 'text' | 'email' | 'tel' | 'url' | 'number' | 'date' | 'checkbox' | 'select';
  required?: boolean;
  choices?: Choice[];
  maxlength?: number;
  min?: number;
  max?: number;
  step?: number;
}
interface Section {
  label: string;
  addLabel: string;
  primary: string;
  single?: boolean;
  fields: Field[];
}

const list = (entries: Record<string, string>) => Object.entries(entries).map(([value, label]) => ({ value, label }));
const experienceTypes = list({ WORK: 'Việc làm', INTERNSHIP: 'Thực tập', PERSONAL_PROJECT: 'Dự án cá nhân' });
const skillTypes = list({ TECHNICAL: 'Kỹ thuật', TOOL: 'Công cụ', SOFT: 'Kỹ năng mềm' });
const proficiencies = list({ BEGINNER: 'Cơ bản', INTERMEDIATE: 'Trung cấp', ADVANCED: 'Nâng cao', EXPERT: 'Chuyên gia' });

const sections: Record<string, Section> = {
  contact: {
    label: 'Liên hệ', addLabel: 'Thêm thông tin liên hệ', primary: 'fullName', single: true,
    fields: [
      { key: 'fullName', label: 'Họ và tên', maxlength: 255 },
      { key: 'email', label: 'Email', type: 'email', maxlength: 255 },
      { key: 'phone', label: 'Điện thoại', type: 'tel', maxlength: 30 },
      { key: 'location', label: 'Địa chỉ', maxlength: 255 },
      { key: 'linkedinUrl', label: 'URL LinkedIn', type: 'url', maxlength: 500 }
    ]
  },
  experiences: {
    label: 'Kinh nghiệm', addLabel: 'Thêm kinh nghiệm', primary: 'title',
    fields: [
      { key: 'title', label: 'Vị trí', required: true, maxlength: 255 },
      { key: 'company', label: 'Công ty hoặc tổ chức', required: true, maxlength: 255 },
      { key: 'type', label: 'Loại kinh nghiệm', type: 'select', choices: experienceTypes, required: true },
      { key: 'startDate', label: 'Ngày bắt đầu', type: 'date' },
      { key: 'endDate', label: 'Ngày kết thúc', type: 'date' },
      { key: 'current', label: 'Đang làm tại đây', type: 'checkbox' }
    ]
  },
  educations: {
    label: 'Học vấn', addLabel: 'Thêm học vấn', primary: 'school',
    fields: [
      { key: 'school', label: 'Trường', required: true, maxlength: 255 },
      { key: 'degree', label: 'Bằng cấp', maxlength: 255 },
      { key: 'field', label: 'Chuyên ngành', maxlength: 255 },
      { key: 'startYear', label: 'Năm bắt đầu', type: 'number', min: 1950, max: 2100 },
      { key: 'endYear', label: 'Năm kết thúc', type: 'number', min: 1950, max: 2100 }
    ]
  },
  skills: {
    label: 'Kỹ năng', addLabel: 'Thêm kỹ năng', primary: 'skillName',
    fields: [
      { key: 'skillName', label: 'Tên kỹ năng', required: true, maxlength: 100 },
      { key: 'skillType', label: 'Nhóm kỹ năng', type: 'select', choices: skillTypes },
      { key: 'proficiencyLevel', label: 'Mức độ thành thạo', type: 'select', choices: proficiencies },
      { key: 'yearsExperience', label: 'Số năm kinh nghiệm', type: 'number', min: 0, max: 50, step: .1 },
      { key: 'primary', label: 'Kỹ năng chính', type: 'checkbox' }
    ]
  }
};

type SectionName = 'contact' | 'experiences' | 'educations' | 'skills';
interface SkillOption { id: string; name: string }

@Component({
  selector: 'ih-resume-section',
  template: `
    @let config = section();
    <section class="card stack" [attr.aria-labelledby]="kind() + '-heading'">
      <div class="spread">
        <h2 [id]="kind() + '-heading'">{{ config.label }}</h2>
        @if (!loading() && !loadFailed() && !draft() && (!config.single || !entries().length)) {
          <button class="button secondary" type="button" (click)="open({})">{{ config.addLabel }}</button>
        }
      </div>
      @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
      @if (notice()) { <p class="notice success" role="status">{{ notice() }}</p> }
      @if (loading()) {
        <p class="muted" role="status">Đang tải {{ config.label.toLowerCase() }}…</p>
      } @else if (loadFailed()) {
        <div><button class="button secondary" type="button" (click)="load()">Thử lại</button></div>
      } @else {
        @for (entry of entries(); track entry['id']) {
          <article class="cv-entry">
            <div class="spread">
              <h3>{{ entry[config.primary] || config.label }}</h3>
              <div class="actions">
                <button class="button secondary" type="button" [disabled]="saving()"
                        [attr.aria-label]="'Sửa ' + (entry[config.primary] || config.label)" (click)="open(entry)">Sửa</button>
                @if (!config.single) {
                  <button class="button secondary danger-action" type="button" [disabled]="saving()"
                          [attr.aria-label]="'Xoá ' + entry[config.primary]" (click)="pending.set(entry); deletion.showModal()">Xoá</button>
                }
              </div>
            </div>
            <dl class="definition-list">
              @for (field of config.fields; track field.key) {
                @if (field.key !== config.primary && hasValue(entry[field.key])) {
                  <div><dt>{{ field.label }}</dt><dd>{{ display(field, entry[field.key]) }}</dd></div>
                }
              }
            </dl>
          </article>
        } @empty {
          @if (!draft()) { <p class="muted">Chưa có thông tin {{ config.label.toLowerCase() }}.</p> }
        }
        @if (draft(); as edit) {
          <form class="cv-entry stack" (submit)="save($event)">
            <h3>{{ edit['id'] ? 'Chỉnh sửa' : config.addLabel }}</h3>
            <div class="form-columns">
              @for (field of config.fields; track field.key) {
                @switch (field.type) {
                  @case ('select') {
                    <label>{{ field.label }}
                      <select [name]="field.key" [value]="edit[field.key] ?? ''" [required]="!!field.required">
                        @if (!field.required) { <option value="">Chọn {{ field.label.toLowerCase() }}</option> }
                        @for (choice of field.choices; track choice.value) { <option [value]="choice.value">{{ choice.label }}</option> }
                      </select>
                    </label>
                  }
                  @case ('checkbox') {
                    <label class="check-label">
                      <input type="checkbox" [name]="field.key" [checked]="!!edit[field.key]" (change)="toggle(field, $event)">
                      {{ field.label }}
                    </label>
                  }
                  @default {
                    <label>{{ field.label }}
                      <input [type]="field.type ?? 'text'" [name]="field.key" [value]="edit[field.key] ?? ''"
                        [disabled]="field.key === 'endDate' && current()" [required]="!!field.required"
                        [attr.maxlength]="field.maxlength ?? null" [attr.min]="field.min ?? null" [attr.max]="field.max ?? null"
                        [attr.step]="field.step ?? null" [attr.list]="field.key === 'skillName' ? 'resume-skill-options' : null"
                        (input)="field.key === 'skillName' && suggest($event)">
                    </label>
                  }
                }
              }
              @if (kind() === 'skills') {
                <datalist id="resume-skill-options">
                  @for (skill of suggestions(); track skill.id) { <option [value]="skill.name"></option> }
                </datalist>
              }
            </div>
            <div class="form-actions">
              <button class="button secondary" type="button" [disabled]="saving()" (click)="draft.set(null)">Huỷ</button>
              <button class="button primary" type="submit" [disabled]="saving()">{{ saving() ? 'Đang lưu…' : 'Lưu thay đổi' }}</button>
            </div>
          </form>
        }
      }
    </section>
    <dialog #deletion [attr.aria-labelledby]="kind() + '-delete-title'">
      <form method="dialog" class="stack">
        <h2 [id]="kind() + '-delete-title'">Xoá mục {{ config.label.toLowerCase() }}?</h2>
        <p>“{{ pending()?.[config.primary] }}” sẽ bị gỡ khỏi CV.</p>
        <div class="form-actions">
          <button class="button secondary" autofocus>Huỷ</button>
          <button class="button danger-button" (click)="remove()">Xoá mục</button>
        </div>
      </form>
    </dialog>
  `
})
export class ResumeSection implements OnChanges {
  readonly resumeId = input.required<string>();
  readonly kind = input.required<SectionName>();
  readonly revision = input(0);
  private readonly api = inject(Api);
  private readonly matches = new Map<string, SkillOption>();
  private searchIndex = 0;
  readonly section = computed(() => sections[this.kind()]);
  readonly entries = signal<Entry[]>([]);
  readonly loading = signal(true);
  readonly loadFailed = signal(false);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly notice = signal('');
  readonly draft = signal<Entry | null>(null);
  readonly pending = signal<Entry | null>(null);
  readonly current = signal(false);
  readonly suggestions = signal<SkillOption[]>([]);

  private get path(): string { return '/resumes/' + encodeURIComponent(this.resumeId()) + '/' + this.kind(); }

  ngOnChanges(): void { if (!this.saving()) void this.load(); }

  open(entry: Entry): void {
    this.notice.set('');
    this.error.set('');
    this.current.set(entry['current'] === true);
    this.draft.set(this.kind() === 'experiences' ? { type: 'WORK', ...entry } : entry);
  }

  toggle(field: Field, event: Event): void {
    if (field.key === 'current') this.current.set((event.target as HTMLInputElement).checked);
  }

  hasValue(value: Value | undefined): boolean { return value !== null && value !== undefined && value !== '' && value !== false; }

  display(field: Field, value: Value): string {
    if (field.type === 'checkbox') return 'Có';
    if (field.type === 'date' && typeof value === 'string') return value.split('-').reverse().join('/');
    return field.choices?.find(choice => choice.value === value)?.label ?? String(value);
  }

  async suggest(event: Event): Promise<void> {
    const term = (event.target as HTMLInputElement).value.trim();
    const index = ++this.searchIndex;
    if (term.length < 2) { this.suggestions.set([]); return; }
    try {
      const results = await this.api.request<SkillOption[]>('GET', '/skills/search', { query: { q: term } });
      if (index !== this.searchIndex) return;
      this.suggestions.set(results);
      for (const skill of results) this.matches.set(skill.name.toLowerCase(), skill);
    } catch {
      if (index === this.searchIndex) this.suggestions.set([]);
    }
  }

  async load(): Promise<void> {
    this.loading.set(true);
    this.loadFailed.set(false);
    this.error.set('');
    try {
      if (this.section().single) {
        const entry = await this.api.request<Entry | null>('GET', this.path);
        this.entries.set(entry ? [entry] : []);
      } else {
        this.entries.set(await this.api.request<Entry[]>('GET', this.path));
      }
    } catch (error) {
      if (this.section().single && error instanceof HttpErrorResponse && error.status === 404) {
        this.entries.set([]);
      } else {
        this.loadFailed.set(true);
        this.error.set(errorMessage(error));
      }
    } finally {
      this.loading.set(false);
    }
  }

  async save(event: Event): Promise<void> {
    event.preventDefault();
    if (this.saving()) return;
    const form = new FormData(event.currentTarget as HTMLFormElement);
    const currentId = this.draft()?.['id'];
    const body: Entry = {};
    try {
      for (const field of this.section().fields) {
        const text = String(form.get(field.key) ?? '').trim();
        if (field.required && !text) throw new Error('Nhập trường ' + field.label.toLowerCase() + '.');
        body[field.key] = field.type === 'checkbox' ? form.has(field.key)
          : field.type === 'number' && text ? Number(text) : text || null;
      }
      if (this.kind() === 'experiences' && body['startDate'] && body['endDate'] &&
          String(body['startDate']) > String(body['endDate'])) throw new Error('Ngày kết thúc phải từ ngày bắt đầu trở đi.');
      if (this.kind() === 'educations' && body['startYear'] && body['endYear'] &&
          Number(body['startYear']) > Number(body['endYear'])) throw new Error('Năm kết thúc phải từ năm bắt đầu trở đi.');
      if (this.kind() === 'skills') {
        const old = this.draft();
        const skillName = String(body['skillName']).toLowerCase();
        const selected = this.matches.get(skillName);
        if (selected) body['skillId'] = selected.id;
        else if (String(old?.['skillName']).toLowerCase() === skillName && old?.['skillId']) body['skillId'] = old['skillId'];
      }
    } catch (error) {
      this.error.set(errorMessage(error));
      return;
    }
    await this.mutate(async () => {
      const single = this.section().single;
      const path = currentId && !single ? this.path + '/' + encodeURIComponent(String(currentId)) : this.path;
      const saved = await this.api.request<Entry>(single || currentId ? 'PUT' : 'POST', path, { body });
      this.entries.update(items => single ? [saved] : currentId
        ? items.map(item => item['id'] === currentId ? saved : item) : [saved, ...items]);
      this.draft.set(null);
    }, 'Đã lưu thay đổi.');
  }

  remove(): void {
    const id = this.pending()?.['id'];
    if (!id) return;
    void this.mutate(async () => {
      await this.api.request('DELETE', this.path + '/' + encodeURIComponent(String(id)));
      this.entries.update(items => items.filter(item => item['id'] !== id));
      if (this.draft()?.['id'] === id) this.draft.set(null);
      this.pending.set(null);
    }, 'Đã xoá mục.');
  }

  private async mutate(operation: () => Promise<void>, success: string): Promise<void> {
    this.saving.set(true);
    this.error.set('');
    this.notice.set('');
    try {
      await operation();
      this.notice.set(success);
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.saving.set(false);
    }
  }
}
