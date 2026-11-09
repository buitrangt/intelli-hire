import { Component, Inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';

export interface ConfirmDialogData {
  title: string;
  message: string;
}

@Component({
  selector: 'app-confirm-dialog',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './confirm-dialog.component.html',
  styles: [`
    .dialog-wrapper {
      background: var(--bg-elevated);
      border-radius: var(--radius-xl);
      padding: 28px;
      min-width: 380px;
      max-width: 480px;
      display: flex;
      flex-direction: column;
      gap: 20px;
    }

    .dialog-header {
      display: flex;
      align-items: center;
      gap: 14px;
    }

    .dialog-icon {
      width: 42px;
      height: 42px;
      border-radius: var(--radius-md);
      background: var(--warning-glow);
      border: 1px solid var(--warning-border);
      display: flex;
      align-items: center;
      justify-content: center;
      color: var(--warning);
      flex-shrink: 0;
    }

    .dialog-title {
      font-family: var(--font-display);
      font-size: 17px;
      font-weight: 700;
      color: var(--text-primary);
      margin: 0;
      letter-spacing: -0.01em;
    }

    .dialog-body {
      padding: 0 0 0 4px;
    }

    .dialog-message {
      font-family: var(--font-body);
      font-size: 14px;
      color: var(--text-secondary);
      margin: 0;
      line-height: 1.6;
    }

    .dialog-actions {
      display: flex;
      justify-content: flex-end;
      gap: 10px;
      padding-top: 4px;
    }

    .btn-cancel {
      padding: 9px 20px;
      border-radius: var(--radius-md);
      background: var(--bg-muted);
      border: 1px solid var(--border-bright);
      color: var(--text-primary);
      font-family: var(--font-body);
      font-size: 14px;
      font-weight: 600;
      cursor: pointer;
      transition: all 0.2s;

      &:hover {
        background: var(--bg-card-hover);
        border-color: var(--text-muted);
      }
    }

    .btn-confirm {
      padding: 9px 20px;
      border-radius: var(--radius-md);
      background: var(--danger-bg);
      border: 1px solid var(--danger);
      color: var(--danger);
      font-family: var(--font-body);
      font-size: 14px;
      font-weight: 700;
      cursor: pointer;
      transition: all 0.2s;

      &:hover {
        filter: brightness(1.12);
      }
    }
  `]
})
export class ConfirmDialogComponent {
  constructor(
    public dialogRef: MatDialogRef<ConfirmDialogComponent, boolean>,
    @Inject(MAT_DIALOG_DATA) public data: ConfirmDialogData
  ) {}

  onCancel(): void {
    this.dialogRef.close(false);
  }

  onConfirm(): void {
    this.dialogRef.close(true);
  }
}
