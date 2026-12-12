import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { catchError, forkJoin, map, merge, of, switchMap, tap } from 'rxjs';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { MatSelectModule } from '@angular/material/select';
import { MatSliderModule } from '@angular/material/slider';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { InterviewService } from '../../services/interview.service';
import { ResumeService } from '../../../resume/services/resume.service';
import { QuestionTaxonomyService } from '../../../questions/services/question-taxonomy.service';
import { QuestionBankService } from '../../../questions/services/question-bank.service';
import { QUESTION_TYPE_OPTIONS, formatQuestionType } from '../../../questions/questions.utils';
import { DifficultyLevelResponse, QuestionType, TopicResponse } from '../../../../core/models/question.model';
import { JdAnalysisService } from '../../../job-description/services/jd-analysis.service';
import { CompletedJdAnalysis } from '../../../../core/models/job-description.model';
import { CreateSessionRequest, Difficulty } from '../../../../core/models/interview.model';
import { Resume, ResumeStatus } from '../../../../core/models/resume.model';
import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';

type QuestionSource = 'bank' | 'resume';

@Component({
  selector: 'app-interview-create',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatSelectModule,
    MatSliderModule,
    MatSnackBarModule,
    LoadingSpinnerComponent,
    ViLabelPipe
  ],
  templateUrl: './interview-create.component.html',
  styleUrl: './interview-create.component.scss'
})
export class InterviewCreateComponent implements OnInit {
  private destroyRef = inject(DestroyRef);
  form: FormGroup;
  saving = false;
  loadingResumes = false;
  questionSource: QuestionSource = 'bank';
  resumes: Resume[] = [];
  jdAnalyses: CompletedJdAnalysis[] = [];
  loadingJd = false;
  /** Topics of the question bank; the bank source picks one instead of typing a name. */
  topics: TopicResponse[] = [];
  loadingTopics = false;
  /** Approved questions per topic id (undefined until counted); labels the topics and disables the empty ones. */
  topicCounts: Record<string, number> = {};
  /** False while loadTopicCounts() is still in flight: blocks submit so a user can't race past the empty-topic filter. */
  topicCountsLoaded = false;
  /** Approved questions per question type of the chosen topic; null while unknown. */
  typeCounts: Record<string, number> | null = null;
  loadingCount = false;
  /** JD analysis to select once the CV's list has loaded (set when arriving from "Luyện ngay"). */
  private pendingJdAnalysisId = '';

  /** Difficulty levels of the question bank (the ones set when a question is created), easiest first. */
  difficulties: DifficultyLevelResponse[] = [];
  /** Approved questions per difficulty id for the chosen topic and type; null while unknown. */
  difficultyCounts: Record<string, number> | null = null;

  /** Question types of the bank (the ones chosen when a question is created), plus "any". */
  readonly bankQuestionTypes = [
    { value: '', label: 'Tất cả loại' },
    ...QUESTION_TYPE_OPTIONS.map(t => ({ value: t as string, label: formatQuestionType(t) }))
  ];

  readonly questionTypes = [
    { value: 'technical', label: 'Kỹ thuật' },
    { value: 'behavioral', label: 'Hành vi' },
    { value: 'mixed', label: 'Kết hợp' }
  ];

  readonly languages = [
    { value: 'English', label: 'Tiếng Anh' },
    { value: 'Vietnamese', label: 'Tiếng Việt' }
  ];

  constructor(
    private fb: FormBuilder,
    private interviewService: InterviewService,
    private resumeService: ResumeService,
    private jdAnalysisService: JdAnalysisService,
    private taxonomyService: QuestionTaxonomyService,
    private questionBankService: QuestionBankService,
    private router: Router,
    private route: ActivatedRoute,
    private snackBar: MatSnackBar
  ) {
    this.form = this.fb.group({
      // Bank fields
      topic_id: ['', [Validators.required]],
      bank_question_type: [''],
      difficulty_id: [''],
      // Resume fields
      resume_id: [''],
      jd_analysis_id: [''],
      question_type: ['technical'],
      language: ['English'],
      // Common
      question_count: [5, [Validators.required, Validators.min(1), Validators.max(20)]]
    });

    // How many questions the chosen topic has per type: labels the types, disables the empty ones, caps the slider.
    this.form.get('topic_id')!.valueChanges.pipe(
      tap(topicId => {
        this.typeCounts = null;
        this.loadingCount = !!topicId;
      }),
      switchMap(topicId => {
        if (!topicId) { return of<Record<string, number> | null>(null); }
        return forkJoin(QUESTION_TYPE_OPTIONS.map(type =>
          this.questionBankService.search({ topicId, type, size: 1 }).pipe(map(page => page.totalElements))
        )).pipe(
          map(totals => Object.fromEntries(QUESTION_TYPE_OPTIONS.map((type, i) => [type, totals[i]]))),
          catchError(() => of<Record<string, number> | null>(null))
        );
      }),
      takeUntilDestroyed()
    ).subscribe(counts => {
      this.typeCounts = counts;
      this.loadingCount = false;
      const type = this.form.get('bank_question_type')!.value as string;
      if (type && counts && !counts[type]) {
        this.form.get('bank_question_type')!.setValue('');
      }
      this.clampQuestionCount();
    });
    this.form.get('bank_question_type')!.valueChanges.pipe(takeUntilDestroyed())
      .subscribe(() => this.clampQuestionCount());

    // How many questions each difficulty has for the chosen topic and type: hides the empty levels.
    merge(this.form.get('topic_id')!.valueChanges, this.form.get('bank_question_type')!.valueChanges).pipe(
      tap(() => { this.difficultyCounts = null; }),
      switchMap(() => {
        const topicId = this.form.get('topic_id')!.value as string;
        const type = this.form.get('bank_question_type')!.value as QuestionType | '';
        if (!topicId || !this.difficulties.length) { return of<Record<string, number> | null>(null); }
        return forkJoin(this.difficulties.map(d =>
          this.questionBankService.search({ topicId, difficultyId: d.id, ...(type ? { type } : {}), size: 1 })
            .pipe(map(page => page.totalElements))
        )).pipe(
          map(totals => Object.fromEntries(this.difficulties.map((d, i) => [d.id, totals[i]]))),
          catchError(() => of<Record<string, number> | null>(null))
        );
      }),
      takeUntilDestroyed()
    ).subscribe(counts => {
      this.difficultyCounts = counts;
      const id = this.form.get('difficulty_id')!.value as string;
      if (id && counts && !counts[id]) { this.form.get('difficulty_id')!.setValue(''); }
      this.clampQuestionCount();
    });
    this.form.get('difficulty_id')!.valueChanges.pipe(takeUntilDestroyed())
      .subscribe(() => this.clampQuestionCount());

    // Changing the CV drops the chosen JD and lists the JDs already analysed with that CV.
    this.form.get('resume_id')!.valueChanges.pipe(
      tap(() => {
        this.form.get('jd_analysis_id')!.setValue('', { emitEvent: false });
        this.jdAnalyses = [];
      }),
      switchMap(resumeId => {
        if (!resumeId) { this.loadingJd = false; return of<CompletedJdAnalysis[]>([]); }
        this.loadingJd = true;
        return this.jdAnalysisService.listCompletedForResume(resumeId).pipe(
          catchError(() => of<CompletedJdAnalysis[]>([]))
        );
      }),
      takeUntilDestroyed()
    ).subscribe(list => {
      this.jdAnalyses = list;
      this.loadingJd = false;
      if (this.pendingJdAnalysisId) {
        if (list.some(a => a.analysisId === this.pendingJdAnalysisId)) {
          this.form.get('jd_analysis_id')!.setValue(this.pendingJdAnalysisId, { emitEvent: false });
        }
        this.pendingJdAnalysisId = '';
      }
    });
  }

  ngOnInit(): void {
    this.loadResumes();
    this.loadTopics();
    this.loadDifficulties();
    this.prefillFromQuery();
  }

  /** "Luyện ngay" on a JD links here with the CV, the analysed JD, count and language already chosen. */
  private prefillFromQuery(): void {
    const query = this.route.snapshot.queryParamMap;
    const resumeId = query.get('resume_id');
    if (!resumeId) { return; }
    this.setSource('resume');
    this.pendingJdAnalysisId = query.get('jd_analysis_id') ?? '';
    const count = Number(query.get('count'));
    this.form.patchValue({
      ...(Number.isFinite(count) && count >= 1 && count <= 20 ? { question_count: Math.round(count) } : {}),
      ...(query.get('language') === 'vi' ? { language: 'Vietnamese' } : query.get('language') === 'en' ? { language: 'English' } : {})
    });
    this.form.get('resume_id')!.setValue(resumeId);
  }

  private loadTopics(): void {
    this.loadingTopics = true;
    this.taxonomyService.getTopics().subscribe({
      next: topics => {
        this.topics = [...topics]
          .filter(t => t.is_active !== false)
          .sort((a, b) => a.order - b.order || a.name.localeCompare(b.name));
        this.loadingTopics = false;
        this.loadTopicCounts();
      },
      error: () => { this.loadingTopics = false; }
    });
  }

  private loadDifficulties(): void {
    this.taxonomyService.getDifficulties().pipe(
      catchError(() => of<DifficultyLevelResponse[]>([])),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(list => {
      this.difficulties = [...list].sort((a, b) => a.weight - b.weight);
    });
  }

  /** Difficulty levels the chosen topic/type has questions of (every level while the counts are unknown). */
  get visibleDifficulties(): DifficultyLevelResponse[] {
    return this.difficulties.filter(d => !this.difficultyCounts || this.difficultyCounts[d.id] !== 0);
  }

  private loadTopicCounts(): void {
    if (!this.topics.length) { this.topicCountsLoaded = true; return; }
    forkJoin(this.topics.map(t =>
      this.questionBankService.search({ topicId: t.id, size: 1 }).pipe(map(page => page.totalElements))
    )).pipe(
      catchError(() => of<number[] | null>(null)),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(totals => {
      this.topicCountsLoaded = true;
      if (!totals) { return; }
      this.topicCounts = Object.fromEntries(this.topics.map((t, i) => [t.id, totals[i]]));
      // The chosen topic may have just turned out empty: drop it so bankEmpty/visibleTopics catch it.
      const topicId = this.form.get('topic_id')!.value as string;
      if (topicId && this.topicCounts[topicId] === 0) {
        this.form.get('topic_id')!.setValue('');
      }
    });
  }

  /** Topics that have at least one approved question (all of them while the counts are unknown). */
  get visibleTopics(): TopicResponse[] {
    return this.topics.filter(t => this.topicCounts[t.id] !== 0);
  }

  /** Question types the chosen topic has questions of, plus "all" (every type while unknown). */
  get visibleTypes(): { value: string; label: string }[] {
    return this.bankQuestionTypes.filter(t => this.typeOptionCount(t.value) !== 0);
  }

  /** Questions of the chosen topic for a type option ('' = any type); null while unknown. */
  typeOptionCount(type: string): number | null {
    if (!this.typeCounts) { return null; }
    return type
      ? (this.typeCounts[type] ?? 0)
      : Object.values(this.typeCounts).reduce((sum, n) => sum + n, 0);
  }

  /** Approved questions matching the chosen topic and type; null while unknown. */
  get availableCount(): number | null {
    // Read the control, not form.value: the latter is still stale while valueChanges is emitting.
    const difficultyId = this.form.get('difficulty_id')!.value as string;
    if (difficultyId && this.difficultyCounts) { return this.difficultyCounts[difficultyId] ?? 0; }
    return this.typeOptionCount((this.form.get('bank_question_type')!.value as string) ?? '');
  }

  private clampQuestionCount(): void {
    const max = this.maxQuestions;
    if ((this.form.get('question_count')!.value as number) > max) {
      this.form.get('question_count')!.setValue(max);
    }
  }

  /** Slider ceiling: 20, or fewer when the bank holds fewer matching questions. */
  get maxQuestions(): number {
    return this.questionSource === 'bank' && this.availableCount != null && this.availableCount > 0
      ? Math.min(20, this.availableCount)
      : 20;
  }

  /** Bank source with a topic/type that has no approved question: nothing to ask. */
  get bankEmpty(): boolean {
    return this.questionSource === 'bank' && !!this.form.get('topic_id')!.value && !this.loadingCount && this.availableCount === 0;
  }

  /** Blocks submit while the bank source hasn't yet confirmed its topic counts: closes the race with loadTopicCounts(). */
  get bankCountsPending(): boolean {
    return this.questionSource === 'bank' && !this.topicCountsLoaded;
  }

  private loadResumes(): void {
    this.loadingResumes = true;
    this.resumeService.list().subscribe({
      next: (resumes) => {
        this.resumes = resumes.filter(r => r.status === ResumeStatus.COMPLETED);
        this.loadingResumes = false;
      },
      error: () => { this.loadingResumes = false; }
    });
  }

  setSource(source: QuestionSource): void {
    this.questionSource = source;
    const topicCtrl = this.form.get('topic_id')!;
    const resumeCtrl = this.form.get('resume_id')!;

    if (source === 'bank') {
      topicCtrl.setValidators([Validators.required]);
      resumeCtrl.clearValidators();
    } else {
      topicCtrl.clearValidators();
      resumeCtrl.setValidators([Validators.required]);
    }
    topicCtrl.updateValueAndValidity();
    resumeCtrl.updateValueAndValidity();
  }

  submit(): void {
    if (this.form.invalid || this.bankEmpty || this.bankCountsPending) { this.form.markAllAsTouched(); return; }
    this.saving = true;
    const v = this.form.value;

    let request: CreateSessionRequest;

    if (this.questionSource === 'bank') {
      const topic = this.topics.find(t => t.id === v.topic_id);
      request = {
        topic: topic?.name ?? '',
        topic_id: v.topic_id,
        ...(v.difficulty_id ? { difficulty_id: v.difficulty_id, difficulty: this.sessionLevel(v.difficulty_id) } : {}),
        question_source: 'bank',
        ...(v.bank_question_type ? { question_type: v.bank_question_type } : {}),
        question_count: v.question_count
      };
    } else {
      const selectedResume = this.resumes.find(r => r.id === v.resume_id);
      request = {
        topic: selectedResume?.title ?? '',
        question_source: 'resume',
        resume_id: v.resume_id,
        ...(v.jd_analysis_id ? { jd_analysis_id: v.jd_analysis_id } : {}),
        question_type: v.question_type,
        language: v.language,
        question_count: v.question_count
      };
    }

    this.interviewService.create(request).subscribe({
      next: session => {
        this.saving = false;
        this.router.navigate(['/interviews', session.id, 'room']);
      },
      error: (err) => {
        this.saving = false;
        // Topic/type turned out empty between loading and submit (e.g. another tab just drained it): no stack trace, just tell them.
        const msg = err?.error?.error_code === 'INT_004'
          ? 'Chủ đề hoặc loại câu hỏi này chưa có câu hỏi nào. Vui lòng chọn chủ đề hoặc loại khác.'
          : err?.error?.errors?.[0]?.message ?? err?.error?.message ?? 'Không tạo được phiên phỏng vấn. Vui lòng kiểm tra dịch vụ phỏng vấn đang chạy.';
        this.snackBar.open(msg, 'Đóng', { duration: 5000 });
        if (err?.error?.error_code === 'INT_004') {
          this.loadTopicCounts();
        }
      }
    });
  }

  /** The session's level label (junior/mid/senior) for a bank difficulty: EASY, MEDIUM or HARD. */
  private sessionLevel(difficultyId: string): Difficulty | undefined {
    const name = this.difficulties.find(d => d.id === difficultyId)?.name.toUpperCase();
    return name === 'EASY' ? Difficulty.JUNIOR : name === 'MEDIUM' ? Difficulty.MID : name === 'HARD' ? Difficulty.SENIOR : undefined;
  }

  cancel(): void {
    this.router.navigate(['/interviews']);
  }
}
