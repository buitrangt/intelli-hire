import { Component, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { Subscription, interval } from 'rxjs';
import { switchMap, catchError } from 'rxjs/operators';
import { of } from 'rxjs';
import { InterviewWebSocketService } from '../../services/interview-websocket.service';
import { InterviewService } from '../../services/interview.service';
import { GradingService } from '../../services/grading.service';
import { AuthService } from '../../../../core/services/auth.service';
import { InterviewSessionDetail, QuestionMessage } from '../../../../core/models/interview.model';
import { GradingResponse } from '../../../../core/models/grading.model';
import { ConfirmDialogComponent } from '../../../../shared/components/confirm-dialog/confirm-dialog.component';
import { AnswerResultComponent } from '../../../../shared/components/answer-result/answer-result.component';

type RoomState = 'connecting' | 'ready' | 'question' | 'submitting' | 'feedback' | 'grading' | 'finished' | 'error';

const POLL_INTERVAL_MS = 3000;
const MAX_POLL_ATTEMPTS = 40; // 40 × 3s = 2 minutes timeout

@Component({
  selector: 'app-interview-room',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatProgressBarModule,
    MatDialogModule,
    AnswerResultComponent
  ],
  templateUrl: './interview-room.component.html',
  styleUrl: './interview-room.component.scss'
})
export class InterviewRoomComponent implements OnInit, OnDestroy {
  sessionId!: number;
  userId!: string;

  state: RoomState = 'connecting';
  currentQuestion: QuestionMessage | null = null;
  /** The grade of the answer just given, shown before the next question. */
  feedback: QuestionMessage | null = null;
  /** The candidate asked for the next question and the server has not answered yet. */
  advancing = false;
  session: InterviewSessionDetail | null = null;
  errorMessage = '';
  answerError = '';
  endingSession = false;

  gradingStatus: GradingResponse['status'] | null = null;
  gradingTotalQuestions = 0;

  answerForm: FormGroup;
  private subs = new Subscription();
  private pollSub: Subscription | null = null;
  private pollAttempts = 0;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private fb: FormBuilder,
    private wsService: InterviewWebSocketService,
    private interviewService: InterviewService,
    private gradingService: GradingService,
    private auth: AuthService,
    private dialog: MatDialog
  ) {
    this.answerForm = this.fb.group({
      answerText: ['', [Validators.required, Validators.maxLength(10000)]]
    });
  }

  ngOnInit(): void {
    this.sessionId = Number(this.route.snapshot.paramMap.get('id'));
    this.userId = String(this.auth.currentUser?.accountId ?? '');
    this.subs.add(this.interviewService.getDetail(this.sessionId).subscribe({
      next: session => { this.session = session; },
      error: () => {} // The room can still load questions over the socket.
    }));
    this.connectWebSocket();
  }

  private connectWebSocket(): void {
    this.state = 'connecting';

    this.subs.add(
      this.wsService.connected$.subscribe(connected => {
        if (connected) {
          this.state = 'ready';
        } else if (this.state === 'ready' || this.state === 'question' || this.state === 'submitting'
          || this.state === 'feedback') {
          this.state = 'error';
          this.errorMessage = 'Mất kết nối. Vui lòng kết thúc phiên và thử lại.';
        }
      })
    );

    this.subs.add(
      this.wsService.question$.subscribe(msg => {
        if (msg.type === 'SESSION_END') {
          this.advancing = false;
          this.startGradingPoll();
        } else if (msg.type === 'FEEDBACK') {
          this.feedback = msg;
          this.advancing = false;
          this.answerError = '';
          this.state = 'feedback';
        } else if (msg.type === 'QUESTION') {
          this.answerError = '';
          this.advancing = false;
          this.feedback = null;
          this.currentQuestion = msg;
          this.state = 'question';
          this.answerForm.reset();
        } else if (msg.type === 'ERROR') {
          if (this.state === 'feedback' && this.wsService.isConnected) {
            this.advancing = false;
            this.answerError = 'Không chuyển sang câu tiếp theo được. Hãy thử lại.';
          } else if (this.state === 'submitting' && this.wsService.isConnected) {
            this.state = 'question';
            this.answerError = msg.question_text || 'Không gửi được câu trả lời. Hãy thử lại.';
          } else {
            this.state = 'error';
            this.errorMessage = msg.question_text || 'Không thể tải câu hỏi.';
          }
        }
      })
    );

    this.subs.add(
      this.wsService.error$.subscribe(err => {
        if (this.state === 'grading' || this.state === 'finished') return;
        this.state = 'error';
        this.errorMessage = err;
      })
    );

    this.wsService.connect(this.sessionId, this.userId);
  }

  private startGradingPoll(): void {
    this.stopGradingPoll();
    this.errorMessage = '';
    this.state = 'grading';
    this.pollAttempts = 0;

    this.pollSub = interval(POLL_INTERVAL_MS).pipe(
      switchMap(() => this.gradingService.getBySessionId(String(this.sessionId)).pipe(
        catchError(() => of(null))
      ))
    ).subscribe(grading => {
      this.pollAttempts++;

      if (grading) {
        this.gradingStatus = grading.status;
        this.gradingTotalQuestions = grading.total_questions ?? 0;

        if (grading.status === 'COMPLETED') {
          this.stopGradingPoll();
          this.router.navigate(['/reports', 'session', this.sessionId]);
          return;
        }

        if (grading.status === 'FAILED') {
          this.stopGradingPoll();
          this.state = 'error';
          this.errorMessage = 'Chấm điểm thất bại. Vui lòng quay lại và liên hệ bộ phận hỗ trợ.';
          return;
        }
      }

      if (this.pollAttempts >= MAX_POLL_ATTEMPTS) {
        this.stopGradingPoll();
        this.state = 'finished';
      }
    });
  }

  private stopGradingPoll(): void {
    this.pollSub?.unsubscribe();
    this.pollSub = null;
  }

  startInterview(): void {
    this.wsService.startInterview(this.sessionId, this.userId);
  }

  submitAnswer(): void {
    if (this.state !== 'question' || this.endingSession || this.answerForm.invalid
      || !this.currentQuestion?.question_id || !this.wsService.isConnected) return;
    this.answerError = '';
    this.state = 'submitting';
    this.wsService.submitAnswer(
      this.sessionId,
      {
        question_id: this.currentQuestion.question_id!,
        answer_text: this.answerForm.value.answerText
      },
      this.userId
    );
  }

  /** Done reading the feedback: next question, or the final result after the last one. */
  goNext(): void {
    if (this.state !== 'feedback' || this.advancing || !this.feedback?.question_id
      || !this.wsService.isConnected) return;
    this.answerError = '';
    this.advancing = true;
    this.wsService.nextQuestion(this.sessionId, this.feedback.question_id, this.userId);
  }

  /** The interview is in English: the feedback stage speaks English too. */
  get isEnglish(): boolean {
    return (this.feedback?.evaluation?.language ?? this.session?.language) === 'en';
  }

  /** The answer just graded was the last question of the session. */
  get isLastQuestion(): boolean {
    return (this.feedback?.question_order ?? 0) >= (this.feedback?.total_questions ?? Number.MAX_SAFE_INTEGER);
  }

  endSession(): void {
    if (this.endingSession) return;
    const ref = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Kết thúc phiên',
        confirmLabel: 'Kết thúc phiên',
        message: 'Phiên sẽ kết thúc và bạn không thể gửi thêm câu trả lời.'
      }
    });
    this.subs.add(ref.afterClosed().subscribe(confirmed => {
      if (!confirmed || this.state === 'grading' || this.state === 'finished') return;
      this.endingSession = true;
      this.errorMessage = '';
      this.subs.add(this.interviewService.endSession(this.sessionId).subscribe({
        next: () => {
          this.endingSession = false;
          this.startGradingPoll();
        },
        error: () => {
          this.endingSession = false;
          this.errorMessage = 'Không thể kết thúc phiên. Hãy thử lại.';
        }
      }));
    }));
  }

  backToList(): void {
    this.router.navigate(['/interviews']);
  }

  viewResults(): void {
    this.router.navigate(['/reports', 'session', this.sessionId]);
  }

  /** One entry per question, for the segmented progress bar. */
  get stepList(): number[] {
    return Array.from({ length: this.currentQuestion?.total_questions ?? 0 });
  }

  /** Questions already answered (the current one counts once its feedback is shown). */
  get doneCount(): number {
    const order = this.currentQuestion?.question_order ?? 1;
    return Math.max(this.state === 'feedback' ? order : order - 1, 0);
  }

  get progress(): number {
    if (!this.currentQuestion) return 0;
    const total = this.currentQuestion.total_questions ?? 1;
    const current = this.currentQuestion.question_order ?? 0;
    return (current / total) * 100;
  }

  ngOnDestroy(): void {
    this.subs.unsubscribe();
    this.wsService.disconnect();
    this.stopGradingPoll();
  }
}
