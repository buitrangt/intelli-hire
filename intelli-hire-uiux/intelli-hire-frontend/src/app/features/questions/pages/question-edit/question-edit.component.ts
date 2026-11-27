import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, forkJoin, map, of, switchMap } from 'rxjs';
import { MatSelectModule } from '@angular/material/select';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import {
  DifficultyLevelResponse,
  QuestionDetail,
  QuestionType,
  RubricRequest,
  RubricResponse,
  TagResponse
} from '../../../../core/models/question.model';
import { AuthService } from '../../../../core/services/auth.service';
import { QuestionBankService } from '../../services/question-bank.service';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';
import {
  QUESTION_TYPE_OPTIONS,
  TopicOption,
  apiErrorMessage,
  formatQuestionType,
  toTopicOptions,
  parseListInput
} from '../../questions.utils';

@Component({
  selector: 'app-question-edit',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterLink,
    MatSelectModule,
    LoadingSpinnerComponent
  ],
  templateUrl: './question-edit.component.html',
  styleUrl: './question-edit.component.scss'
})
export class QuestionEditComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);

  readonly questionTypes = QUESTION_TYPE_OPTIONS;

  questionId = '';
  loading = false;
  saving = false;
  rubricExists = false;
  error = '';

  topicOptions: TopicOption[] = [];
  difficulties: DifficultyLevelResponse[] = [];


  readonly form = this.fb.group({
    question_text: ['', [Validators.required, Validators.maxLength(5000)]],
    topic_name: ['', [Validators.required, Validators.maxLength(150)]],
    difficulty_id: ['', [Validators.required]],
    question_type: [QuestionType.TECHNICAL, [Validators.required]],
    tag_ids: [[] as string[]],
    criteria: [''],
    keywords: [''],
    example_answer: [''],
    common_mistakes: [''],
    hints: [''],
    max_score: [10, [Validators.required, Validators.min(1), Validators.max(100)]]
  });

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private questionBankService: QuestionBankService,
    private taxonomyService: QuestionTaxonomyService
  ) {}

  ngOnInit(): void {
    this.questionId = this.route.snapshot.paramMap.get('id') ?? '';
    if (!this.questionId) {
      this.router.navigate(['/questions']);
      return;
    }

    this.loadPage();
  }

  formatType(value: string): string {
    return formatQuestionType(value);
  }

  submit(): void {
    if (this.form.invalid || !this.questionId) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving = true;
    this.error = '';

    this.questionBankService.update(this.questionId, {
      topicName: (this.form.value.topic_name ?? '').trim(),
      difficultyId: this.form.value.difficulty_id ?? '',
      questionText: this.form.value.question_text ?? '',
      questionType: this.form.value.question_type ?? QuestionType.TECHNICAL,
      tagIds: this.form.value.tag_ids ?? []
    }).pipe(
      switchMap(question => {
        const rubricPayload = this.buildRubricPayload();
        if (!rubricPayload) {
          return of({ question, rubricError: '' });
        }

        const rubricRequest = this.rubricExists
          ? this.questionBankService.updateRubric(this.questionId, rubricPayload)
          : this.questionBankService.createRubric(this.questionId, rubricPayload);

        return rubricRequest.pipe(
          map(() => ({ question, rubricError: '' })),
          catchError(err => of({ question, rubricError: apiErrorMessage(err, 'Vui lòng thử lại.') }))
        );
      })
    ).subscribe({
      next: ({ question, rubricError }) => {
        if (rubricError) {
          // The question itself is saved; stay so the rubric can be fixed and saved again.
          this.saving = false;
          this.error = `Đã lưu câu hỏi nhưng chưa lưu được thang chấm điểm: ${rubricError}`;
          return;
        }
        this.router.navigate(['/questions', question.id]);
      },
      error: err => {
        this.saving = false;
        this.error = apiErrorMessage(err, 'Không thể lưu câu hỏi. Vui lòng thử lại.');
      }
    });
  }

  private loadPage(): void {
    this.loading = true;

    forkJoin({
      topics: this.taxonomyService.getTopics().pipe(catchError(() => of([]))),
      difficulties: this.taxonomyService.getDifficulties().pipe(catchError(() => of([]))),
      question: this.questionBankService.getById(this.questionId),
      rubric: this.questionBankService.getRubric(this.questionId).pipe(catchError(() => of(null)))
    }).subscribe({
      next: result => {
        // Approved / archived questions are editable by admins only.
        const locked = result.question.status === 'APPROVED' || result.question.status === 'ARCHIVED';
        if (locked && !this.auth.isAdmin) {
          this.router.navigate(['/questions', this.questionId]);
          return;
        }

        this.topicOptions = toTopicOptions(result.topics);
        this.difficulties = result.difficulties;
        this.patchForm(result.question, result.rubric);
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.router.navigate(['/questions']);
      }
    });
  }

  private patchForm(question: QuestionDetail, rubric: RubricResponse | null): void {
    this.rubricExists = !!rubric;
    this.form.patchValue({
      question_text: question.questionText,
      topic_name: question.topicName ?? this.topicOptions.find(topic => topic.id === question.topicId)?.name ?? '',
      difficulty_id: question.difficultyId,
      question_type: question.questionType,
      tag_ids: (question.tags ?? []).map((tag: TagResponse) => tag.id),
      criteria: rubric?.criteria ?? '',
      keywords: rubric?.keywords?.join('\n') ?? '',
      example_answer: rubric?.exampleAnswer ?? '',
      common_mistakes: rubric?.commonMistakes?.join('\n') ?? '',
      hints: rubric?.hints?.join('\n') ?? '',
      max_score: rubric?.maxScore ?? 10
    });
  }

  /** RubricRequest is camelCase; snake_case keys would be dropped silently by the service. */
  private buildRubricPayload(): RubricRequest | null {
    const criteria = (this.form.value.criteria ?? '').trim();
    if (!criteria) {
      return null;
    }

    return {
      criteria,
      keywords: parseListInput(this.form.value.keywords ?? ''),
      exampleAnswer: this.form.value.example_answer ?? '',
      commonMistakes: parseListInput(this.form.value.common_mistakes ?? ''),
      hints: parseListInput(this.form.value.hints ?? ''),
      maxScore: Number(this.form.value.max_score ?? 10)
    };
  }
}
