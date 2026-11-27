import { Component, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { EMPTY, Subscription, interval } from 'rxjs';
import { catchError, switchMap } from 'rxjs/operators';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { AdminQuestionService, AdminQuestionSearchParams } from '../../../../core/services/admin-question.service';
import { QuestionModerationStatus, QuestionResponse, QuestionType } from '../../../../core/models/question.model';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import { RejectDialogComponent } from '../../../../shared/components/reject-dialog/reject-dialog.component';


import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
import { QuestionTaxonomyService } from '../../../questions/services/question-taxonomy.service';
import { apiErrorMessage, buildTopicNameMap } from '../../../questions/questions.utils';
const POLL_INTERVAL_MS = 10_000;

@Component({
  selector: 'app-admin-questions',
  standalone: true,
  imports: [ViLabelPipe, CommonModule, FormsModule, RouterLink, MatDialogModule, LoadingSpinnerComponent],
  templateUrl: './admin-questions.component.html',
  styleUrl: './admin-questions.component.scss'
})
export class AdminQuestionsComponent implements OnInit, OnDestroy {
  readonly Math = Math;

  questions: QuestionResponse[] = [];
  loading = false;
  totalElements = 0;
  page = 0;
  size = 20;
  actionError = '';
  /** The list could not be loaded: shown instead of the "no questions" state. */
  loadError = '';
  topicNames = new Map<string, string>();
  difficultyNames = new Map<string, string>();
  /** The row whose full question is open for review; null = all collapsed. */
  expandedId: string | null = null;

  statusFilter: QuestionModerationStatus | '' = '';
  keywordFilter = '';
  typeFilter: QuestionType | '' = '';

  private pollSub: Subscription | null = null;

  readonly statusTabs: Array<{ label: string; value: QuestionModerationStatus | '' }> = [
    { label: 'Tất cả', value: '' },
    { label: 'Chờ duyệt', value: 'PENDING' },
    { label: 'Đã duyệt', value: 'APPROVED' },
    { label: 'Bị từ chối', value: 'REJECTED' },
    { label: 'Đã lưu trữ', value: 'ARCHIVED' }
  ];

  readonly questionTypeOptions: Array<{ label: string; value: QuestionType | '' }> = [
    { label: 'Tất cả loại', value: '' },
    { label: 'Kỹ thuật', value: QuestionType.TECHNICAL },
    { label: 'Lập trình', value: QuestionType.CODING },
    { label: 'Hành vi', value: QuestionType.BEHAVIORAL }
  ];

  constructor(
    private adminQuestionService: AdminQuestionService,
    private dialog: MatDialog,
    private router: Router,
    private taxonomyService: QuestionTaxonomyService
  ) {}

  ngOnInit(): void {
    this.taxonomyService.getTopics().subscribe({
      next: topics => { this.topicNames = buildTopicNameMap(topics); },
      error: () => {}
    });
    this.taxonomyService.getDifficulties().subscribe({
      next: list => { this.difficultyNames = new Map(list.map(d => [d.id, d.name])); },
      error: () => {}
    });
    this.load();
  }

  ngOnDestroy(): void {
    this.stopPolling();
  }

  load(): void {
    this.stopPolling();
    this.loading = true;
    this.loadError = '';
    this.adminQuestionService.listAll(this.buildParams()).subscribe({
      next: res => {
        this.questions = res.content;
        this.totalElements = res.totalElements;
        this.loading = false;
        this.managePoll();
      },
      error: err => {
        this.loading = false;
        this.loadError = apiErrorMessage(err, 'Không thể tải danh sách câu hỏi. Vui lòng thử lại.');
      }
    });
  }

  /** The response carries the topic name; the loaded topic list is the fallback. */
  topicName(question: QuestionResponse): string {
    return question.topicName ?? this.topicNames.get(question.topicId) ?? '—';
  }

  setStatus(status: QuestionModerationStatus | ''): void {
    this.statusFilter = status;
    this.page = 0;
    this.load();
  }

  onSearch(): void {
    this.page = 0;
    this.load();
  }

  prevPage(): void {
    if (this.page > 0) { this.page--; this.load(); }
  }

  nextPage(): void {
    const maxPage = Math.ceil(this.totalElements / this.size) - 1;
    if (this.page < maxPage) { this.page++; this.load(); }
  }

  approve(question: QuestionResponse): void {
    this.adminQuestionService.patchModerationStatus(question.id, 'APPROVED').subscribe({
      next: updated => {
        this.actionError = '';
        this.replaceInList(updated);
        this.adminQuestionService.refreshPendingCount();
      },
      error: err => { this.actionError = err?.error?.message ?? 'Thao tác thất bại. Vui lòng thử lại.'; }
    });
  }

  openRejectDialog(question: QuestionResponse): void {
    this.dialog.open(RejectDialogComponent, {
      data: { questionText: question.questionText }
    }).afterClosed().subscribe((reason: string | null) => {
      if (!reason) return;
      this.adminQuestionService.patchModerationStatus(question.id, 'REJECTED', reason).subscribe({
        next: updated => {
          this.actionError = '';
          this.replaceInList(updated);
          this.adminQuestionService.refreshPendingCount();
        },
        error: err => { this.actionError = err?.error?.message ?? 'Từ chối thất bại. Vui lòng thử lại.'; }
      });
    });
  }

  archive(question: QuestionResponse): void {
    this.adminQuestionService.patchModerationStatus(question.id, 'ARCHIVED').subscribe({
      next: updated => {
        this.actionError = '';
        this.replaceInList(updated);
        this.adminQuestionService.refreshPendingCount();
      },
      error: err => { this.actionError = err?.error?.message ?? 'Thao tác thất bại. Vui lòng thử lại.'; }
    });
  }

  restore(question: QuestionResponse): void {
    this.adminQuestionService.patchModerationStatus(question.id, 'APPROVED').subscribe({
      next: updated => {
        this.actionError = '';
        this.replaceInList(updated);
        this.adminQuestionService.refreshPendingCount();
      },
      error: err => { this.actionError = err?.error?.message ?? 'Thao tác thất bại. Vui lòng thử lại.'; }
    });
  }

  toggleDetail(question: QuestionResponse): void {
    this.expandedId = this.expandedId === question.id ? null : question.id;
  }

  tagList(question: QuestionResponse): string {
    return question.tags?.map(tag => tag.name).join(', ') || '—';
  }

  navigateToCreate(): void {
    this.router.navigate(['/questions/create'], { state: { adminCreate: true } });
  }

  getStatusClass(status: QuestionModerationStatus): string {
    return status.toLowerCase();
  }

  truncate(text: string, max = 80): string {
    return text.length > max ? text.slice(0, max) + '…' : text;
  }

  private replaceInList(updated: QuestionResponse): void {
    const i = this.questions.findIndex(q => q.id === updated.id);
    if (i >= 0) this.questions[i] = updated;
  }

  private buildParams(): AdminQuestionSearchParams {
    return {
      status: this.statusFilter,
      page: this.page,
      size: this.size,
      keyword: this.keywordFilter || undefined,
      type: this.typeFilter || undefined
    };
  }

  // Chỉ poll khi đang xem tab All hoặc Pending — nơi có thể xuất hiện submission mới từ user
  private managePoll(): void {
    const shouldPoll = this.statusFilter === '' || this.statusFilter === 'PENDING' || this.statusFilter === 'REJECTED';
    if (shouldPoll && !this.pollSub) {
      this.startPolling();
    } else if (!shouldPoll) {
      this.stopPolling();
    }
  }

  private startPolling(): void {
    this.pollSub = interval(POLL_INTERVAL_MS).pipe(
      switchMap(() => this.adminQuestionService.listAll(this.buildParams()).pipe(
        catchError(() => EMPTY)
      ))
    ).subscribe({
      next: res => {
        const hasChanges = res.totalElements !== this.totalElements
          || res.content.some(incoming => {
            const existing = this.questions.find(q => q.id === incoming.id);
            return !existing || existing.status !== incoming.status;
          });

        if (hasChanges) {
          this.questions = res.content;
          this.totalElements = res.totalElements;
          this.adminQuestionService.refreshPendingCount();
        }
      }
    });
  }

  private stopPolling(): void {
    this.pollSub?.unsubscribe();
    this.pollSub = null;
  }
}
