import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { ResumeService } from '../../services/resume.service';
import { formatResumeDate } from '../../resume-date';
import { Resume } from '../../../../core/models/resume.model';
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

  constructor(
    private resumeService: ResumeService,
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
        },
        error: () => {
          this.loadFailed = true;
          this.loading = false;
        }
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
