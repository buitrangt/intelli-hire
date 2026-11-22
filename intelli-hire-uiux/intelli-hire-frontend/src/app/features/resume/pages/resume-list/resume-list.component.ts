import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { catchError, forkJoin, of } from 'rxjs';
import { ResumeService } from '../../services/resume.service';
import { ResumeReviewService } from '../../services/resume-review.service';
import { formatResumeDate } from '../../resume-date';
import { Resume, ResumeStatus } from '../../../../core/models/resume.model';
import { ResumeStatusBadgeComponent } from '../../components/resume-status-badge/resume-status-badge.component';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import { ConfirmDialogComponent } from '../../../../shared/components/confirm-dialog/confirm-dialog.component';

@Component({
  selector: 'app-resume-list',
  standalone: true,
  imports: [
    RouterLink,
    MatDialogModule,
    ResumeStatusBadgeComponent,
    LoadingSpinnerComponent
  ],
  templateUrl: './resume-list.component.html',
  styleUrl: './resume-list.component.scss'
})
export class ResumeListComponent implements OnInit {
  private destroyRef = inject(DestroyRef);

  resumes: Resume[] = [];
  loading = false;
  loadFailed = false;
  /** Overall review score (0-10) by resume id; absent when the CV has not been reviewed yet. */
  reviewScores: Record<string, number> = {};

  constructor(
    private resumeService: ResumeService,
    private reviewService: ResumeReviewService,
    private dialog: MatDialog
  ) {}

  ngOnInit(): void {
    this.loadResumes();
  }

  loadResumes(): void {
    this.loading = true;
    this.loadFailed = false;
    this.resumeService.list()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: items => {
          this.resumes = items ?? [];
          this.loading = false;
          this.loadReviewScores();
        },
        error: () => {
          this.loadFailed = true;
          this.loading = false;
        }
      });
  }

  private loadReviewScores(): void {
    const parsed = this.resumes.filter(r => r.status === ResumeStatus.COMPLETED);
    if (!parsed.length) return;
    forkJoin(parsed.map(r => this.reviewService.get(r.id).pipe(catchError(() => of(null)))))
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(reviews => {
        const scores: Record<string, number> = {};
        reviews.forEach((review, i) => { if (review) scores[parsed[i].id] = review.overallScore; });
        this.reviewScores = scores;
      });
  }

  deleteResume(resume: Resume): void {
    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Xoá CV',
        confirmLabel: 'Xoá CV',
        message: `Xoá "${resume.title}"? Thao tác này không thể hoàn tác.`
      }
    });
    dialogRef.afterClosed().subscribe(confirmed => {
      if (confirmed) {
        this.resumeService.delete(resume.id).subscribe(() => this.loadResumes());
      }
    });
  }

  readonly formatDate = formatResumeDate;
}
