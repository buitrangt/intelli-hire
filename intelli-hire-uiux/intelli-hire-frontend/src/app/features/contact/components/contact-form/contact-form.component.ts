import { Component, Input, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { ResumeContactService } from '../../services/resume-contact.service';
import { ResumeContact } from '../../../../core/models/contact.model';

@Component({
  selector: 'app-contact-form',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatSnackBarModule
  ],
  templateUrl: './contact-form.component.html',
  styleUrl: './contact-form.component.scss'
})
export class ContactFormComponent implements OnInit {
  @Input({ required: true }) resumeId!: string;

  form: FormGroup;
  loading = false;
  saving = false;

  constructor(
    private fb: FormBuilder,
    private contactService: ResumeContactService,
    private snackBar: MatSnackBar
  ) {
    this.form = this.fb.group({
      fullName: ['', Validators.maxLength(255)],
      email: ['', [Validators.email, Validators.maxLength(255)]],
      phone: ['', Validators.maxLength(30)],
      location: ['', Validators.maxLength(255)],
      linkedinUrl: ['', Validators.maxLength(500)]
    });
  }

  ngOnInit(): void {
    this.loadContact();
  }

  private loadContact(): void {
    this.loading = true;
    this.contactService.getByResumeId(this.resumeId).subscribe({
      next: (contact: ResumeContact) => {
        this.form.patchValue({
          fullName: contact.fullName ?? '',
          email: contact.email ?? '',
          phone: contact.phone ?? '',
          location: contact.location ?? '',
          linkedinUrl: contact.linkedinUrl ?? ''
        });
        this.loading = false;
      },
      error: () => { this.loading = false; }
    });
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving = true;
    const val = this.form.value;
    this.contactService.upsert(this.resumeId, {
      fullName: val.fullName.trim() || undefined,
      email: val.email.trim() || undefined,
      phone: val.phone.trim() || undefined,
      location: val.location.trim() || undefined,
      linkedinUrl: val.linkedinUrl.trim() || undefined
    }).subscribe({
      next: () => {
        this.saving = false;
        this.snackBar.open('Đã lưu thông tin liên hệ.', 'Đóng', { duration: 3000 });
      },
      error: () => { this.saving = false; }
    });
  }

  get fullName() { return this.form.get('fullName')!; }
  get email() { return this.form.get('email')!; }
  get phone() { return this.form.get('phone')!; }
  get linkedinUrl() { return this.form.get('linkedinUrl')!; }
}
