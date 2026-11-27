import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Observable, catchError, forkJoin, map, of, throwError } from 'rxjs';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
import {
  QuestionDetail,
  QuestionModerationStatus,
  RubricResponse,
  StudyArticleResponse
} from '../../../../core/models/question.model';
import { QuestionBankService } from '../../services/question-bank.service';
import { QuestionStudyArticleService } from '../../services/question-study-article.service';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';
import { AuthService } from '../../../../core/services/auth.service';
import { apiErrorMessage, buildTopicNameMap } from '../../questions.utils';

type LoadState = 'loading' | 'ready' | 'not-found' | 'error';
type RubricState = 'loading' | 'ready' | 'none' | 'error';

const STATUS_CLASS: Record<QuestionModerationStatus, string> = {
  APPROVED: 'success',
  PENDING: 'warning',
  REJECTED: 'danger',
  ARCHIVED: 'muted'
};

/**
 * Read-only question detail: GET /v1/questions/{id} plus its rubric (GET /v1/questions/{id}/rubric,
 * where 404 means "no rubric yet"). The topic name comes with the question; the difficulty name from
 * the catalog. Admins also get "Sửa" and "Xoá" (confirmed in-page).
 */
@Component({
  selector: 'app-question-detail',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe, RouterLink, LoadingSpinnerComponent, ViLabelPipe],
  templateUrl: './question-detail.component.html',
  styleUrl: './question-detail.component.scss'
})
export class QuestionDetailComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly questionBankService = inject(QuestionBankService);
  private readonly taxonomyService = inject(QuestionTaxonomyService);
  private readonly studyArticleService = inject(QuestionStudyArticleService);
  private readonly auth = inject(AuthService);

  readonly state = signal<LoadState>('loading');
  readonly rubricState = signal<RubricState>('loading');
  readonly question = signal<QuestionDetail | null>(null);
  readonly rubric = signal<RubricResponse | null>(null);
  readonly topicName = signal('—');
  readonly difficultyName = signal('—');
  readonly relatedArticles = signal<StudyArticleResponse[]>([]);
  /** Admin delete: the inline "are you sure" step, the request in flight, and its failure. */
  readonly confirmingDelete = signal(false);
  readonly deleting = signal(false);
  readonly deleteError = signal('');

  private questionId = '';

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (!id) {
      this.router.navigate(['/questions']);
      return;
    }

    this.questionId = id;
    this.loadQuestion();
  }

  get isAdmin(): boolean {
    return this.auth.isAdmin;
  }

  /** Admins come from the moderation list; users from their own submissions. */
  get backPath(): string {
    return this.isAdmin ? '/admin/questions' : '/questions/submitted';
  }

  get backLabel(): string {
    return this.isAdmin ? 'Quay lại Quản lý câu hỏi' : 'Quay lại Câu hỏi đã gửi';
  }

  askDelete(): void {
    this.deleteError.set('');
    this.confirmingDelete.set(true);
  }

  cancelDelete(): void {
    this.confirmingDelete.set(false);
  }

  confirmDelete(): void {
    this.deleting.set(true);
    this.deleteError.set('');
    this.questionBankService.delete(this.questionId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.deleting.set(false);
          this.router.navigateByUrl('/admin/questions');
        },
        error: (error: unknown) => {
          this.deleting.set(false);
          this.confirmingDelete.set(false);
          this.deleteError.set(apiErrorMessage(error, 'Không thể xoá câu hỏi. Vui lòng thử lại.'));
        }
      });
  }

  statusClass(status: QuestionModerationStatus): string {
    return STATUS_CLASS[status] ?? 'muted';
  }

  loadQuestion(): void {
    this.state.set('loading');

    this.questionBankService.getById(this.questionId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: question => {
          this.question.set(question);
          this.state.set('ready');
          this.loadRubric();
          this.loadTaxonomyNames(question);
          this.loadRelatedArticles(question);
        },
        error: (error: unknown) => {
          // QUE_001 (404) also covers a not-yet-approved question the caller does not own.
          this.state.set(error instanceof HttpErrorResponse && error.status === 404 ? 'not-found' : 'error');
        }
      });
  }

  loadRubric(): void {
    this.rubricState.set('loading');

    this.fetchRubric()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: rubric => {
          this.rubric.set(rubric);
          this.rubricState.set(rubric ? 'ready' : 'none');
        },
        error: () => this.rubricState.set('error')
      });
  }

  /** 404 (QUE_006) is a normal "no rubric" answer, not an error. */
  private fetchRubric(): Observable<RubricResponse | null> {
    return this.questionBankService.getRubric(this.questionId).pipe(
      catchError((error: unknown) =>
        error instanceof HttpErrorResponse && error.status === 404 ? of(null) : throwError(() => error)
      )
    );
  }

  private loadTaxonomyNames(question: QuestionDetail): void {
    forkJoin({
      topicNames: question.topicName
        ? of(new Map<string, string>())
        : this.taxonomyService.getTopics().pipe(map(buildTopicNameMap), catchError(() => of(new Map<string, string>()))),
      difficulties: this.taxonomyService.getDifficulties().pipe(catchError(() => of([])))
    })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(({ topicNames, difficulties }) => {
        this.topicName.set(question.topicName ?? topicNames.get(question.topicId) ?? 'Chưa phân loại');
        this.difficultyName.set(difficulties.find(level => level.id === question.difficultyId)?.name ?? '—');
      });
  }

  private loadRelatedArticles(question: QuestionDetail): void {
    this.studyArticleService.getAll({
      topicId: question.topicId,
      difficultyId: question.difficultyId,
      page: 0,
      size: 3
    })
      .pipe(
        map(page => page.content),
        catchError(() => of([])),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe(articles => this.relatedArticles.set(articles));
  }
}
