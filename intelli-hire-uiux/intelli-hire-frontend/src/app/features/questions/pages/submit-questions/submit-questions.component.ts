import { Component, EventEmitter, OnInit, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormArray, FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, forkJoin, of } from 'rxjs';
import { DifficultyLevelResponse, QuestionRequest } from '../../../../core/models/question.model';
import { MatSelectModule } from '@angular/material/select';
import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
import { MAX_SUBMISSION_SIZE, QuestionSubmissionService } from '../../services/question-submission.service';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';
import { QUESTION_TYPE_OPTIONS, TopicOption, toTopicOptions } from '../../questions.utils';

const MAX_TEXT = 5000;

/**
 * Composer shown inside "Câu hỏi đã gửi": a list of questions sent in one go. Every question picks its own
 * topic, difficulty and type from dropdowns (topics are created by admins); every new row starts empty.
 */
@Component({
  selector: 'app-submit-questions',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatSelectModule, ViLabelPipe],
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
    this.rows = this.fb.array<FormGroup>([this.newRow()]);
    this.form = this.fb.group({ rows: this.rows });
  }

  ngOnInit(): void {
    forkJoin({
      topics: this.taxonomyService.getTopics().pipe(catchError(() => of([]))),
      difficulties: this.taxonomyService.getDifficulties().pipe(catchError(() => of([])))
    }).subscribe(result => {
      this.topicOptions = toTopicOptions(result.topics);
      this.difficulties = result.difficulties;
    });
  }

  get canAddRow(): boolean {
    return this.rows.length < this.maxRows;
  }

  addRow(): void {
    if (this.canAddRow) {
      this.rows.push(this.newRow());
    }
  }

  removeRow(index: number): void {
    this.rows.removeAt(index);
    if (this.rows.length === 0) {
      this.rows.push(this.newRow());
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
    const v = row.value;
    return {
      topicId: v.topicId,
      difficultyId: v.difficultyId,
      questionText: v.questionText.trim(),
      questionType: v.questionType
    };
  }

  private newRow(): FormGroup {
    return this.fb.group({
      questionText: ['', Validators.maxLength(MAX_TEXT)],
      topicId: ['', Validators.required],
      difficultyId: ['', Validators.required],
      questionType: ['', Validators.required]
    });
  }
}
