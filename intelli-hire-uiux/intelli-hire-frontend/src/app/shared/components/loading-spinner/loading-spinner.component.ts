import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-loading-spinner',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="loader-overlay" *ngIf="isLoading">
      <div class="loader-core">
        <div class="ring ring-outer"></div>
        <div class="ring ring-middle"></div>
        <div class="ring ring-inner"></div>
        <div class="loader-dot"></div>
      </div>
      <span class="loader-label">Đang tải...</span>
    </div>
  `,
  styles: [`
    .loader-overlay {
      position: fixed;
      inset: 0;
      background: color-mix(in srgb, var(--bg-void) 72%, transparent);
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      gap: 14px;
      z-index: 9999;
      animation: fadeIn 0.2s ease;
    }

    @keyframes fadeIn {
      from { opacity: 0; }
      to   { opacity: 1; }
    }

    .loader-core {
      position: relative;
      width: 40px;
      height: 40px;
    }

    .ring {
      position: absolute;
      border-radius: 50%;
    }

    .ring-outer {
      inset: 0;
      border: 3px solid var(--cyan-glow-strong);
      border-top-color: var(--cyan);
      animation: rotate 0.8s linear infinite;
    }

    /* Extra rings and dot are leftovers from the neon theme; markup kept, hidden */
    .ring-middle, .ring-inner, .loader-dot { display: none; }

    .loader-label {
      font-family: var(--font-body);
      font-size: 13px;
      font-weight: 500;
      color: var(--text-secondary);
    }

    @keyframes rotate {
      from { transform: rotate(0deg); }
      to   { transform: rotate(360deg); }
    }
  `]
})
export class LoadingSpinnerComponent {
  @Input() isLoading = false;
}
