import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Observable, catchError, forkJoin, map, of } from 'rxjs';
import { QuestionStudyArticleService } from '../../services/question-study-article.service';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';

interface CatalogEntry {
  key: 'topics' | 'tags' | 'difficulties' | 'articles' | 'import';
  label: string;
  hint: string;
  route: string;
  unit?: string;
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
    { key: 'tags', label: 'Thẻ', unit: 'thẻ', hint: 'Nhãn dùng để lọc câu hỏi.', route: '/questions/tags' },
    { key: 'difficulties', label: 'Mức độ khó', unit: 'mức', hint: 'Các mức độ khó chọn khi tạo câu hỏi.', route: '/questions/difficulties' },
    { key: 'articles', label: 'Bài học', unit: 'bài', hint: 'Tài liệu gợi ý khi luyện tập theo chủ đề.', route: '/questions/articles' },
    { key: 'import', label: 'Nhập hàng loạt', hint: 'Thêm nhiều câu hỏi từ file một lần.', route: '/questions/bulk-import' }
  ];

  /** null = still loading or the count could not be read. */
  counts: Partial<Record<CatalogEntry['key'], number | null>> = {};

  constructor(
    private taxonomyService: QuestionTaxonomyService,
    private studyArticleService: QuestionStudyArticleService
  ) {}

  ngOnInit(): void {
    const count = <T>(source: Observable<T>, size: (value: T) => number) =>
      source.pipe(map(size), catchError(() => of(null)));

    forkJoin({
      topics: count(this.taxonomyService.getTopics(), list => list.length),
      tags: count(this.taxonomyService.getTags(), list => list.length),
      difficulties: count(this.taxonomyService.getDifficulties(), list => list.length),
      articles: count(this.studyArticleService.getAll({ page: 0, size: 1 }), page => page.totalElements)
    }).subscribe(counts => (this.counts = counts));
  }
}
