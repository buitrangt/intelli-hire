import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { catchError, forkJoin, of } from 'rxjs';
import { AuthService } from '../../../../core/services/auth.service';
import { ReportService } from '../../../reports/services/report.service';
import { InterviewService } from '../../../interviews/services/interview.service';
import { ResumeService } from '../../../resume/services/resume.service';
import { ReportSummary, SkillSummary, UserStatsResponse } from '../../../../core/models/report.model';
import { InterviewSession, SessionStatus } from '../../../../core/models/interview.model';
import { Resume } from '../../../../core/models/resume.model';
import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';

/** "Hôm nay": next step, headline numbers and recent activity, built only from existing report, interview and resume APIs. */
@Component({
  selector: 'app-home',
  standalone: true,
  imports: [RouterLink, DatePipe, ViLabelPipe, LoadingSpinnerComponent],
  templateUrl: './home.component.html',
  styleUrl: './home.component.scss'
})
export class HomeComponent implements OnInit {
  private destroyRef = inject(DestroyRef);

  loading = true;
  loadFailed = false;

  stats: UserStatsResponse | null = null;
  reports: ReportSummary[] = [];
  sessions: InterviewSession[] = [];
  resumes: Resume[] = [];

  readonly SessionStatus = SessionStatus;

  constructor(private auth: AuthService, private reportService: ReportService,
              private interviewService: InterviewService, private resumeService: ResumeService) {}

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading = true;
    this.loadFailed = false;
    // Each source degrades on its own so one slow service does not blank the page.
    forkJoin({
      stats: this.reportService.getStats().pipe(catchError(() => of(null))),
      history: this.reportService.getHistory(0, 30, 'COMPLETED').pipe(catchError(() => of(null))),
      sessions: this.interviewService.list(0, 5).pipe(catchError(() => of(null))),
      resumes: this.resumeService.list().pipe(catchError(() => of(null)))
    }).pipe(takeUntilDestroyed(this.destroyRef)).subscribe(({ stats, history, sessions, resumes }) => {
      this.stats = stats;
      this.reports = history?.content ?? [];
      this.sessions = sessions?.content ?? [];
      this.resumes = resumes ?? [];
      this.loadFailed = !stats && !history && !sessions && !resumes;
      this.loading = false;
    });
  }

  get username(): string { return this.auth.currentUser?.username ?? 'bạn'; }

  /** A session the user can still continue, newest first. */
  get openSession(): InterviewSession | undefined {
    return this.sessions.find(s => s.status === SessionStatus.ACTIVE || s.status === SessionStatus.CREATED);
  }

  get hasPractice(): boolean { return (this.stats?.total_sessions ?? 0) > 0; }

  get weakest(): SkillSummary | undefined { return this.stats?.weak_skills?.[0]; }

  /** Percent scores of completed reports, oldest first, for the trend line. */
  get trend(): number[] {
    return this.reports
      .filter(r => r.max_score > 0)
      .map(r => (r.total_score / r.max_score) * 100)
      .reverse();
  }

  get trendPoints(): string {
    const t = this.trend;
    if (t.length < 2) return '';
    return t.map((v, i) => `${(i / (t.length - 1)) * 100},${34 - (Math.min(v, 100) / 100) * 30 - 2}`).join(' ');
  }

  /** Consecutive days, ending today or yesterday, with at least one completed report. */
  get streak(): number {
    const days = new Set(this.reports.map(r => this.dayKey(new Date(r.created_at))));
    const cursor = new Date();
    if (!days.has(this.dayKey(cursor))) cursor.setDate(cursor.getDate() - 1);
    let count = 0;
    while (days.has(this.dayKey(cursor))) {
      count++;
      cursor.setDate(cursor.getDate() - 1);
    }
    return count;
  }

  scoreTone(percent: number): string {
    return percent >= 80 ? 'good' : percent >= 50 ? 'mid' : 'low';
  }

  percent(report: ReportSummary): number {
    return report.max_score > 0 ? Math.round((report.total_score / report.max_score) * 100) : 0;
  }

  private dayKey(d: Date): string {
    return `${d.getFullYear()}-${d.getMonth()}-${d.getDate()}`;
  }
}
