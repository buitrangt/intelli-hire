import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { MatTabsModule } from '@angular/material/tabs';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { ResumeService } from '../../services/resume.service';
import { formatResumeDate } from '../../resume-date';
import { Resume, ResumeStatus } from '../../../../core/models/resume.model';
import { ResumeSkillProfileService } from '../../../skill-profile/services/resume-skill-profile.service';
import { ResumeSkillProfile } from '../../../../core/models/skill.model';
import { ResumeStatusBadgeComponent } from '../../components/resume-status-badge/resume-status-badge.component';
import { ParseJobStatusComponent } from '../../../parse-job/components/parse-job-status/parse-job-status.component';
import { ParseJobService } from '../../../parse-job/services/parse-job.service';
import { JobStatus, ParseJob } from '../../../../core/models/parse-job.model';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import { ConfirmDialogComponent } from '../../../../shared/components/confirm-dialog/confirm-dialog.component';
import { FileUploadComponent } from '../../../file/components/file-upload/file-upload.component';
import { ContactFormComponent } from '../../../contact/components/contact-form/contact-form.component';
import { ExperienceListComponent } from '../../../experience/components/experience-list/experience-list.component';
import { EducationListComponent } from '../../../education/components/education-list/education-list.component';
import { ResumeSkillListComponent } from '../../../resume-skills/components/resume-skill-list/resume-skill-list.component';
import { SkillProfileCardComponent } from '../../../skill-profile/components/skill-profile-card/skill-profile-card.component';
import { CvReviewComponent } from '../../components/cv-review/cv-review.component';

@Component({
  selector: 'app-resume-detail',
  standalone: true,
  imports: [
    CommonModule,
    MatTabsModule,
    MatButtonModule,
    MatIconModule,
    MatDialogModule,
    ResumeStatusBadgeComponent,
    ParseJobStatusComponent,
    LoadingSpinnerComponent,
    FileUploadComponent,
    ContactFormComponent,
    ExperienceListComponent,
    EducationListComponent,
    ResumeSkillListComponent,
    SkillProfileCardComponent,
    CvReviewComponent
  ],
  templateUrl: './resume-detail.component.html',
  styleUrl: './resume-detail.component.scss'
})
export class ResumeDetailComponent implements OnInit {
  private destroyRef = inject(DestroyRef);

  resume: Resume | null = null;
  profile: ResumeSkillProfile | null = null;
  loading = false;
  jobId: string | null = null;
  detailsReady = true;
  reprocessing = false;
  jobActive = false;
  jobError = '';
  selectedTabIndex = 0;

  readonly ResumeStatus = ResumeStatus;

  constructor(
    private route: ActivatedRoute,
    public router: Router,
    private resumeService: ResumeService,
    private skillProfileService: ResumeSkillProfileService,
    private parseJobService: ParseJobService,
    private dialog: MatDialog
  ) {}

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id')!;
    this.jobId = this.route.snapshot.queryParamMap.get('jobId');
    this.loadResume(id);
    if (!this.jobId) this.loadParseJob(id);
  }

  loadResume(id: string, refreshTabs = false): void {
    this.loading = true;
    this.resumeService.getById(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: r => {
          this.resume = r;
          this.loading = false;
          this.loadSkillProfile(id);
          if (refreshTabs) {
            this.detailsReady = false;
            setTimeout(() => { this.detailsReady = true; });
          }
        },
        error: () => { this.loading = false; this.router.navigate(['/resumes']); }
      });
  }

  loadSkillProfile(id: string): void {
    this.skillProfileService.get(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: p => { this.profile = p; },
        error: () => { this.profile = null; }
      });
  }

  onJobSettled(job: ParseJob): void {
    const refresh = this.jobActive || this.resume?.status === ResumeStatus.PARSING;
    this.jobActive = false;
    if (refresh) this.loadResume(job.resumeId, job.status === JobStatus.SUCCEEDED);
  }

  onMonitoringFailed(): void {
    this.jobActive = false;
    this.jobError = 'Không thể tải tiến trình phân tích CV.';
  }

  private loadParseJob(resumeId: string): void {
    this.jobError = '';
    this.parseJobService.getByResume(resumeId).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: job => this.trackJob(job),
      error: err => { if (err.status !== 404) this.onMonitoringFailed(); }
    });
  }

  private trackJob(job: ParseJob): void {
    this.jobId = job.id;
    this.jobActive = job.status === JobStatus.QUEUED || job.status === JobStatus.RUNNING;
  }

  reprocess(): void {
    if (!this.resume || this.reprocessing || this.isParsing) return;
    this.reprocessing = true;
    this.jobId = null;
    this.jobError = '';
    this.parseJobService.reparse(this.resume.id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: job => {
        this.trackJob(job);
        this.reprocessing = false;
      },
      error: err => {
        this.reprocessing = false;
        this.jobError = err.status === 404 ? 'Hãy tải tệp CV lên trước khi phân tích lại.' : 'Không thể phân tích lại CV.';
      }
    });
  }

  onFileUploaded(): void {
    if (!this.resume) return;
    this.jobId = null;
    this.loadParseJob(this.resume.id);
    this.loadResume(this.resume.id);
  }

  deleteResume(): void {
    if (!this.resume) return;
    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Xoá CV',
        message: `Xoá "${this.resume.title}"? Thao tác này không thể hoàn tác.`
      }
    });
    dialogRef.afterClosed().subscribe(confirmed => {
      if (confirmed) {
        this.resumeService.delete(this.resume!.id).subscribe(() => {
          this.router.navigate(['/resumes']);
        });
      }
    });
  }

  formatDate(date: string): string {
    return formatResumeDate(date, {
      year: 'numeric', month: 'long', day: 'numeric',
      hour: '2-digit', minute: '2-digit'
    });
  }

  get isParsing(): boolean {
    return this.jobActive || this.resume?.status === ResumeStatus.PARSING;
  }
}
