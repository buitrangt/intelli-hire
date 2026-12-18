import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { MatTableModule } from '@angular/material/table';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Observable } from 'rxjs';
import { JobDescription } from '../../../../core/models/job-description.model';
import { JobDescriptionService } from '../../services/job-description.service';
import { ConfirmDialogComponent } from '../../../../shared/components/confirm-dialog/confirm-dialog.component';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
import { ALLOWED_JD_EXTENSIONS, MAX_JD_FILE_BYTES, MAX_JD_TEXT, describeJdError } from '../../job-description.utils';


type InputMode = 'text' | 'file';

@Component({
  selector: 'app-jd-list',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatTableModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    LoadingSpinnerComponent,
    ViLabelPipe
  ],
  templateUrl: './jd-list.component.html',
  styleUrl: './jd-list.component.scss'
})
export class JdListComponent implements OnInit {
  private readonly destroyRef = inject(DestroyRef);
  private readonly fb = inject(FormBuilder);

  readonly maxText = MAX_JD_TEXT;
  readonly displayedColumns = ['title', 'company', 'source', 'status', 'createdAt', 'actions'];

  items: JobDescription[] = [];
  total = 0;
  loading = false;
  showForm = false;
  mode: InputMode = 'text';
  file: File | null = null;
  fileError = '';
  saving = false;
  formError = '';

  readonly form = this.fb.nonNullable.group({
    title: ['', [Validators.required, Validators.maxLength(255)]],
    companyName: ['', [Validators.maxLength(255)]],
    rawText: ['', [Validators.maxLength(MAX_JD_TEXT)]]
  });

  constructor(
    private jdService: JobDescriptionService,
    public router: Router,
    private dialog: MatDialog
  ) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.jdService.list(0, 50)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: page => {
          this.items = page?.content ?? [];
          this.total = page?.totalElements ?? this.items.length;
          this.loading = false;
        },
        error: () => { this.loading = false; }
      });
  }

  openForm(): void {
    this.showForm = true;
    this.formError = '';
  }

  cancelForm(): void {
    this.showForm = false;
    this.form.reset();
    this.file = null;
    this.fileError = '';
    this.formError = '';
  }

  setMode(mode: InputMode): void {
    this.mode = mode;
    this.formError = '';
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const picked = input.files?.[0] ?? null;
    this.file = null;
    this.fileError = '';
    if (!picked) {
      return;
    }
    const ext = picked.name.split('.').pop()?.toLowerCase() ?? '';
    if (!ALLOWED_JD_EXTENSIONS.includes(ext)) {
      this.fileError = 'Chỉ nhận tệp PDF hoặc DOCX.';
    } else if (picked.size > MAX_JD_FILE_BYTES) {
      this.fileError = 'Tệp lớn hơn 5MB.';
    } else {
      this.file = picked;
    }
    input.value = '';
  }

  get textLength(): number {
    return this.form.controls.rawText.value.length;
  }

  get canSubmit(): boolean {
    if (this.form.controls.title.invalid || this.saving) {
      return false;
    }
    return this.mode === 'text'
      ? this.form.controls.rawText.value.trim().length > 0 && this.textLength <= MAX_JD_TEXT
      : !!this.file;
  }

  submit(): void {
    if (!this.canSubmit) {
      this.form.markAllAsTouched();
      return;
    }
    const { title, companyName, rawText } = this.form.getRawValue();
    const request$: Observable<JobDescription> = this.mode === 'text'
      ? this.jdService.create({ title: title.trim(), companyName: companyName.trim() || undefined, rawText })
      : this.jdService.upload(this.file as File, title.trim(), companyName.trim() || undefined);

    this.saving = true;
    this.formError = '';
    request$.subscribe({
      next: jd => {
        this.saving = false;
        this.router.navigate(['/job-descriptions', jd.id]);
      },
      error: (err: HttpErrorResponse) => {
        this.saving = false;
        this.formError = describeJdError(err);
      }
    });
  }

  view(id: string): void {
    this.router.navigate(['/job-descriptions', id]);
  }

  remove(event: Event, jd: JobDescription): void {
    event.stopPropagation();
    this.dialog.open(ConfirmDialogComponent, {
      data: { title: 'Xoá JD', message: `Xoá "${jd.title}"? Thao tác này không thể hoàn tác.` }
    }).afterClosed().subscribe(confirmed => {
      if (confirmed) {
        this.jdService.delete(jd.id).subscribe(() => this.load());
      }
    });
  }

  formatDate(date: string): string {
    return new Date(date).toLocaleDateString('vi-VN', { year: 'numeric', month: 'short', day: 'numeric' });
  }
}
