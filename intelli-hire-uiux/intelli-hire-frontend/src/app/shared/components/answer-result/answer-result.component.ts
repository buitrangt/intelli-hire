import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AnswerEvaluation } from '../../../core/models/interview.model';

/** Every label of the card, per language of the evaluation (so an English answer is not framed in Vietnamese). */
const LABELS = {
  vi: {
    level: { good: 'Tốt', mid: 'Khá', low: 'Cần cải thiện' },
    points: 'điểm', subScores: 'Điểm theo tiêu chí',
    criteria: { correctness: 'Độ đúng kỹ thuật', completeness: 'Độ đầy đủ', structure: 'Cấu trúc', specificity: 'Độ cụ thể', delivery: 'Cách diễn đạt' },
    improvements: 'Cần cải thiện', feedback: 'Nhận xét', tips: 'Để có nhận xét hữu ích hơn',
    sample: 'Xem câu trả lời mẫu',
    parts: { direct: 'Trả lời trực tiếp', reasoning: 'Giải thích', example: 'Ví dụ', fit: 'Áp dụng vào công việc' }
  },
  en: {
    level: { good: 'Good', mid: 'Fair', low: 'Needs work' },
    points: 'score', subScores: 'Rubric ratings',
    criteria: { correctness: 'Correctness', completeness: 'Completeness', structure: 'Structure', specificity: 'Specificity', delivery: 'Delivery' },
    improvements: 'Areas for improvement', feedback: 'Feedback', tips: 'For more useful feedback',
    sample: 'Show sample answer',
    parts: { direct: 'Direct answer', reasoning: 'Reasoning', example: 'Example', fit: 'Fit for the role' }
  }
} as const;

/**
 * The grade of one answer: score and level, five rubric ratings, what to improve, a short comment and the model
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

  /** The labels in the language of the evaluation (Vietnamese when unknown). */
  get labels() {
    return LABELS[this.evaluation?.language === 'en' ? 'en' : 'vi'];
  }

  /** good / mid / low, for the colour of the score. */
  get tone(): 'good' | 'mid' | 'low' {
    const ratio = this.score / (this.maxScore || 10);
    return ratio >= 0.7 ? 'good' : ratio >= 0.4 ? 'mid' : 'low';
  }

  /** Text next to the score, by how good it is. */
  get levelLabel(): string {
    return this.labels.level[this.tone];
  }

  /** Sub-scores worth showing (each 0-10), in reading order. */
  get criteriaRows(): { label: string; value: number }[] {
    const c = this.evaluation?.criteria;
    if (!c) return [];
    const rows: { label: string; value: number | null | undefined }[] = [
      { label: this.labels.criteria.correctness, value: c.correctness },
      { label: this.labels.criteria.completeness, value: c.completeness },
      { label: this.labels.criteria.structure, value: c.structure },
      { label: this.labels.criteria.specificity, value: c.specificity },
      { label: this.labels.criteria.delivery, value: c.delivery }
    ];
    return rows.filter((row): row is { label: string; value: number } => typeof row.value === 'number');
  }

  /** The model answer in its sections, empty parts left out. */
  get sampleParts(): { label: string; text: string }[] {
    const s = this.evaluation?.sample;
    if (!s) return [];
    const parts: { label: string; text: string | null | undefined }[] = [
      { label: this.labels.parts.direct, text: s.direct },
      { label: this.labels.parts.reasoning, text: s.reasoning },
      { label: this.labels.parts.example, text: s.example },
      { label: this.labels.parts.fit, text: s.fit }
    ];
    return parts.filter((part): part is { label: string; text: string } => !!part.text?.trim());
  }

  get hasSample(): boolean {
    return this.sampleParts.length > 0 || !!this.sampleAnswer?.trim();
  }

  /** Width of a sub-score bar, in percent. */
  barWidth(value: number): number {
    return Math.max(0, Math.min(100, value * 10));
  }
}
