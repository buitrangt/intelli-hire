import { Component, Inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';

export interface ConfirmDialogData {
  title: string;
  message: string;
  confirmLabel?: string;
}

@Component({
  selector: 'app-confirm-dialog',
  standalone: true,
  imports: [MatDialogTitle],
  templateUrl: './confirm-dialog.component.html',
  styles: [`
    .dialog-wrapper {
      background: var(--bg-elevated);
      border-radius: var(--radius-lg);
      padding: 24px;
      width: min(480px, 80vw);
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
      padding: 0;
      font-family: var(--font-display);
      font-size: 22px;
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
      font-size: 18px;
      color: var(--text-secondary);
      margin: 0;
      line-height: 1.6;
    }

    .dialog-actions {
      display: flex;
      justify-content: flex-end;
      flex-wrap: wrap;
      gap: 10px;
      padding-top: 4px;
    }

    .btn-cancel {
      min-height: 44px;
      padding: 9px 20px;
      border-radius: var(--radius-md);
      background: var(--bg-muted);
      border: 1px solid var(--border-bright);
      color: var(--text-primary);
      font-family: var(--font-body);
      font-size: 18px;
      font-weight: 600;
      cursor: pointer;
      transition: all 0.2s;

      &:hover {
        background: var(--bg-card-hover);
        border-color: var(--text-muted);
      }
    }

    .btn-confirm {
      min-height: 44px;
      padding: 9px 20px;
      border-radius: var(--radius-md);
      background: var(--danger-bg);
      border: 1px dashed var(--border-bright);
      color: var(--danger);
      font-family: var(--font-body);
      font-size: 18px;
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
