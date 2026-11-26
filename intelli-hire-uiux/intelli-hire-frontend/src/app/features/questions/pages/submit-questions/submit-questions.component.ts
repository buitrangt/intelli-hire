import { Component, EventEmitter, OnInit, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormArray, FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, forkJoin, of } from 'rxjs';
import { DifficultyLevelResponse, QuestionRequest, QuestionType } from '../../../../core/models/question.model';
import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
import { MAX_SUBMISSION_SIZE, QuestionSubmissionService } from '../../services/question-submission.service';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';
import { QUESTION_TYPE_OPTIONS, TopicOption, flattenTopicTree } from '../../questions.utils';

const MAX_TEXT = 5000;
const MAX_TOPIC = 150;

/**
 * Composer shown inside "Câu hỏi đã gửi": a list of questions sent in one go. Topic is typed (existing topics
 * are suggested; a new name creates the topic), difficulty and type are shared defaults, a row may override
 * topic / difficulty. Pasting text adds one row per line.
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
  pasteOpen = false;

  readonly defaults: FormGroup;
  readonly rows: FormArray<FormGroup>;
  readonly pasteControl;

  constructor(
    private fb: FormBuilder,
    private submissionService: QuestionSubmissionService,
    private taxonomyService: QuestionTaxonomyService
  ) {
    this.defaults = this.fb.group({
      topicName: ['', [Validators.required, Validators.maxLength(MAX_TOPIC)]],
      difficultyId: ['', Validators.required],
      questionType: [QuestionType.TECHNICAL, Validators.required]
    });
    this.rows = this.fb.array<FormGroup>([this.newRow()]);
    this.pasteControl = this.fb.control('');
  }

  ngOnInit(): void {
    forkJoin({
      topicTree: this.taxonomyService.getTopicTree().pipe(catchError(() => of([]))),
      difficulties: this.taxonomyService.getDifficulties().pipe(catchError(() => of([])))
    }).subscribe(result => {
      this.topicOptions = flattenTopicTree(result.topicTree);
      this.difficulties = result.difficulties;
    });
  }

  get canAddRow(): boolean {
    return this.rows.length < this.maxRows;
  }

  addRow(text = ''): void {
    if (this.canAddRow) {
      this.rows.push(this.newRow(text));
    }
  }

  removeRow(index: number): void {
    this.rows.removeAt(index);
    if (this.rows.length === 0) {
      this.addRow();
    }
  }

  /** One question per non-empty line; fills the empty rows first, stops at the limit. */
  addPasted(): void {
    const lines = (this.pasteControl.value ?? '').split(/\r?\n/).map(line => line.trim()).filter(Boolean);
    for (const line of lines) {
      const empty = this.rows.controls.find(row => !row.value.questionText?.trim());
      if (empty) {
        empty.patchValue({ questionText: line });
      } else if (this.canAddRow) {
        this.addRow(line);
      } else {
        this.error = `Mỗi lần gửi tối đa ${this.maxRows} câu; các dòng còn lại chưa được thêm.`;
        break;
      }
    }
    this.pasteControl.reset('');
    this.pasteOpen = false;
  }

  /** Rows the user actually filled in; a blank row is ignored rather than rejected. */
  get filledRows(): FormGroup[] {
    return this.rows.controls.filter(row => row.value.questionText?.trim());
  }

  submit(): void {
    this.error = '';
    const filled = this.filledRows;
    if (this.defaults.invalid || filled.length === 0 || filled.some(row => row.invalid)) {
      this.defaults.markAllAsTouched();
      this.rows.markAllAsTouched();
      this.error = filled.length === 0 ? 'Nhập ít nhất một câu hỏi.' : 'Kiểm tra lại các ô được đánh dấu.';
      return;
    }

    this.saving = true;
    this.submissionService.submitMany(filled.map(row => this.toRequest(row))).subscribe({
      next: created => {
        this.saving = false;
        this.reset();
        this.submitted.emit(created.length);
      },
      error: err => {
        this.saving = false;
        this.error = err?.error?.message ?? 'Gửi thất bại, chưa câu nào được lưu. Vui lòng thử lại.';
      }
    });
  }

  cancel(): void {
    this.reset();
    this.cancelled.emit();
  }

  private reset(): void {
    this.error = '';
    this.rows.clear();
    this.rows.push(this.newRow());
  }

  private toRequest(row: FormGroup): QuestionRequest {
    const d = this.defaults.value;
    return {
      topicName: (row.value.topicName?.trim() || d.topicName).trim(),
      difficultyId: row.value.difficultyId || d.difficultyId,
      questionText: row.value.questionText.trim(),
      questionType: d.questionType,
      tagIds: []
    };
  }

  /** topic / difficulty empty = use the default above. */
  private newRow(text = ''): FormGroup {
    return this.fb.group({
      questionText: [text, Validators.maxLength(MAX_TEXT)],
      topicName: ['', Validators.maxLength(MAX_TOPIC)],
      difficultyId: ['']
    });
  }
}
