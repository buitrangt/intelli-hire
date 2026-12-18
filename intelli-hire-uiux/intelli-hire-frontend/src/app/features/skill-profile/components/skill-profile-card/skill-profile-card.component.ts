import { Component, EventEmitter, Input, OnInit, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatInputModule } from '@angular/material/input';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { SeniorityLevel } from '../../../../core/models/candidate-profile.model';
import { ResumeSkillProfile } from '../../../../core/models/skill.model';
import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
import { formatResumeDate } from '../../../resume/resume-date';
import { ResumeSkillProfileService } from '../../services/resume-skill-profile.service';

@Component({
  selector: 'app-skill-profile-card',
  standalone: true,
  imports: [CommonModule, FormsModule, MatInputModule, MatFormFieldModule, MatSelectModule, ViLabelPipe],
  templateUrl: './skill-profile-card.component.html',
  styleUrl: './skill-profile-card.component.scss'
})
export class SkillProfileCardComponent implements OnInit {
  @Input({ required: true }) resumeId!: string;
  @Output() profileUpdated = new EventEmitter<ResumeSkillProfile>();

  profile: ResumeSkillProfile | null = null;
  loading = false;
  generating = false;
  saving = false;
  editingSummary = false;
  summaryDraft = '';
  seniorityDraft: SeniorityLevel = 'INTERN';
  errorMessage = '';
  readonly seniorityLevels: SeniorityLevel[] = ['INTERN', 'JUNIOR', 'MID', 'SENIOR', 'LEAD', 'PRINCIPAL'];
  readonly formatDate = formatResumeDate;

  constructor(private profileService: ResumeSkillProfileService) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.errorMessage = '';
    this.profileService.get(this.resumeId).subscribe({
      next: profile => { this.profile = profile; this.loading = false; },
      error: err => {
        this.loading = false;
        if (err.status !== 404) this.errorMessage = 'Không thể tải hồ sơ kỹ năng.';
      }
    });
  }

  generate(): void {
    this.generating = true;
    this.errorMessage = '';
    this.profileService.generate(this.resumeId).subscribe({
      next: profile => {
        this.profile = profile;
        this.generating = false;
        this.profileUpdated.emit(profile);
      },
      error: () => {
        this.generating = false;
        this.errorMessage = 'Không thể tạo hồ sơ kỹ năng.';
      }
    });
  }

  startEditSummary(): void {
    if (!this.profile) return;
    this.summaryDraft = this.profile.summary ?? '';
    this.seniorityDraft = this.profile.seniority;
    this.editingSummary = true;
  }

  saveSummary(): void {
    if (!this.profile || this.saving || this.summaryDraft.length > 2000) return;
    this.saving = true;
    this.errorMessage = '';
    this.profileService.update(this.resumeId, {
      summary: this.summaryDraft.trim(),
      seniority: this.seniorityDraft
    }).subscribe({
      next: profile => {
        this.profile = profile;
        this.editingSummary = false;
        this.saving = false;
        this.profileUpdated.emit(profile);
      },
      error: () => {
        this.saving = false;
        this.errorMessage = 'Không thể lưu hồ sơ kỹ năng.';
      }
    });
  }

  get maxSkillScore(): number {
    return Math.max(...(this.profile?.topSkills ?? []).map(skill => skill.score), 1);
  }
}
