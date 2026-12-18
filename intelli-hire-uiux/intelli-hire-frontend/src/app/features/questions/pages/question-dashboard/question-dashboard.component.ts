import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Observable, catchError, forkJoin, map, of } from 'rxjs';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';

interface CatalogEntry {
  key: 'topics' | 'difficulties';
  label: string;
  hint: string;
  route: string;
  unit: string;
}

/** Admin "Danh mục": one row per catalog the question bank is built on, with its size and a link to manage it. */
@Component({
  selector: 'app-question-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './question-dashboard.component.html',
  styleUrl: './question-dashboard.component.scss'
})
export class QuestionDashboardComponent implements OnInit {
  readonly entries: CatalogEntry[] = [
    { key: 'topics', label: 'Chủ đề', unit: 'chủ đề', hint: 'Dọn, đổi tên hoặc tắt chủ đề người dùng gõ vào.', route: '/questions/topics' },
    { key: 'difficulties', label: 'Mức độ khó', unit: 'mức', hint: 'Các mức độ khó chọn khi tạo câu hỏi.', route: '/questions/difficulties' }
  ];

  /** null = still loading or the count could not be read. */
  counts: Partial<Record<CatalogEntry['key'], number | null>> = {};

  constructor(private taxonomyService: QuestionTaxonomyService) {}

  ngOnInit(): void {
    const count = <T>(source: Observable<T>, size: (value: T) => number) =>
      source.pipe(map(size), catchError(() => of(null)));

    forkJoin({
      topics: count(this.taxonomyService.getTopics(), list => list.length),
      difficulties: count(this.taxonomyService.getDifficulties(), list => list.length)
    }).subscribe(counts => (this.counts = counts));
  }
}
