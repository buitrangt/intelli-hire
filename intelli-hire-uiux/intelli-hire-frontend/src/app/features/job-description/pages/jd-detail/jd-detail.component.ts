import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Subscription } from 'rxjs';
import { JdAnalysis, JobDescription, PracticeItem } from '../../../../core/models/job-description.model';
import { Resume } from '../../../../core/models/resume.model';
import { ResumeService } from '../../../resume/services/resume.service';
import { JobDescriptionService } from '../../services/job-description.service';
import { AnalysisTimeoutError, JdAnalysisService, isAnalysisDone } from '../../services/jd-analysis.service';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
import { describeJdError, scoreClass } from '../../job-description.utils';

/** none: never analysed; waiting: QUEUED/RUNNING being polled; timeout: still running after ~2 min. */
type AnalysisState = 'none' | 'waiting' | 'done' | 'failed' | 'timeout';

@Component({
  selector: 'app-jd-detail',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    LoadingSpinnerComponent,
    ViLabelPipe
  ],
  templateUrl: './jd-detail.component.html',
  styleUrl: './jd-detail.component.scss'
})
export class JdDetailComponent implements OnInit {
  private readonly destroyRef = inject(DestroyRef);
  private analysisPoll?: Subscription;
  private jdPoll?: Subscription;

  readonly scoreClass = scoreClass;
  readonly languageOptions = [
    { value: 'vi', label: 'Tiếng Việt' },
    { value: 'en', label: 'Tiếng Anh' }
  ];

  jdId = '';
  jd: JobDescription | null = null;
  loading = true;
  jdError = '';
  showText = false;

  resumes: Resume[] = [];
  resumeId = '';
  analysis: JdAnalysis | null = null;
  analysisState: AnalysisState = 'none';
  analysisError = '';
  starting = false;

  questionCount = 8;
  language = 'vi';

  constructor(
    private route: ActivatedRoute,
    public router: Router,
    private jdService: JobDescriptionService,
    private analysisService: JdAnalysisService,
    private resumeService: ResumeService
  ) {}

  ngOnInit(): void {
    this.jdId = this.route.snapshot.paramMap.get('id') ?? '';
    this.loadJd();
    this.resumeService.list().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: items => {
        this.resumes = items ?? [];
        if (!this.resumeId && this.resumes.length === 1) {
          this.resumeId = this.resumes[0].id;
        }
      },
      error: () => { this.resumes = []; }
    });
    this.loadLatestAnalysis();
  }

  get parsed(): boolean {
    return this.jd?.status === 'PARSED';
  }

  get parsing(): boolean {
    return this.jd?.status === 'UPLOADED' || this.jd?.status === 'PARSING';
  }

  get canAnalyze(): boolean {
    return this.parsed && !!this.resumeId && !this.starting && this.analysisState !== 'waiting';
  }

  get canPractice(): boolean {
    return this.analysisState === 'done' && this.questionCount >= 1 && this.questionCount <= 20;
  }

  get sortedPlan(): PracticeItem[] {
    return [...(this.analysis?.practicePlan ?? [])].sort((a, b) => a.priority - b.priority);
  }

  get analysedResumeTitle(): string {
    return this.resumes.find(r => r.id === this.analysis?.resumeId)?.title ?? '';
  }

  loadJd(): void {
    this.loading = true;
    this.jdService.get(this.jdId).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: jd => {
        this.jd = jd;
        this.loading = false;
        if (this.parsing) {
          this.watchParse();
        }
      },
      error: (err: HttpErrorResponse) => {
        this.loading = false;
        this.jdError = err.status === 404 ? 'Không tìm thấy JD.' : 'Không thể tải JD.';
      }
    });
  }

  reparse(): void {
    this.jdService.reparse(this.jdId).subscribe({
      next: jd => {
        this.jd = jd;
        this.watchParse();
      },
      error: (err: HttpErrorResponse) => { this.jdError = describeJdError(err, 'Không thể đọc lại JD.'); }
    });
  }

  analyze(): void {
    if (!this.canAnalyze) {
      return;
    }
    this.starting = true;
    this.analysisError = '';
    this.analysisService.create(this.jdId, this.resumeId).subscribe({
      next: analysis => {
        this.starting = false;
        this.watchAnalysis(analysis);
      },
      error: (err: HttpErrorResponse) => {
        this.starting = false;
        this.analysisError = describeJdError(err, 'Không thể bắt đầu phân tích. Vui lòng thử lại.');
      }
    });
  }

  /** After a timeout the analysis may still finish: look again without starting a new one. */
  checkAgain(): void {
    if (this.analysis) {
      this.watchAnalysis(this.analysis);
    }
  }

  practice(): void {
    if (!this.canPractice || !this.analysis) {
      return;
    }
    this.router.navigate(['/interviews', 'create'], {
      queryParams: {
        resume_id: this.analysis.resumeId,
        jd_analysis_id: this.analysis.id,
        count: this.questionCount,
        language: this.language
      }
    });
  }

  private loadLatestAnalysis(): void {
    this.analysisService.listForJobDescription(this.jdId).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: list => {
        const latest = list?.[0];
        if (!latest) {
          return;
        }
        this.resumeId = this.resumeId || latest.resumeId;
        if (isAnalysisDone(latest)) {
          this.show(latest);
        } else {
          this.watchAnalysis(latest);
        }
      },
      error: () => { /* no history to show */ }
    });
  }

  private watchParse(): void {
    this.jdPoll?.unsubscribe();
    this.jdPoll = this.jdService.pollUntilParsed(this.jdId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: jd => (this.jd = jd), error: () => { /* the page keeps the last state */ } });
  }

  private watchAnalysis(start: JdAnalysis): void {
    this.analysis = start;
    this.analysisState = 'waiting';
    this.analysisError = '';
    this.analysisPoll?.unsubscribe();
    this.analysisPoll = this.analysisService.poll(start.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: a => {
          this.analysis = a;
          if (isAnalysisDone(a)) {
            this.show(a);
          }
        },
        error: err => {
          this.analysisState = err instanceof AnalysisTimeoutError ? 'timeout' : 'failed';
          this.analysisError = err instanceof AnalysisTimeoutError
            ? 'Phân tích lâu hơn dự kiến. Bạn có thể kiểm tra lại sau ít phút.'
            : 'Không thể tải kết quả phân tích.';
        },
        complete: () => {
          // The last tick can be skipped while a slow request is still open: treat it as a timeout.
          if (this.analysisState === 'waiting') {
            this.analysisState = 'timeout';
            this.analysisError = 'Phân tích lâu hơn dự kiến. Bạn có thể kiểm tra lại sau ít phút.';
          }
        }
      });
  }

  private show(a: JdAnalysis): void {
    this.analysis = a;
    if (a.status === 'COMPLETED') {
      this.analysisState = 'done';
    } else {
      this.analysisState = 'failed';
      this.analysisError = a.errorMessage
        ? `AI phân tích thất bại: ${a.errorMessage}`
        : 'AI phân tích thất bại. Vui lòng thử lại.';
    }
  }
}
