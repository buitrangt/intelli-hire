// src/app/core/services/theme.service.ts
import { Injectable } from '@angular/core';

export type Theme = 'dark' | 'light';

/** Must match the key read by the boot script in src/index.html. */
export const THEME_STORAGE_KEY = 'ih-theme';
const DEFAULT_THEME: Theme = 'dark';

/**
 * Owns the light/dark palette. The palette is the `data-theme` attribute on <html>;
 * all colors come from tokens in src/styles/_variables.scss that switch on it.
 */
@Injectable({ providedIn: 'root' })
export class ThemeService {
  get current(): Theme {
    return document.documentElement.dataset['theme'] === 'light' ? 'light' : DEFAULT_THEME;
  }

  toggle(): void {
    this.set(this.current === 'dark' ? 'light' : 'dark');
  }

  set(theme: Theme): void {
    document.documentElement.dataset['theme'] = theme;
    try {
      localStorage.setItem(THEME_STORAGE_KEY, theme);
    } catch {
      // Storage blocked (private mode): the choice still applies to this tab.
      console.warn('[ThemeService] could not persist theme preference');
    }
  }
}
