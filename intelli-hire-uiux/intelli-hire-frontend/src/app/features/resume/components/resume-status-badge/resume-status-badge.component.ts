import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ResumeStatus } from '../../../../core/models/resume.model';

@Component({
  selector: 'app-resume-status-badge',
  standalone: true,
  imports: [CommonModule],
  template: `
    <span class="badge" [ngClass]="cssClass">
      <span class="dot" aria-hidden="true"></span>{{ label }}
    </span>
  `,
  styles: [`
    .badge {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 4px 9px;
      border-radius: var(--radius-pill);
      font-size: 15px;
      font-weight: 600;
      font-family: var(--font-body);
    }
    .dot {
      width: 6px;
      height: 6px;
      border-radius: 50%;
      background: currentColor;
    }
    .no_file   { background: var(--bg-muted); color: var(--text-secondary); border: 1px dashed var(--border-bright); }
    .uploaded  { background: var(--chip-blue-bg); color: var(--chip-blue-ink); }
    .parsing   { background: var(--chip-blue-bg); color: var(--chip-blue-ink); }
    .completed { background: var(--chip-green-bg); color: var(--chip-green-ink); }
    .failed    { background: var(--chip-rose-bg); color: var(--chip-rose-ink); border: 1px dashed var(--border-bright); }
    .deleted   { background: var(--bg-muted); color: var(--text-secondary); }
  `]
})
export class ResumeStatusBadgeComponent {
  @Input({ required: true }) status!: ResumeStatus;

  get cssClass(): string {
    return this.status.toLowerCase();
  }

  get label(): string {
    const map: Record<ResumeStatus, string> = {
      [ResumeStatus.NO_FILE]: 'Chưa có tệp',
      [ResumeStatus.UPLOADED]: 'Đã tải lên',
      [ResumeStatus.PARSING]: 'Đang phân tích…',
      [ResumeStatus.COMPLETED]: 'Hoàn thành',
      [ResumeStatus.FAILED]: 'Thất bại',
      [ResumeStatus.DELETED]: 'Đã xoá'
    };
    return map[this.status] ?? this.status;
  }
}
