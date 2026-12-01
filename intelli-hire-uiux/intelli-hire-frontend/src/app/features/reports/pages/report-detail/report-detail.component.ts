import { Component, OnInit, DestroyRef, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Router } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { catchError, exhaustMap, of, retry, takeWhile, throwError, timer } from 'rxjs';
import { ReportService } from '../../services/report.service';
import { GradingService } from '../../../interviews/services/grading.service';
import { InterviewService } from '../../../interviews/services/interview.service';
import { GradingResultResponse } from '../../../../core/models/grading.model';
import { InterviewSessionDetail } from '../../../../core/models/interview.model';
import { AnswerResultComponent } from '../../../../shared/components/answer-result/answer-result.component';
import { ReportResponse, ReportRoadmapStep, ReportStatus } from '../../../../core/models/report.model';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';


import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
@Component({
  selector: 'app-report-detail',
  standalone: true,
  imports: [ViLabelPipe, CommonModule, LoadingSpinnerComponent, AnswerResultComponent],
  templateUrl: './report-detail.component.html',
  styleUrl: './report-detail.component.scss'
})
export class ReportDetailComponent implements OnInit {
  private destroyRef = inject(DestroyRef);

  report: ReportResponse | null = null;
  session: InterviewSessionDetail | null = null;
  answersByQuestion = new Map<string, string>();
  loading = false;
  requestingGeneration = false;
  generationError = '';
  generationRefreshFailed = false;
  roadmapSteps: ReportRoadmapStep[] = [];
  legacyRoadmap: [string, unknown][] = [];
  error = '';
  /** The detailed grade of each answer (sub-scores, improvements, model answer), by question id. */
  gradeByQuestion = new Map<string, GradingResultResponse>();

  get adminReport(): boolean {
    return this.route.snapshot.data['adminReport'] === true;
  }

  get sessionId(): string | null {
    return this.route.snapshot.paramMap.get('sessionId');
  }

  get generationInProgress(): boolean {
    return this.report?.generation_status === 'PENDING' || this.report?.generation_status === 'RUNNING';
  }

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private reportService: ReportService,
    private gradingService: GradingService,
    private interviewService: InterviewService
  ) {}

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    const sessionId = this.sessionId;
    if (!id && !sessionId) return;
    this.loading = true;
    let request = sessionId
      ? this.reportService.getBySessionId(sessionId)
      : this.adminReport ? this.reportService.getAdminReport(id!) : this.reportService.getById(id!);
    if (sessionId && this.route.snapshot.queryParamMap.get('waitForReport') === 'true') {
      // Grading can finish shortly before the report is saved.
      request = request.pipe(retry({
        count: 8,
        delay: error => this.isMissingReport(error) ? timer(2000) : throwError(() => error)
      }));
    }
    request.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: r => {
        this.setReport(r);
        this.loading = false;
        this.loadGrades(r.session_id);
        if (this.generationInProgress) this.watchGeneration();
      },
      error: (error: HttpErrorResponse) => {
        const sessionNumber = Number(sessionId);
        const reportMissing = this.isMissingReport(error);
        if (reportMissing && Number.isSafeInteger(sessionNumber) && sessionNumber > 0) {
          this.loadSession(sessionNumber);
          return;
        }
        this.loading = false;
        this.error = reportMissing ? 'Báo cáo này hiện không khả dụng.' : 'Không tải được báo cáo.';
      }
    });
  }

  private isMissingReport(error: HttpErrorResponse): boolean {
    return error.status === 404 && error.error?.error_code === 'RPT_001';
  }

  private loadSession(sessionId: number): void {
    this.interviewService.getDetail(sessionId).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: session => {
        this.session = session;
        this.answersByQuestion = new Map((session.answers ?? []).map(answer => [answer.question_id, answer.answer_text]));
        this.loading = false;
      },
      error: (error: HttpErrorResponse) => {
        this.loading = false;
        this.error = error.status === 404 ? 'Phiên phỏng vấn này hiện không khả dụng.' : 'Không tải được phiên phỏng vấn.';
      }
    });
  }

  /** The report keeps only a short comment per question; the detailed grade lives in the grading service. */
  private loadGrades(sessionId: string): void {
    this.gradingService.getBySessionId(sessionId).pipe(
      catchError(() => of(null)),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(grading => {
      this.gradeByQuestion = new Map((grading?.results ?? []).map(result => [result.question_id, result]));
    });
  }

  /** The detailed grade of a question when it has more than a comment (older answers do not). */
  detailedGrade(questionId: string): GradingResultResponse | null {
    const grade = this.gradeByQuestion.get(questionId);
    return grade && (grade.evaluation || grade.sample_answer) ? grade : null;
  }

  back(): void {
    this.router.navigate(this.adminReport ? ['/admin', 'reports'] : this.sessionId ? ['/interviews'] : ['/reports', 'history']);
  }

  regenerate(): void {
    if (!this.report || this.adminReport || this.generationInProgress || this.requestingGeneration) return;
    this.requestingGeneration = true;
    this.generationError = '';
    this.reportService.regenerate(this.report.id)
      .pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => {
        this.requestingGeneration = false;
        if (this.report) this.report = { ...this.report, generation_status: 'PENDING' };
        this.watchGeneration();
      },
      error: () => {
        this.requestingGeneration = false;
        this.generationError = 'Không gửi được yêu cầu tạo nội dung. Vui lòng thử lại.';
      }
    });
  }

  watchGeneration(): void {
    const id = this.report?.id;
    if (!id) return;
    this.generationRefreshFailed = false;
    timer(0, 2500).pipe(
      exhaustMap(() => (this.adminReport ? this.reportService.getAdminReport(id) : this.reportService.getById(id))
        .pipe(retry({ count: 2, delay: 2000 }))),
      takeWhile(report => report.generation_status === 'PENDING' || report.generation_status === 'RUNNING', true),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: report => this.setReport(report),
      error: () => { this.generationRefreshFailed = true; }
    });
  }

  getScorePercent(): number {
    if (!this.report?.max_score || this.report.max_score === 0) return 0;
    return this.report.total_score / this.report.max_score * 100;
  }

  getSkillPercent(score: number, maxScore: number): number {
    if (!maxScore || maxScore === 0) return 0;
    return score / maxScore * 100;
  }

  getStatusClass(status: ReportStatus): string {
    const map: Record<string, string> = {
      [ReportStatus.COMPLETED]: 'status-completed',
      [ReportStatus.PENDING]: 'status-pending',
      [ReportStatus.FAILED]: 'status-failed'
    };
    return map[status] ?? '';
  }

  private setReport(report: ReportResponse): void {
    this.report = report;
    this.roadmapSteps = [];
    this.legacyRoadmap = [];
    const roadmap = report.roadmap_json;
    if (!roadmap) return;
    if (Array.isArray(roadmap)) {
      this.legacyRoadmap = roadmap.map((item, index) => [`Bước ${index + 1}`, item]);
    } else if (typeof roadmap === 'object') {
      if ('version' in roadmap && roadmap.version === 1 && 'steps' in roadmap && Array.isArray(roadmap.steps)) {
        this.roadmapSteps = roadmap.steps.filter(this.isRoadmapStep);
      } else {
        this.legacyRoadmap = Object.entries(roadmap);
      }
    } else {
      this.legacyRoadmap = [['Lộ trình', roadmap]];
    }
  }

  private isRoadmapStep(value: unknown): value is ReportRoadmapStep {
    if (!value || typeof value !== 'object') return false;
    const step = value as Partial<ReportRoadmapStep>;
    return [step.skill, step.reason, step.exercise, step.success_criterion].every(field => typeof field === 'string');
  }

  legacyRoadmapText(value: unknown): string {
    return typeof value === 'string' ? value : JSON.stringify(value) ?? '';
  }
}
