import { Injectable } from '@angular/core';

export type ThemeMode = 'light' | 'dark';

const THEME_KEY = 'ih_theme';

/** Light/dark switch. Preference lives only in this browser; nothing goes to the backend. */
@Injectable({ providedIn: 'root' })
export class ThemeService {
  private mode: ThemeMode = 'light';

  constructor() {
    let saved: string | null = null;
    try { saved = localStorage.getItem(THEME_KEY); } catch { /* storage may be blocked */ }
    const prefersDark = typeof matchMedia === 'function' && matchMedia('(prefers-color-scheme: dark)').matches;
    this.apply(saved === 'dark' || saved === 'light' ? saved : prefersDark ? 'dark' : 'light');
  }

  get current(): ThemeMode { return this.mode; }

  toggle(): void { this.apply(this.mode === 'dark' ? 'light' : 'dark'); }

  private apply(mode: ThemeMode): void {
    this.mode = mode;
    document.documentElement.setAttribute('data-theme', mode);
    try { localStorage.setItem(THEME_KEY, mode); } catch { /* ignore */ }
  }
}
