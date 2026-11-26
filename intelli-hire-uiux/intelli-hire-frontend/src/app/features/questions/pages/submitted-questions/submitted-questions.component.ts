import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { EMPTY, Subscription, interval } from 'rxjs';
import { catchError, switchMap } from 'rxjs/operators';
import { DifficultyLevelResponse, QuestionModerationStatus, QuestionResponse, QuestionType } from '../../../../core/models/question.model';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
import { QuestionSubmissionService } from '../../services/question-submission.service';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';
import { QUESTION_TYPE_OPTIONS, TopicOption, buildTopicNameMap, flattenTopicTree } from '../../questions.utils';

const POLL_INTERVAL_MS = 10_000;
/** Key prefix of the old browser-only "withdrawn" list, removed once now that withdrawing really deletes. */
const LEGACY_WITHDRAWN_PREFIX = 'withdrawn_questions_';

/**
 * The user's own questions, filtered by moderation status on the server.
 * REJECTED: fix in place and resubmit. PENDING / REJECTED: withdraw (deleted for good).
 */
@Component({
  selector: 'app-submitted-questions',
  standalone: true,
  imports: [ViLabelPipe, CommonModule, RouterLink, ReactiveFormsModule, LoadingSpinnerComponent],
  templateUrl: './submitted-questions.component.html',
  styleUrl: './submitted-questions.component.scss'
})
export class SubmittedQuestionsComponent implements OnInit, OnDestroy {
  readonly Math = Math;
  readonly questionTypes = QUESTION_TYPE_OPTIONS;
  readonly statusTabs: Array<{ label: string; value: QuestionModerationStatus | '' }> = [
    { label: 'Tất cả', value: '' },
    { label: 'Chờ duyệt', value: 'PENDING' },
    { label: 'Bị từ chối', value: 'REJECTED' },
    { label: 'Đã duyệt', value: 'APPROVED' },
    { label: 'Đã lưu trữ', value: 'ARCHIVED' }
  ];

  questions: QuestionResponse[] = [];
  loading = false;
  totalElements = 0;
  page = 0;
  size = 20;
  statusFilter: QuestionModerationStatus | '' = '';
  actionError = '';

  topicNames = new Map<string, string>();
  topicOptions: TopicOption[] = [];
  difficulties: DifficultyLevelResponse[] = [];

  private readonly fb = inject(FormBuilder);

  editingId: string | null = null;
  confirmWithdrawId: string | null = null;
  busyId: string | null = null;

  readonly editForm = this.fb.group({
    questionText: ['', [Validators.required, Validators.maxLength(5000)]],
    topicId: ['', Validators.required],
    difficultyId: ['', Validators.required],
    questionType: [QuestionType.TECHNICAL as QuestionType, Validators.required]
  });

  private pollSub: Subscription | null = null;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private submissionService: QuestionSubmissionService,
    private taxonomyService: QuestionTaxonomyService
  ) {}

  ngOnInit(): void {
    this.dropLegacyWithdrawnKeys();
    this.taxonomyService.getTopicTree().subscribe({
      next: tree => {
        this.topicNames = buildTopicNameMap(tree);
        this.topicOptions = flattenTopicTree(tree);
      },
      error: () => {}
    });
    this.taxonomyService.getDifficulties().subscribe({
      next: list => { this.difficulties = list; },
      error: () => {}
    });
    const status = this.route.snapshot.queryParamMap.get('status');
    if (this.statusTabs.some(tab => tab.value === status)) {
      this.statusFilter = status as QuestionModerationStatus;
    }
    this.load();
  }

  ngOnDestroy(): void {
    this.stopPolling();
  }

  setStatus(status: QuestionModerationStatus | ''): void {
    this.statusFilter = status;
    this.page = 0;
    this.router.navigate([], { queryParams: { status: status || null }, replaceUrl: true });
    this.load();
  }

  load(): void {
    this.stopPolling();
    this.loading = true;
    this.fetch().subscribe({
      next: res => {
        this.questions = res.content;
        this.totalElements = res.totalElements;
        this.loading = false;
        this.managePoll();
      },
      error: () => { this.loading = false; }
    });
  }

  viewDetail(id: string): void {
    this.router.navigate(['/questions', id]);
  }

  startEdit(q: QuestionResponse): void {
    this.actionError = '';
    this.confirmWithdrawId = null;
    this.editingId = q.id;
    this.editForm.reset({
      questionText: q.questionText,
      topicId: q.topicId,
      difficultyId: q.difficultyId,
      questionType: q.questionType
    });
  }

  cancelEdit(): void {
    this.editingId = null;
  }

  resubmit(q: QuestionResponse): void {
    if (this.editForm.invalid) {
      this.editForm.markAllAsTouched();
      return;
    }
    const v = this.editForm.getRawValue();
    this.busyId = q.id;
    this.submissionService.resubmit(q.id, {
      questionText: v.questionText?.trim(),
      topicId: v.topicId ?? undefined,
      difficultyId: v.difficultyId ?? undefined,
      questionType: v.questionType ?? undefined
    }).subscribe({
      next: () => {
        this.busyId = null;
        this.editingId = null;
        this.load();
      },
      error: err => {
        this.busyId = null;
        this.actionError = err?.error?.message ?? 'Gửi lại thất bại. Vui lòng thử lại.';
      }
    });
  }

  askWithdraw(q: QuestionResponse): void {
    this.editingId = null;
    this.confirmWithdrawId = q.id;
  }

  withdraw(q: QuestionResponse): void {
    this.busyId = q.id;
    this.submissionService.withdraw(q.id).subscribe({
      next: () => {
        this.busyId = null;
        this.confirmWithdrawId = null;
        this.load();
      },
      error: err => {
        this.busyId = null;
        this.actionError = err?.error?.message ?? 'Rút lại thất bại. Vui lòng thử lại.';
      }
    });
  }

  prevPage(): void {
    if (this.page > 0) { this.page--; this.load(); }
  }

  nextPage(): void {
    if ((this.page + 1) * this.size < this.totalElements) { this.page++; this.load(); }
  }

  private fetch() {
    return this.submissionService.getSubmitted(this.page, this.size, this.statusFilter || undefined);
  }

  /** Poll only while something waits for a moderator and the user is not mid-edit. */
  private managePoll(): void {
    const waiting = this.questions.some(q => q.status === 'PENDING');
    if (waiting && !this.pollSub) {
      this.pollSub = interval(POLL_INTERVAL_MS).pipe(
        switchMap(() => this.fetch().pipe(catchError(() => EMPTY)))
      ).subscribe(res => {
        const changed = res.totalElements !== this.totalElements
          || res.content.some(incoming => this.questions.find(q => q.id === incoming.id)?.status !== incoming.status);
        if (changed && !this.editingId && !this.confirmWithdrawId) {
          this.questions = res.content;
          this.totalElements = res.totalElements;
          this.managePoll();
        }
      });
    } else if (!waiting) {
      this.stopPolling();
    }
  }

  private stopPolling(): void {
    this.pollSub?.unsubscribe();
    this.pollSub = null;
  }

  private dropLegacyWithdrawnKeys(): void {
    try {
      Object.keys(localStorage)
        .filter(key => key.startsWith(LEGACY_WITHDRAWN_PREFIX))
        .forEach(key => localStorage.removeItem(key));
    } catch {
      // localStorage unavailable: nothing to clean.
    }
  }
}
