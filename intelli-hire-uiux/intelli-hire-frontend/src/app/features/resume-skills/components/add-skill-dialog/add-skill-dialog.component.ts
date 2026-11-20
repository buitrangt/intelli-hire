import { Component, Inject, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { MatDialogRef, MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatSelectModule } from '@angular/material/select';
import { MatAutocompleteModule } from '@angular/material/autocomplete';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { Subject, of } from 'rxjs';
import { debounceTime, switchMap, distinctUntilChanged, takeUntil, catchError } from 'rxjs/operators';
import { SkillService } from '../../../skills/services/skill.service';
import { Skill, ResumeSkill, ResumeSkillRequest, ProficiencyLevel, SKILL_TYPE_LABELS } from '../../../../core/models/skill.model';
import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';

export interface AddSkillDialogData {
  resumeId: string;
  existing?: ResumeSkill;
}

@Component({
  selector: 'app-add-skill-dialog',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatSelectModule,
    MatAutocompleteModule,
    MatCheckboxModule,
    ViLabelPipe
  ],
  templateUrl: './add-skill-dialog.component.html',
  styleUrl: './add-skill-dialog.component.scss'
})
export class AddSkillDialogComponent implements OnInit, OnDestroy {
  form: FormGroup;
  filteredSkills: Skill[] = [];
  selectedSkill: Skill | null = null;
  searching = false;
  readonly proficiencyLevels = Object.values(ProficiencyLevel);
  readonly skillTypes = SKILL_TYPE_LABELS;

  private searchInput$ = new Subject<string>();
  private destroy$ = new Subject<void>();

  constructor(
    private fb: FormBuilder,
    private dialogRef: MatDialogRef<AddSkillDialogComponent, ResumeSkillRequest>,
    @Inject(MAT_DIALOG_DATA) public data: AddSkillDialogData,
    private skillService: SkillService
  ) {
    const ex = data.existing;
    this.form = this.fb.group({
      skillSearch: [ex?.skillName ?? '', Validators.required],
      skillType: [ex?.skillType ?? 'TECHNICAL'],
      proficiencyLevel: [ex ? ex.proficiencyLevel ?? null : ProficiencyLevel.INTERMEDIATE],
      yearsExperience: [ex ? ex.yearsExperience ?? null : 1, [
        Validators.min(0), Validators.max(50), Validators.pattern(/^\d+(?:\.\d)?$/)
      ]],
      primary: [ex?.primary ?? false]
    });
  }

  ngOnInit(): void {
    this.searchInput$.pipe(
      debounceTime(300),
      distinctUntilChanged(),
      switchMap(q => {
        if (!q || q.length < 1) return of([]);
        this.searching = true;
        return this.skillService.search(q).pipe(catchError(() => of([])));
      }),
      takeUntil(this.destroy$)
    ).subscribe(skills => {
      this.filteredSkills = skills;
      this.searching = false;
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  onSearchInput(value: string): void {
    if (this.selectedSkill && this.selectedSkill.name !== value) {
      this.selectedSkill = null;
    }
    this.searchInput$.next(value.trim());
  }

  selectSkill(skill: Skill): void {
    this.selectedSkill = skill;
    this.form.patchValue({ skillSearch: skill.name });
    this.filteredSkills = [];
  }

  displayFn(skill: Skill | string): string {
    if (typeof skill === 'string') return skill;
    return skill?.name ?? '';
  }

  submit(): void {
    const { skillSearch, skillType, proficiencyLevel, yearsExperience, primary } = this.form.value;
    const skillId = this.data.existing?.skillId ?? this.selectedSkill?.id;
    const skillName = typeof skillSearch === 'string' ? skillSearch.trim() : '';
    if (this.form.invalid || (!skillId && !skillName)) {
      this.form.markAllAsTouched();
      return;
    }
    this.dialogRef.close({
      ...(skillId ? { skillId } : { skillName, skillType }),
      proficiencyLevel: proficiencyLevel ?? null,
      yearsExperience: yearsExperience ?? null,
      primary
    });
  }

  cancel(): void {
    this.dialogRef.close();
  }

  get isEdit(): boolean {
    return !!this.data.existing;
  }

  get hasTypedSkill(): boolean {
    const value = this.form.get('skillSearch')?.value;
    return !this.isEdit && !this.selectedSkill && typeof value === 'string' && !!value.trim();
  }
}
