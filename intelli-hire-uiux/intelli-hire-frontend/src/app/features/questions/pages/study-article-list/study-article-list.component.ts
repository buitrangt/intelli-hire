import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, forkJoin, of } from 'rxjs';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatSelectModule } from '@angular/material/select';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import { ConfirmDialogComponent } from '../../../../shared/components/confirm-dialog/confirm-dialog.component';
import {
  DifficultyLevelResponse,
  StudyArticleRequest,
  StudyArticleResponse
} from '../../../../core/models/question.model';
import { QuestionStudyArticleService } from '../../services/question-study-article.service';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';
import { TopicOption, apiErrorMessage, toTopicOptions } from '../../questions.utils';

@Component({
  selector: 'app-study-article-list',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterLink,
    MatDialogModule,
    MatSelectModule,
    LoadingSpinnerComponent
  ],
  templateUrl: './study-article-list.component.html',
  styleUrl: './study-article-list.component.scss'
})
export class StudyArticleListComponent implements OnInit {
  private readonly fb = inject(FormBuilder);

  loading = false;
  saving = false;
  error = '';
  selectedArticle: StudyArticleResponse | null = null;

  topicOptions: TopicOption[] = [];
  difficulties: DifficultyLevelResponse[] = [];
  articles: StudyArticleResponse[] = [];

  readonly filterForm = this.fb.group({
    topicId: [''],
    difficultyId: ['']
  });

  /** Mirrors StudyArticleRequest: topic, title and an http(s) URL are required; difficulty and source are optional. */
  readonly editorForm = this.fb.group({
    topicId: ['', [Validators.required]],
    difficultyId: [''],
    title: ['', [Validators.required, Validators.maxLength(255)]],
    url: ['', [Validators.required, Validators.maxLength(1000), Validators.pattern(/^https?:\/\/\S+$/)]],
    source: ['', [Validators.maxLength(100)]]
  });

  constructor(
    private route: ActivatedRoute,
    private dialog: MatDialog,
    private taxonomyService: QuestionTaxonomyService,
    private studyArticleService: QuestionStudyArticleService
  ) {}

  ngOnInit(): void {
    this.prefillFiltersFromQuery();
    this.loadPage();
  }

  get uniqueSources(): number {
    return new Set(this.articles.map(article => article.source).filter(Boolean)).size;
  }

  /** The API returns ids only; names come from the topics and difficulties loaded with the page. */
  topicName(article: StudyArticleResponse): string {
    return this.topicOptions.find(topic => topic.id === article.topicId)?.name ?? '—';
  }

  difficultyName(article: StudyArticleResponse): string {
    if (!article.difficultyId) {
      return 'Mọi độ khó';
    }
    return this.difficulties.find(difficulty => difficulty.id === article.difficultyId)?.name ?? '—';
  }

  startCreate(): void {
    this.selectedArticle = null;
    this.editorForm.reset({
      topicId: this.filterForm.value.topicId ?? '',
      difficultyId: this.filterForm.value.difficultyId ?? '',
      title: '',
      url: '',
      source: ''
    });
  }

  selectArticle(article: StudyArticleResponse): void {
    this.selectedArticle = article;
    this.editorForm.patchValue({
      topicId: article.topicId,
      difficultyId: article.difficultyId ?? '',
      title: article.title,
      url: article.url,
      source: article.source ?? ''
    });
  }

  applyFilters(): void {
    this.loadArticles();
  }

  resetFilters(): void {
    this.filterForm.reset({
      topicId: '',
      difficultyId: ''
    });
    this.loadArticles();
  }

  submit(): void {
    if (this.editorForm.invalid) {
      this.editorForm.markAllAsTouched();
      return;
    }

    this.saving = true;
    this.error = '';
    const value = this.editorForm.value;
    const request: StudyArticleRequest = {
      topicId: value.topicId ?? '',
      difficultyId: value.difficultyId || undefined,
      title: (value.title ?? '').trim(),
      url: (value.url ?? '').trim(),
      source: value.source?.trim() || undefined
    };

    const operation = this.selectedArticle
      ? this.studyArticleService.update(this.selectedArticle.id, request)
      : this.studyArticleService.create(request);

    operation.subscribe({
      next: article => {
        this.selectedArticle = article;
        this.loadArticles();
      },
      error: err => {
        this.saving = false;
        this.error = apiErrorMessage(err, 'Không thể lưu bài học. Vui lòng thử lại.');
      }
    });
  }

  deleteArticle(article: StudyArticleResponse, event?: Event): void {
    event?.stopPropagation();

    this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Xoá bài học',
        message: 'Xoá bài học sẽ gỡ nó khỏi các gợi ý và những trang học tập liên quan.'
      }
    }).afterClosed().subscribe(confirmed => {
      if (!confirmed) {
        return;
      }

      this.loading = true;
      this.error = '';
      this.studyArticleService.delete(article.id).subscribe({
        next: () => {
          if (this.selectedArticle?.id === article.id) {
            this.startCreate();
          }
          this.loadArticles();
        },
        error: err => {
          this.loading = false;
          this.error = apiErrorMessage(err, 'Không thể xoá bài học. Vui lòng thử lại.');
        }
      });
    });
  }

  private prefillFiltersFromQuery(): void {
    const query = this.route.snapshot.queryParamMap;
    this.filterForm.patchValue({
      topicId: query.get('topicId') ?? '',
      difficultyId: query.get('difficultyId') ?? ''
    });
  }

  private loadPage(): void {
    this.loading = true;

    forkJoin({
      topics: this.taxonomyService.getTopics().pipe(catchError(() => of([]))),
      difficulties: this.taxonomyService.getDifficulties().pipe(catchError(() => of([])))
    }).subscribe({
      next: result => {
        this.topicOptions = toTopicOptions(result.topics);
        this.difficulties = result.difficulties;
        this.startCreate();
        this.loadArticles();
      },
      error: () => {
        this.loading = false;
      }
    });
  }

  private loadArticles(): void {
    this.loading = true;

    this.studyArticleService.getAll({
      topicId: this.filterForm.value.topicId ?? '',
      difficultyId: this.filterForm.value.difficultyId ?? '',
      page: 0,
      size: 100
    }).subscribe({
      next: page => {
        this.articles = page.content;
        this.loading = false;
        this.saving = false;
      },
      error: err => {
        this.articles = [];
        this.loading = false;
        this.saving = false;
        this.error = apiErrorMessage(err, 'Không thể tải danh sách bài học.');
      }
    });
  }
}
