import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AnswerEvaluation } from '../../../core/models/interview.model';

/**
 * The grade of one answer: score and level, three sub-scores, what to improve, a short comment and the model
 * answer (collapsed). Shared by the interview room (right after each answer) and the report (every question).
 * Every part but the score is optional: answers graded before the evaluation existed only have a comment.
 */
@Component({
  selector: 'app-answer-result',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './answer-result.component.html',
  styleUrl: './answer-result.component.scss'
})
export class AnswerResultComponent {
  @Input({ required: true }) score = 0;
  @Input() maxScore: number | null = 10;
  /** The short comment. */
  @Input() feedback: string | null = null;
  /** The model answer as plain text; used when there are no sections. */
  @Input() sampleAnswer: string | null = null;
  @Input() evaluation: AnswerEvaluation | null = null;

  /** good / mid / low, for the colour of the score. */
  get tone(): 'good' | 'mid' | 'low' {
    const ratio = this.score / (this.maxScore || 10);
    return ratio >= 0.7 ? 'good' : ratio >= 0.4 ? 'mid' : 'low';
  }

  /** Text next to the score, by how good it is. */
  get levelLabel(): string {
    return { good: 'Tốt', mid: 'Khá', low: 'Cần cải thiện' }[this.tone];
  }

  /** Sub-scores worth showing (each 0-10), in reading order. */
  get criteriaRows(): { label: string; value: number }[] {
    const c = this.evaluation?.criteria;
    if (!c) return [];
    return [
      { label: 'Cấu trúc', value: c.structure },
      { label: 'Độ cụ thể', value: c.specificity },
      { label: 'Cách diễn đạt', value: c.delivery }
    ].filter((row): row is { label: string; value: number } => typeof row.value === 'number');
  }

  /** The model answer in its sections, empty parts left out. */
  get sampleParts(): { label: string; text: string }[] {
    const s = this.evaluation?.sample;
    if (!s) return [];
    return [
      { label: 'Trả lời trực tiếp', text: s.direct },
      { label: 'Giải thích', text: s.reasoning },
      { label: 'Ví dụ', text: s.example },
      { label: 'Áp dụng vào công việc', text: s.fit }
    ].filter((part): part is { label: string; text: string } => !!part.text?.trim());
  }

  get hasSample(): boolean {
    return this.sampleParts.length > 0 || !!this.sampleAnswer?.trim();
  }

  /** Width of a sub-score bar, in percent. */
  barWidth(value: number): number {
    return Math.max(0, Math.min(100, value * 10));
  }
}
