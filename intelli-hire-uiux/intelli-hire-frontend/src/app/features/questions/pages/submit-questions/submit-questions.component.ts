import { Component, EventEmitter, OnInit, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormArray, FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, forkJoin, of } from 'rxjs';
import { DifficultyLevelResponse, QuestionRequest, QuestionType } from '../../../../core/models/question.model';
import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
import { MAX_SUBMISSION_SIZE, QuestionSubmissionService } from '../../services/question-submission.service';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';
import { QUESTION_TYPE_OPTIONS, TopicOption, toTopicOptions } from '../../questions.utils';

const MAX_TEXT = 5000;
const MAX_TOPIC = 150;
/** Topic / difficulty / type of the last question sent, so the next composer starts from them. */
export const LAST_DEFAULTS_KEY = 'ih.question-composer.defaults';

interface RowMeta {
  topicName: string;
  difficultyId: string;
  questionType: QuestionType;
}

/**
 * Composer shown inside "Câu hỏi đã gửi": a list of questions sent in one go. Every question has its own
 * topic (typed; existing topics are suggested, a new name creates the topic), difficulty and type.
 * A new row starts with the topic / difficulty / type of the row above it.
 */
@Component({
  selector: 'app-submit-questions',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, ViLabelPipe],
  templateUrl: './submit-questions.component.html',
  styleUrl: './submit-questions.component.scss'
})
export class SubmitQuestionsComponent implements OnInit {
  /** How many questions were created; the list should refresh. */
  @Output() readonly submitted = new EventEmitter<number>();
  @Output() readonly cancelled = new EventEmitter<void>();

  readonly maxRows = MAX_SUBMISSION_SIZE;
  readonly questionTypes = QUESTION_TYPE_OPTIONS;

  topicOptions: TopicOption[] = [];
  difficulties: DifficultyLevelResponse[] = [];
  saving = false;
  error = '';

  readonly rows: FormArray<FormGroup>;
  /** Wraps the rows so the <form> is Angular-managed (ngSubmit, no native page reload). */
  readonly form: FormGroup;

  constructor(
    private fb: FormBuilder,
    private submissionService: QuestionSubmissionService,
    private taxonomyService: QuestionTaxonomyService
  ) {
    this.rows = this.fb.array<FormGroup>([this.newRow(this.readLastMeta())]);
    this.form = this.fb.group({ rows: this.rows });
  }

  ngOnInit(): void {
    forkJoin({
      topics: this.taxonomyService.getTopics().pipe(catchError(() => of([]))),
      difficulties: this.taxonomyService.getDifficulties().pipe(catchError(() => of([])))
    }).subscribe(result => {
      this.topicOptions = toTopicOptions(result.topics);
      this.difficulties = result.difficulties;
      // A remembered difficulty that no longer exists must be picked again.
      for (const row of this.rows.controls) {
        const id = row.value.difficultyId;
        if (id && !this.difficulties.some(d => d.id === id)) {
          row.patchValue({ difficultyId: '' });
        }
      }
    });
  }

  get canAddRow(): boolean {
    return this.rows.length < this.maxRows;
  }

  /** A new row copies topic / difficulty / type from the last row; each can then be changed. */
  addRow(): void {
    if (this.canAddRow) {
      const last = this.rows.at(this.rows.length - 1)?.value;
      this.rows.push(this.newRow(last ? this.metaOf(last) : {}));
    }
  }

  removeRow(index: number): void {
    const removed = this.metaOf(this.rows.at(index).value);
    this.rows.removeAt(index);
    if (this.rows.length === 0) {
      this.rows.push(this.newRow(removed));
    }
  }

  /** Rows the user actually filled in; a row with no question text is ignored rather than rejected. */
  get filledRows(): FormGroup[] {
    return this.rows.controls.filter(row => row.value.questionText?.trim());
  }

  showError(row: FormGroup, field: string): boolean {
    const control = row.get(field);
    return !!control && control.invalid && control.touched;
  }

  submit(): void {
    this.error = '';
    const filled = this.filledRows;
    if (filled.length === 0 || filled.some(row => row.invalid)) {
      filled.forEach(row => row.markAllAsTouched());
      this.error = filled.length === 0 ? 'Nhập ít nhất một câu hỏi.' : 'Kiểm tra lại các ô được đánh dấu.';
      return;
    }

    this.saving = true;
    this.submissionService.submitMany(filled.map(row => this.toRequest(row))).subscribe({
      next: created => {
        this.saving = false;
        const last = this.metaOf(filled[filled.length - 1].value);
        this.rememberMeta(last);
        this.reset(last);
        this.submitted.emit(created.length);
      },
      error: err => {
        this.saving = false;
        this.error = err?.error?.message ?? 'Gửi thất bại, chưa câu nào được lưu. Vui lòng thử lại.';
      }
    });
  }

  cancel(): void {
    this.reset(this.readLastMeta());
    this.cancelled.emit();
  }

  private reset(meta: Partial<RowMeta>): void {
    this.error = '';
    this.rows.clear();
    this.rows.push(this.newRow(meta));
  }

  private toRequest(row: FormGroup): QuestionRequest {
    const v = row.value;
    return {
      topicName: v.topicName.trim(),
      difficultyId: v.difficultyId,
      questionText: v.questionText.trim(),
      questionType: v.questionType
    };
  }

  private metaOf(value: Partial<RowMeta>): Partial<RowMeta> {
    return { topicName: value.topicName ?? '', difficultyId: value.difficultyId ?? '', questionType: value.questionType };
  }

  private newRow(meta: Partial<RowMeta> = {}): FormGroup {
    return this.fb.group({
      questionText: ['', Validators.maxLength(MAX_TEXT)],
      topicName: [meta.topicName ?? '', [Validators.required, Validators.maxLength(MAX_TOPIC)]],
      difficultyId: [meta.difficultyId ?? '', Validators.required],
      questionType: [meta.questionType ?? QuestionType.TECHNICAL, Validators.required]
    });
  }

  private rememberMeta(meta: Partial<RowMeta>): void {
    try {
      localStorage.setItem(LAST_DEFAULTS_KEY, JSON.stringify({ ...meta, topicName: meta.topicName?.trim() }));
    } catch {
      // Storage unavailable (private mode / quota): the next composer just starts empty.
    }
  }

  private readLastMeta(): Partial<RowMeta> {
    try {
      const saved = JSON.parse(localStorage.getItem(LAST_DEFAULTS_KEY) ?? '{}');
      return {
        ...(typeof saved.topicName === 'string' ? { topicName: saved.topicName } : {}),
        ...(typeof saved.difficultyId === 'string' ? { difficultyId: saved.difficultyId } : {}),
        ...(Object.values(QuestionType).includes(saved.questionType) ? { questionType: saved.questionType } : {})
      };
    } catch {
      return {};
    }
  }
}
