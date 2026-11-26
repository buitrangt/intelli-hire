import { Component, OnInit, DestroyRef, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { catchError, of, retry, timer } from 'rxjs';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { ReportService } from '../../services/report.service';
import { GradingService } from '../../../interviews/services/grading.service';
import { GradingResultResponse } from '../../../../core/models/grading.model';
import { AnswerResultComponent } from '../../../../shared/components/answer-result/answer-result.component';
import { ReportResponse, ReportStatus } from '../../../../core/models/report.model';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';


import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
@Component({
  selector: 'app-report-detail',
  standalone: true,
  imports: [ViLabelPipe, CommonModule, LoadingSpinnerComponent, MatSnackBarModule, AnswerResultComponent],
  templateUrl: './report-detail.component.html',
  styleUrl: './report-detail.component.scss'
})
export class ReportDetailComponent implements OnInit {
  private destroyRef = inject(DestroyRef);
  private snackBar = inject(MatSnackBar);

  report: ReportResponse | null = null;
  loading = false;
  regenerating = false;
  error = '';
  /** The detailed grade of each answer (sub-scores, improvements, model answer), by question id. */
  gradeByQuestion = new Map<string, GradingResultResponse>();

  get adminReport(): boolean {
    return this.route.snapshot.data['adminReport'] === true;
  }

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private reportService: ReportService,
    private gradingService: GradingService
  ) {}

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    const sessionId = this.route.snapshot.paramMap.get('sessionId');
    if (!id && !sessionId) return;
    this.loading = true;
    // By session: the report is built asynchronously after grading, so retry briefly until it exists.
    const request = sessionId
      ? this.reportService.getBySessionId(sessionId).pipe(retry({ count: 8, delay: () => timer(2000) }))
      : this.adminReport ? this.reportService.getAdminReport(id!) : this.reportService.getById(id!);
    request.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: r => { this.report = r; this.loading = false; this.loadGrades(r.session_id); },
      error: () => {
        this.loading = false;
        this.error = 'Không tải được báo cáo.';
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
    this.router.navigate(this.adminReport ? ['/admin', 'reports'] : ['/reports', 'history']);
  }

  regenerateRoadmap(): void {
    if (!this.report || this.adminReport) return;
    this.regenerating = true;
    this.reportService.regenerateRoadmap(this.report.id, this.report.roadmap_json)
      .pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: r => {
        this.report = r;
        this.regenerating = false;
        this.snackBar.open('Đã tạo lại lộ trình', 'Đóng', { duration: 3000 });
      },
      error: () => {
        this.regenerating = false;
        this.snackBar.open('Không tạo lại được lộ trình', 'Đóng', { duration: 4000 });
      }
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

  getRoadmapEntries(): [string, any][] {
    if (!this.report?.roadmap_json) return [];
    if (typeof this.report.roadmap_json === 'object' && !Array.isArray(this.report.roadmap_json)) {
      return Object.entries(this.report.roadmap_json);
    }
    if (Array.isArray(this.report.roadmap_json)) {
      return this.report.roadmap_json.map((item, i) => [`Bước ${i + 1}`, item]);
    }
    return [['Lộ trình', this.report.roadmap_json]];
  }
}
