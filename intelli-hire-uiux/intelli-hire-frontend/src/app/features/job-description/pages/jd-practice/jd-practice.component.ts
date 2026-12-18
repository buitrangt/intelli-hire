import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Router } from '@angular/router';
import { PracticeQuestion } from '../../../../core/models/job-description.model';
import { JdAnalysisService } from '../../services/jd-analysis.service';
import { JdPracticeService } from '../../services/jd-practice.service';
import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
import { describeJdError } from '../../job-description.utils';

type PracticeState = 'loading' | 'done' | 'error';

/** "Luyện ngay": practice questions for one completed JD analysis (plan phase 5; no interview session yet). */
@Component({
  selector: 'app-jd-practice',
  standalone: true,
  imports: [CommonModule, ViLabelPipe],
  templateUrl: './jd-practice.component.html',
  styleUrl: './jd-practice.component.scss'
})
export class JdPracticeComponent implements OnInit {
  private readonly destroyRef = inject(DestroyRef);

  analysisId = '';
  jobDescriptionId = '';
  count = 8;
  language = 'vi';
  state: PracticeState = 'loading';
  errorMessage = '';
  questions: PracticeQuestion[] = [];

  constructor(
    private route: ActivatedRoute,
    public router: Router,
    private practiceService: JdPracticeService,
    private analysisService: JdAnalysisService
  ) {}

  ngOnInit(): void {
    this.analysisId = this.route.snapshot.paramMap.get('analysisId') ?? '';
    const query = this.route.snapshot.queryParamMap;
    this.count = clampCount(Number(query.get('count') ?? 8));
    this.language = query.get('language') === 'en' ? 'en' : 'vi';
    this.analysisService.get(this.analysisId).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: a => (this.jobDescriptionId = a.jobDescriptionId),
      error: () => { /* only used for the back link */ }
    });
    this.generate();
  }

  get usedFallback(): boolean {
    return this.questions.some(q => q.fallback);
  }

  generate(): void {
    this.state = 'loading';
    this.errorMessage = '';
    this.practiceService.generate({ jdAnalysisId: this.analysisId, count: this.count, language: this.language })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: questions => {
          this.questions = questions ?? [];
          this.state = 'done';
        },
        error: (err: HttpErrorResponse) => {
          this.questions = [];
          this.state = 'error';
          this.errorMessage = describeJdError(err, 'Hiện chưa tạo được câu hỏi luyện tập. Vui lòng thử lại.');
        }
      });
  }

  back(): void {
    this.router.navigate(this.jobDescriptionId ? ['/job-descriptions', this.jobDescriptionId] : ['/job-descriptions']);
  }
}

export function clampCount(value: number): number {
  if (!Number.isFinite(value)) return 8;
  return Math.min(20, Math.max(1, Math.round(value)));
}
