import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { InterviewService } from '../../services/interview.service';
import { InterviewSessionDetail, SessionStatus } from '../../../../core/models/interview.model';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';

import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
@Component({
  selector: 'app-interview-detail',
  standalone: true,
  imports: [ViLabelPipe, 
    CommonModule,
    LoadingSpinnerComponent
  ],
  templateUrl: './interview-detail.component.html',
  styleUrl: './interview-detail.component.scss'
})
export class InterviewDetailComponent implements OnInit {
  session: InterviewSessionDetail | null = null;
  loading = false;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private interviewService: InterviewService
  ) {}

  ngOnInit(): void {
    const sessionId = Number(this.route.snapshot.paramMap.get('id'));
    this.loading = true;
    this.interviewService.getDetail(sessionId).subscribe({
      next: s => {
        this.session = s;
        this.loading = false;
      },
      error: () => { this.loading = false; }
    });
  }

  getAnswerForQuestion(questionId: string): string {
    return this.session?.answers.find(a => a.question_id === questionId)?.answer_text ?? '—';
  }

  getStatusClass(status: string): string {
    const map: Record<string, string> = {
      [SessionStatus.CREATED]: 'status-created',
      [SessionStatus.ACTIVE]: 'status-active',
      [SessionStatus.COMPLETED]: 'status-completed',
      [SessionStatus.EXPIRED]: 'status-expired'
    };
    return map[status] ?? '';
  }

  back(): void {
    this.router.navigate(['/interviews']);
  }
}
