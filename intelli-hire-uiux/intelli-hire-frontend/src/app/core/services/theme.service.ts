import { Injectable } from '@angular/core';

export type ThemeMode = 'light' | 'dark';

// New key: an earlier version saved the auto-detected theme here on first load, so old values are ignored.
const THEME_KEY = 'ih_theme_choice';

/** Light/dark switch. Light by default; only an explicit toggle is remembered, in this browser only. */
@Injectable({ providedIn: 'root' })
export class ThemeService {
  private mode: ThemeMode = 'light';

  constructor() {
    let saved: string | null = null;
    try { saved = localStorage.getItem(THEME_KEY); } catch { /* storage may be blocked */ }
    this.apply(saved === 'dark' ? 'dark' : 'light');
  }

  get current(): ThemeMode { return this.mode; }

  toggle(): void {
    this.apply(this.mode === 'dark' ? 'light' : 'dark');
    try { localStorage.setItem(THEME_KEY, this.mode); } catch { /* ignore */ }
  }

  private apply(mode: ThemeMode): void {
    this.mode = mode;
    document.documentElement.setAttribute('data-theme', mode);
  }
}
