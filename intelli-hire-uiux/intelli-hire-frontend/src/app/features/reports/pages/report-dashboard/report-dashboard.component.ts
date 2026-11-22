import { Component, OnInit, DestroyRef, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin } from 'rxjs';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { ReportService } from '../../services/report.service';
import { UserStatsResponse, UserProgressResponse } from '../../../../core/models/report.model';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';

@Component({
  selector: 'app-report-dashboard',
  standalone: true,
  imports: [CommonModule, LoadingSpinnerComponent, MatSnackBarModule],
  templateUrl: './report-dashboard.component.html',
  styleUrl: './report-dashboard.component.scss'
})
export class ReportDashboardComponent implements OnInit {
  private destroyRef = inject(DestroyRef);
  private snackBar = inject(MatSnackBar);

  stats: UserStatsResponse | null = null;
  progressList: UserProgressResponse[] = [];
  loading = false;
  loadFailed = false;

  constructor(
    private reportService: ReportService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.loadFailed = false;
    forkJoin({
      stats: this.reportService.getStats(),
      progress: this.reportService.getProgress()
    }).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: ({ stats, progress }) => {
        this.stats = stats;
        this.progressList = progress ?? [];
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.loadFailed = true;
        this.snackBar.open('Không tải được dữ liệu tổng quan', 'Đóng', { duration: 4000 });
      }
    });
  }

  goToHistory(): void {
    this.router.navigate(['/reports', 'history']);
  }

  goToInterviews(): void {
    this.router.navigate(['/interviews', 'create']);
  }

  formatScore(score: number): string {
    return score != null ? score.toFixed(1) : '0.0';
  }

  getScoreColor(score: number): string {
    if (score >= 80) return 'var(--success)';
    if (score >= 50) return 'var(--warning)';
    return 'var(--danger)';
  }

  /** stroke-dasharray for a ring of radius 50 filled to `percent` (0-100). */
  ringDash(percent: number): string {
    const circumference = 2 * Math.PI * 50;
    const filled = (Math.min(Math.max(percent, 0), 100) / 100) * circumference;
    return `${filled} ${circumference}`;
  }

  getTrendBarHeight(value: number, trend: number[]): number {
    const max = Math.max(...trend, 1);
    return (value / max) * 100;
  }
}
