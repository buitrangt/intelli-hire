import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { catchError, forkJoin, map, of, switchMap } from 'rxjs';
import { MatSelectModule } from '@angular/material/select';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import {
  DifficultyLevelResponse,
  QuestionRequest,
  QuestionType
} from '../../../../core/models/question.model';
import { QuestionBankService } from '../../services/question-bank.service';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';
import { AdminQuestionService } from '../../../../core/services/admin-question.service';
import { AuthService } from '../../../../core/services/auth.service';
import {
  QUESTION_TYPE_OPTIONS,
  TopicOption,
  apiErrorMessage,
  formatQuestionType,
  toTopicOptions
} from '../../questions.utils';

@Component({
  selector: 'app-question-create',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterLink,
    MatSelectModule,
    LoadingSpinnerComponent
  ],
  templateUrl: './question-create.component.html',
  styleUrl: './question-create.component.scss'
})
export class QuestionCreateComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);

  readonly questionTypes = QUESTION_TYPE_OPTIONS;

  loading = false;
  saving = false;
  successMessage = '';
  error = '';

  topicOptions: TopicOption[] = [];
  difficulties: DifficultyLevelResponse[] = [];

  get isAdminCreate(): boolean {
    return this.authService.isAdmin;
  }

  /** Where back, cancel and a successful submit lead: the admin question list, or the user's own submissions. */
  get returnPath(): string {
    return this.isAdminCreate ? '/admin/questions' : '/questions/submitted';
  }

  get returnLabel(): string {
    return this.isAdminCreate ? 'Quay lại Quản lý câu hỏi' : 'Quay lại Câu hỏi đã gửi';
  }


  readonly form = this.fb.group({
    question_text: ['', [Validators.required, Validators.maxLength(5000)]],
    topic_name: ['', [Validators.required, Validators.maxLength(150)]],
    difficulty_id: ['', [Validators.required]],
    question_type: [QuestionType.TECHNICAL, [Validators.required]],
    tag_ids: [[] as string[]]
  });

  constructor(
    private router: Router,
    private questionBankService: QuestionBankService,
    private taxonomyService: QuestionTaxonomyService,
    private adminQuestionService: AdminQuestionService
  ) {}

  ngOnInit(): void {
    this.loadOptions();
    this.patchDraftFromNavigation();
  }

  formatType(value: string): string {
    return formatQuestionType(value);
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving = true;
    this.error = '';

    const create$ = this.questionBankService.create(this.buildQuestionPayload());
    const withApproval$ = this.isAdminCreate
      ? create$.pipe(
          switchMap(question => this.adminQuestionService.patchModerationStatus(question.id, 'APPROVED').pipe(
            map(() => ({ approved: true, approvalError: '' })),
            catchError(err => of({ approved: false, approvalError: apiErrorMessage(err, 'Vui lòng duyệt lại trong Quản lý câu hỏi.') }))
          ))
        )
      : create$.pipe(map(() => ({ approved: false, approvalError: '' })));

    withApproval$.subscribe({
      next: ({ approved, approvalError }) => {
        this.saving = false;
        if (this.isAdminCreate) {
          this.adminQuestionService.refreshPendingCount();
          if (!approved) {
            // Created but still PENDING: say so (never "approved"), then go to the list where it can be approved.
            this.error = `Đã tạo câu hỏi nhưng chưa duyệt được: ${approvalError}`;
            setTimeout(() => this.router.navigateByUrl(this.returnPath), 3000);
            return;
          }
          this.successMessage = 'Đã tạo và duyệt câu hỏi.';
        } else {
          this.successMessage = 'Đã gửi câu hỏi! Đang chờ quản trị viên duyệt.';
        }
        setTimeout(() => this.router.navigateByUrl(this.returnPath), 1500);
      },
      error: err => {
        this.saving = false;
        this.error = apiErrorMessage(err, 'Không thể tạo câu hỏi. Vui lòng thử lại.');
      }
    });
  }

  private loadOptions(): void {
    this.loading = true;

    forkJoin({
      topics: this.taxonomyService.getTopics().pipe(catchError(() => of([]))),
      difficulties: this.taxonomyService.getDifficulties().pipe(catchError(() => of([])))
    }).subscribe({
      next: result => {
        this.topicOptions = toTopicOptions(result.topics);
        this.fillDraftTopicName();
        this.difficulties = result.difficulties;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
      }
    });
  }

  /** A draft (e.g. an AI-generated question) carries a topic id; show its name once the topics are loaded. */
  private draftTopicId: string | null = null;

  private fillDraftTopicName(): void {
    const name = this.topicOptions.find(topic => topic.id === this.draftTopicId)?.name;
    if (name && !this.form.value.topic_name) {
      this.form.patchValue({ topic_name: name });
    }
  }

  private patchDraftFromNavigation(): void {
    const draft = window.history.state?.draft as Partial<QuestionRequest> | undefined;
    if (!draft) {
      return;
    }
    this.draftTopicId = draft.topicId ?? null;

    this.form.patchValue({
      topic_name: draft.topicName ?? '',
      difficulty_id: draft.difficultyId ?? '',
      question_text: draft.questionText ?? '',
      question_type: draft.questionType ?? QuestionType.TECHNICAL,
      tag_ids: draft.tagIds ?? []
    });
  }

  private buildQuestionPayload(): QuestionRequest {
    return {
      topicName: (this.form.value.topic_name ?? '').trim(),
      difficultyId: this.form.value.difficulty_id ?? '',
      questionText: this.form.value.question_text ?? '',
      questionType: this.form.value.question_type ?? QuestionType.TECHNICAL,
      tagIds: this.form.value.tag_ids ?? []
    };
  }
}
