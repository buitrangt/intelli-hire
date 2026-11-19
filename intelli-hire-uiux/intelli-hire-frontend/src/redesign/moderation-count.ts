import { inject, Injectable, signal } from '@angular/core';
import { Api } from './api';
import { QuestionPage } from './question-contracts';

@Injectable({ providedIn: 'root' })
export class ModerationCount {
  private readonly api = inject(Api);
  readonly pending = signal<number | null>(null);
  private generation = 0;

  async refresh(): Promise<void> {
    const request = ++this.generation;
    if (!this.api.isAdmin()) { this.pending.set(null); return; }
    try {
      const result = await this.api.request<QuestionPage>('GET', '/admin/questions', {
        query: { status: 'PENDING', active: true, size: 1 }
      });
      if (request === this.generation) this.pending.set(result.totalElements);
    } catch {
      if (request === this.generation) this.pending.set(null);
    }
  }
}
