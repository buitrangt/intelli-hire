import { Component, Input, Output, EventEmitter, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatButtonModule } from '@angular/material/button';
import { exhaustMap, Subscription, takeWhile, timer } from 'rxjs';
import { ParseJob, JobStatus } from '../../../../core/models/parse-job.model';
import { ParseJobService } from '../../services/parse-job.service';

@Component({
  selector: 'app-parse-job-status',
  standalone: true,
  imports: [CommonModule, MatProgressBarModule, MatButtonModule],
  templateUrl: './parse-job-status.component.html',
  styleUrl: './parse-job-status.component.scss'
})
export class ParseJobStatusComponent implements OnInit, OnDestroy {
  @Input({ required: true }) jobId!: string;
  @Output() jobSettled = new EventEmitter<ParseJob>();
  @Output() monitoringFailed = new EventEmitter<void>();

  job: ParseJob | null = null;
  private pollSub?: Subscription;
  canceling = false;

  readonly JobStatus = JobStatus;

  constructor(private parseJobService: ParseJobService) {}

  ngOnInit(): void {
    this.startPolling();
  }

  ngOnDestroy(): void {
    this.pollSub?.unsubscribe();
  }

  private startPolling(): void {
    this.pollSub = timer(0, 3000).pipe(
      exhaustMap(() => this.parseJobService.getById(this.jobId)),
      takeWhile(job => !this.isTerminal(job.status), true)
    ).subscribe({
      next: job => this.updateJob(job),
      error: () => this.monitoringFailed.emit()
    });
  }

  private updateJob(job: ParseJob): void {
    this.job = job;
    if (this.isTerminal(job.status)) this.jobSettled.emit(job);
  }

  private isTerminal(status: JobStatus): boolean {
    return [JobStatus.SUCCEEDED, JobStatus.FAILED, JobStatus.CANCELED].includes(status);
  }

  cancel(): void {
    if (!this.job || !this.canCancel) return;
    this.canceling = true;
    this.pollSub?.unsubscribe();
    this.pollSub = this.parseJobService.cancel(this.job.id).subscribe({
      next: job => { this.canceling = false; this.updateJob(job); },
      error: () => { this.canceling = false; this.startPolling(); }
    });
  }

  get statusClass(): string {
    if (!this.job) return '';
    const map: Record<JobStatus, string> = {
      [JobStatus.QUEUED]:    'job-queued',
      [JobStatus.RUNNING]:   'job-running',
      [JobStatus.SUCCEEDED]: 'job-succeeded',
      [JobStatus.FAILED]:    'job-failed',
      [JobStatus.CANCELED]: 'job-cancelled'
    };
    return map[this.job.status] ?? '';
  }

  get statusLabel(): string {
    if (!this.job) return '';
    const map: Record<JobStatus, string> = {
      [JobStatus.QUEUED]:    '⏳ Đang chờ',
      [JobStatus.RUNNING]:   '⚡ Đang xử lý',
      [JobStatus.SUCCEEDED]: '✓ Hoàn thành',
      [JobStatus.FAILED]:    '✗ Thất bại',
      [JobStatus.CANCELED]: '⊗ Đã huỷ'
    };
    return map[this.job.status] ?? this.job.status;
  }

  get progressMode(): 'determinate' | 'indeterminate' | 'buffer' {
    if (!this.job) return 'indeterminate';
    if (this.job.status === JobStatus.RUNNING && (this.job.progress ?? 0) > 0) return 'determinate';
    if (this.job.status === JobStatus.RUNNING) return 'indeterminate';
    return 'determinate';
  }

  get progressValue(): number {
    if (!this.job) return 0;
    if (this.job.status === JobStatus.SUCCEEDED) return 100;
    return this.job.progress ?? 0;
  }

  get isActive(): boolean {
    return this.job?.status === JobStatus.QUEUED || this.job?.status === JobStatus.RUNNING;
  }

  get canCancel(): boolean {
    return this.job?.status === JobStatus.QUEUED && !this.canceling;
  }
}
