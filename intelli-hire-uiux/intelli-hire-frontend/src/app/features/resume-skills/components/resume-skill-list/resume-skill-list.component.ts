import { Component, computed, Input, OnInit, signal } from '@angular/core';
import { CommonModule, DecimalPipe } from '@angular/common';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatChipsModule } from '@angular/material/chips';
import { catchError, forkJoin, of } from 'rxjs';
import { ResumeSkillService } from '../../services/resume-skill.service';
import { SkillService } from '../../../skills/services/skill.service';
import { ResumeSkill, Skill, SKILL_TYPE_LABELS } from '../../../../core/models/skill.model';
import { AddSkillDialogComponent, AddSkillDialogData } from '../add-skill-dialog/add-skill-dialog.component';
import { ConfirmDialogComponent } from '../../../../shared/components/confirm-dialog/confirm-dialog.component';
import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';

@Component({
  selector: 'app-resume-skill-list',
  standalone: true,
  imports: [
    CommonModule,
    DecimalPipe,
    MatDialogModule,
    MatButtonModule,
    MatIconModule,
    MatChipsModule,
    ViLabelPipe
  ],
  templateUrl: './resume-skill-list.component.html',
  styleUrl: './resume-skill-list.component.scss'
})
export class ResumeSkillListComponent implements OnInit {
  @Input({ required: true }) resumeId!: string;

  readonly skills = signal<ResumeSkill[]>([]);
  readonly primarySkills = computed(() => this.skills().filter(skill => skill.primary));
  readonly otherSkills = computed(() => this.skills().filter(skill => !skill.primary));
  skillMap: Record<string, Skill> = {};
  readonly loading = signal(false);

  constructor(
    private skillService: ResumeSkillService,
    private catalogService: SkillService,
    private dialog: MatDialog
  ) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    forkJoin({
      resumeSkills: this.skillService.list(this.resumeId),
      catalog: this.catalogService.list().pipe(catchError(() => of([])))
    }).subscribe({
      next: ({ resumeSkills, catalog }) => {
        this.skills.set(resumeSkills);
        this.skillMap = catalog.reduce((map, s) => ({ ...map, [s.id]: s }), {});
        this.loading.set(false);
      },
      error: () => { this.loading.set(false); }
    });
  }

  skillCategory(skill: ResumeSkill): string {
    return this.skillMap[skill.skillId]?.category ?? SKILL_TYPE_LABELS[skill.skillType];
  }

  openAdd(): void {
    const data: AddSkillDialogData = { resumeId: this.resumeId };
    this.dialog.open(AddSkillDialogComponent, { data, width: '560px' })
      .afterClosed().subscribe(result => {
        if (result) {
          this.skillService.create(this.resumeId, result).subscribe(() => this.load());
        }
      });
  }

  openEdit(skill: ResumeSkill): void {
    const data: AddSkillDialogData = { resumeId: this.resumeId, existing: skill };
    this.dialog.open(AddSkillDialogComponent, { data, width: '560px' })
      .afterClosed().subscribe(result => {
        if (result) {
          this.skillService.update(this.resumeId, skill.id, result).subscribe(() => this.load());
        }
      });
  }

  delete(skill: ResumeSkill): void {
    this.dialog.open(ConfirmDialogComponent, {
      data: { title: 'Gỡ kỹ năng', message: `Gỡ "${skill.skillName}" khỏi CV này?` }
    }).afterClosed().subscribe(confirmed => {
      if (confirmed) {
        this.skillService.delete(this.resumeId, skill.id).subscribe(() => this.load());
      }
    });
  }
}
