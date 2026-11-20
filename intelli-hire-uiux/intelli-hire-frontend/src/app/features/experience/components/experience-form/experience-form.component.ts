import { Component, Inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators, AbstractControl, ValidationErrors } from '@angular/forms';
import { MatDialogRef, MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatNativeDateModule } from '@angular/material/core';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatSelectModule } from '@angular/material/select';
import { EXPERIENCE_TYPE_LABELS, ResumeExperience, ResumeExperienceRequest } from '../../../../core/models/experience.model';

export interface ExperienceFormData {
  resumeId: string;
  experience?: ResumeExperience;
}

function dateRangeValidator(group: AbstractControl): ValidationErrors | null {
  const start = group.get('startDate')?.value;
  const end = group.get('endDate')?.value;
  const isCurrent = group.get('current')?.value;
  if (isCurrent || !start || !end) return null;
  return new Date(start) <= new Date(end) ? null : { dateRange: true };
}

@Component({
  selector: 'app-experience-form',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatDatepickerModule,
    MatNativeDateModule,
    MatCheckboxModule,
    MatSelectModule
  ],
  templateUrl: './experience-form.component.html',
  styleUrl: './experience-form.component.scss'
})
export class ExperienceFormComponent {
  form: FormGroup;
  isEdit: boolean;
  readonly today = new Date();
  readonly types = EXPERIENCE_TYPE_LABELS;

  constructor(
    public dialogRef: MatDialogRef<ExperienceFormComponent, ResumeExperienceRequest | null>,
    @Inject(MAT_DIALOG_DATA) public data: ExperienceFormData,
    private fb: FormBuilder
  ) {
    this.isEdit = !!data.experience;
    const exp = data.experience;

    this.form = this.fb.group({
      company: [exp?.company ?? '', [Validators.required, Validators.maxLength(255)]],
      title: [exp?.title ?? '', [Validators.required, Validators.maxLength(255)]],
      startDate: [exp?.startDate ? new Date(exp.startDate + 'T00:00:00') : null],
      endDate: [exp?.endDate ? new Date(exp.endDate + 'T00:00:00') : null],
      current: [exp?.current ?? false],
      type: [exp?.type ?? 'WORK']
    }, { validators: dateRangeValidator });

    this.form.get('current')?.valueChanges.subscribe((isCurrent: boolean) => {
      const endDateCtrl = this.form.get('endDate')!;
      if (isCurrent) {
        endDateCtrl.setValue(null);
        endDateCtrl.disable();
      } else {
        endDateCtrl.enable();
      }
    });

    if (exp?.current) {
      this.form.get('endDate')?.disable();
    }
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const val = this.form.getRawValue();
    const result: ResumeExperienceRequest = {
      company: val.company,
      title: val.title,
      startDate: this.formatDate(val.startDate),
      endDate: val.current ? null : this.formatDate(val.endDate),
      current: val.current,
      type: val.type
    };
    this.dialogRef.close(result);
  }

  cancel(): void {
    this.dialogRef.close(null);
  }

  private formatDate(date: Date | null): string | null {
    if (!date) return null;
    const parts = [date.getFullYear(), date.getMonth() + 1, date.getDate()];
    return parts.map((part, index) => String(part).padStart(index === 0 ? 4 : 2, '0')).join('-');
  }

  get company() { return this.form.get('company')!; }
  get title() { return this.form.get('title')!; }
  get startDate() { return this.form.get('startDate')!; }
  get endDate() { return this.form.get('endDate')!; }
  get hasDateRangeError() { return this.form.hasError('dateRange') && this.startDate.touched && this.endDate.touched; }
}
