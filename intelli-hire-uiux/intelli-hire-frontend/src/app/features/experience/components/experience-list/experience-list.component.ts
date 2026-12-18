import { Component, Input, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatExpansionModule } from '@angular/material/expansion';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { ResumeExperienceService } from '../../services/resume-experience.service';
import { EXPERIENCE_TYPE_LABELS, ResumeExperience } from '../../../../core/models/experience.model';
import { formatResumeDate } from '../../../resume/resume-date';
import { ExperienceFormComponent, ExperienceFormData } from '../experience-form/experience-form.component';
import { ConfirmDialogComponent } from '../../../../shared/components/confirm-dialog/confirm-dialog.component';

@Component({
  selector: 'app-experience-list',
  standalone: true,
  imports: [
    CommonModule,
    MatExpansionModule,
    MatButtonModule,
    MatIconModule,
    MatDialogModule
  ],
  templateUrl: './experience-list.component.html',
  styleUrl: './experience-list.component.scss'
})
export class ExperienceListComponent implements OnInit {
  @Input({ required: true }) resumeId!: string;

  experiences: ResumeExperience[] = [];
  loading = false;
  readonly experienceTypes = EXPERIENCE_TYPE_LABELS;

  constructor(
    private expService: ResumeExperienceService,
    private dialog: MatDialog
  ) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.expService.list(this.resumeId).subscribe({
      next: items => {
        this.experiences = items.slice().sort((a, b) => {
          // Current jobs always first
          if (a.current !== b.current) return a.current ? -1 : 1;
          return (b.startDate ?? '').localeCompare(a.startDate ?? '');
        });
        this.loading = false;
      },
      error: () => { this.loading = false; }
    });
  }

  openCreate(): void {
    const data: ExperienceFormData = { resumeId: this.resumeId };
    this.dialog.open(ExperienceFormComponent, { data, width: '560px' })
      .afterClosed().subscribe(result => {
        if (result) {
          this.expService.create(this.resumeId, result).subscribe(() => this.load());
        }
      });
  }

  openEdit(exp: ResumeExperience): void {
    const data: ExperienceFormData = { resumeId: this.resumeId, experience: exp };
    this.dialog.open(ExperienceFormComponent, { data, width: '560px' })
      .afterClosed().subscribe(result => {
        if (result) {
          this.expService.update(this.resumeId, exp.id, result).subscribe(() => this.load());
        }
      });
  }

  delete(exp: ResumeExperience): void {
    this.dialog.open(ConfirmDialogComponent, {
      data: { title: 'Xoá kinh nghiệm', message: `Xoá "${exp.title}" tại ${exp.company}?` }
    }).afterClosed().subscribe(confirmed => {
      if (confirmed) {
        this.expService.delete(this.resumeId, exp.id).subscribe(() => this.load());
      }
    });
  }

  formatDateRange(exp: ResumeExperience): string {
    const opts: Intl.DateTimeFormatOptions = { year: 'numeric', month: 'short', timeZone: 'UTC' };
    const start = formatResumeDate(exp.startDate, opts);
    const end = exp.current ? 'Hiện tại' : formatResumeDate(exp.endDate, opts);
    if (start === '—' && end === '—') return '—';
    return `${start} – ${end}`;
  }
}
