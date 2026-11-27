import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import { ConfirmDialogComponent } from '../../../../shared/components/confirm-dialog/confirm-dialog.component';
import { TopicResponse } from '../../../../core/models/question.model';
import { QuestionTaxonomyService } from '../../services/question-taxonomy.service';
import { apiErrorMessage } from '../../questions.utils';

@Component({
  selector: 'app-topic-management',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterLink,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    LoadingSpinnerComponent
  ],
  templateUrl: './topic-management.component.html',
  styleUrl: './topic-management.component.scss'
})
export class TopicManagementComponent implements OnInit {
  private readonly fb = inject(FormBuilder);

  loading = false;
  saving = false;
  selectedTopicId: string | null = null;

  error = '';

  /** Flat (no parent/child), sorted by name. */
  topics: TopicResponse[] = [];

  readonly form = this.fb.group({
    name: ['', [Validators.required, Validators.maxLength(150)]],
    description: ['', [Validators.maxLength(5000)]],
    order: [0, [Validators.required, Validators.min(0)]]
  });

  constructor(
    private router: Router,
    private dialog: MatDialog,
    private taxonomyService: QuestionTaxonomyService
  ) {}

  ngOnInit(): void {
    this.loadTopics();
  }

  get activeCount(): number {
    return this.topics.filter(topic => topic.active).length;
  }

  isSelected(topic: TopicResponse): boolean {
    return this.selectedTopicId === topic.id;
  }

  startCreate(): void {
    this.selectedTopicId = null;
    this.form.reset({
      name: '',
      description: '',
      order: 0
    });
  }

  selectTopic(topic: TopicResponse): void {
    this.selectedTopicId = topic.id;
    this.form.patchValue({
      name: topic.name,
      description: topic.description ?? '',
      order: topic.order ?? 0
    });
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving = true;
    this.error = '';

    const request = {
      name: this.form.value.name ?? '',
      description: this.form.value.description ?? '',
      order: Number(this.form.value.order ?? 0)
    };

    const operation = this.selectedTopicId
      ? this.taxonomyService.updateTopic(this.selectedTopicId, request)
      : this.taxonomyService.createTopic(request);

    operation.subscribe({
      next: topic => {
        this.selectedTopicId = topic.id;
        this.loadTopics();
      },
      error: err => {
        this.saving = false;
        this.error = apiErrorMessage(err, 'Không thể lưu chủ đề. Vui lòng thử lại.');
      }
    });
  }

  deleteTopic(topic: TopicResponse, event?: Event): void {
    event?.stopPropagation();

    this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Xoá chủ đề',
        message: 'Xoá chủ đề có thể ảnh hưởng đến phân loại câu hỏi và các bài học liên quan. Chỉ tiếp tục khi chủ đề không còn được dùng.'
      }
    }).afterClosed().subscribe(confirmed => {
      if (!confirmed) {
        return;
      }

      this.loading = true;
      this.error = '';
      this.taxonomyService.deleteTopic(topic.id).subscribe({
        next: () => {
          if (this.selectedTopicId === topic.id) {
            this.startCreate();
          }
          this.loadTopics();
        },
        error: err => {
          this.loading = false;
          this.error = apiErrorMessage(err, 'Không thể xoá chủ đề. Vui lòng thử lại.');
        }
      });
    });
  }

  openTopicQuestions(): void {
    if (!this.selectedTopicId) {
      return;
    }

    this.router.navigate(['/questions'], {
      queryParams: {
        topicId: this.selectedTopicId
      }
    });
  }

  private loadTopics(): void {
    this.loading = true;

    this.taxonomyService.getTopics().subscribe({
      next: topics => {
        this.topics = [...topics].sort((a, b) => a.name.localeCompare(b.name, 'vi'));
        this.saving = false;
        this.loading = false;
      },
      error: err => {
        this.saving = false;
        this.loading = false;
        this.error = apiErrorMessage(err, 'Không thể tải danh sách chủ đề.');
      }
    });
  }
}
