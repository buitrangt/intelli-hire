import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { catchError, forkJoin, of } from 'rxjs';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
import {
  DifficultyLevelResponse,
  QuestionModerationStatus,
  QuestionResponse,
  QuestionType,
  TagResponse
} from '../../../../core/models/question.model';
import { QuestionBankService } from '../../services/question-bank.service';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';
import { QUESTION_TYPE_OPTIONS, TopicOption, flattenTopicTree, getTopicName } from '../../questions.utils';

const STATUS_CLASS: Record<QuestionModerationStatus, string> = {
  APPROVED: 'success',
  PENDING: 'warning',
  REJECTED: 'danger',
  ARCHIVED: 'muted'
};

/**
 * Read-only question bank: GET /v1/questions/search with keyword, topic, difficulty, type and tag
 * filters. Filters live in the URL so back navigation from the detail page keeps them.
 */
@Component({
  selector: 'app-question-list',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule, RouterLink, MatPaginatorModule, MatSelectModule, MatTableModule, LoadingSpinnerComponent, ViLabelPipe],
  templateUrl: './question-list.component.html',
  styleUrl: './question-list.component.scss'
})
export class QuestionListComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly questionBankService = inject(QuestionBankService);
  private readonly taxonomyService = inject(QuestionTaxonomyService);

  readonly displayedColumns = ['questionText', 'topic', 'difficulty', 'type', 'status', 'actions'];
  readonly questionTypes = QUESTION_TYPE_OPTIONS;
  readonly pageSizeOptions = [10, 20, 50];

  readonly loading = signal(false);
  readonly loadError = signal(false);
  readonly questions = signal<QuestionResponse[]>([]);
  readonly totalElements = signal(0);
  readonly pageIndex = signal(0);
  readonly pageSize = signal(10);
  readonly topicOptions = signal<TopicOption[]>([]);
  readonly difficulties = signal<DifficultyLevelResponse[]>([]);
  readonly tags = signal<TagResponse[]>([]);

  private readonly difficultyById = computed(
    () => new Map(this.difficulties().map(level => [level.id, level]))
  );

  readonly filterForm = this.fb.nonNullable.group({
    keyword: [''],
    topicId: [''],
    difficultyId: [''],
    type: ['' as QuestionType | ''],
    tagIds: [[] as string[]]
  });

  ngOnInit(): void {
    this.patchFiltersFromQuery();
    this.loadCatalog();
    this.loadQuestions();
  }

  topicName(topicId: string): string {
    return getTopicName(topicId, this.topicOptions());
  }

  difficultyName(difficultyId: string): string {
    return this.difficultyById().get(difficultyId)?.name ?? '—';
  }

  statusClass(status: QuestionModerationStatus): string {
    return STATUS_CLASS[status] ?? 'muted';
  }

  applyFilters(): void {
    this.pageIndex.set(0);
    this.syncQueryParams();
    this.loadQuestions();
  }

  resetFilters(): void {
    this.filterForm.reset();
    this.applyFilters();
  }

  onPageChange(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
    this.loadQuestions();
  }

  openQuestion(id: string): void {
    this.router.navigate(['/questions', id]);
  }

  loadQuestions(): void {
    const filters = this.filterForm.getRawValue();
    this.loading.set(true);
    this.loadError.set(false);

    this.questionBankService.search({
      page: this.pageIndex(),
      size: this.pageSize(),
      keyword: filters.keyword.trim(),
      topicId: filters.topicId,
      difficultyId: filters.difficultyId,
      type: filters.type,
      tagIds: filters.tagIds
    })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: page => {
          this.questions.set(page.content);
          this.totalElements.set(page.totalElements);
          this.loading.set(false);
        },
        error: () => {
          this.questions.set([]);
          this.totalElements.set(0);
          this.loadError.set(true);
          this.loading.set(false);
        }
      });
  }

  /** Filter options only; a failed catalog call leaves that filter empty but the list still loads. */
  private loadCatalog(): void {
    forkJoin({
      topicTree: this.taxonomyService.getTopicTree().pipe(catchError(() => of([]))),
      difficulties: this.taxonomyService.getDifficulties().pipe(catchError(() => of([]))),
      tags: this.taxonomyService.getTags().pipe(catchError(() => of([])))
    })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(result => {
        this.topicOptions.set(flattenTopicTree(result.topicTree));
        this.difficulties.set(result.difficulties);
        this.tags.set(result.tags);
      });
  }

  private syncQueryParams(): void {
    const filters = this.filterForm.getRawValue();
    this.router.navigate([], {
      relativeTo: this.route,
      replaceUrl: true,
      queryParams: {
        keyword: filters.keyword.trim() || null,
        topicId: filters.topicId || null,
        difficultyId: filters.difficultyId || null,
        type: filters.type || null,
        tagId: filters.tagIds.length ? filters.tagIds : null
      }
    });
  }

  private patchFiltersFromQuery(): void {
    const query = this.route.snapshot.queryParamMap;
    const type = query.get('type')?.toLowerCase() ?? '';

    this.filterForm.patchValue({
      keyword: query.get('keyword') ?? '',
      topicId: query.get('topicId') ?? '',
      difficultyId: query.get('difficultyId') ?? '',
      type: (this.questionTypes as readonly string[]).includes(type) ? type as QuestionType : '',
      tagIds: query.getAll('tagId')
    });
  }
}
