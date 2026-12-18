import { FormBuilder } from '@angular/forms';
import { MatDialogRef } from '@angular/material/dialog';
import { ResumeExperience, ResumeExperienceRequest } from '../../../../core/models/experience.model';
import { ExperienceFormComponent } from './experience-form.component';

describe('ExperienceFormComponent with the resume API', () => {
  const saved: ResumeExperience = {
    id: 'experience-1',
    resumeId: 'resume-1',
    company: 'Example',
    title: 'Developer',
    startDate: '2020-02-01',
    endDate: '2022-05-01',
    current: false,
    type: 'INTERNSHIP',
    updatedAt: '2022-05-01T00:00:00Z'
  };
  let dialog: jasmine.SpyObj<MatDialogRef<ExperienceFormComponent, ResumeExperienceRequest | null>>;
  let component: ExperienceFormComponent;

  beforeEach(() => {
    dialog = jasmine.createSpyObj('MatDialogRef', ['close']);
    component = new ExperienceFormComponent(dialog, { resumeId: saved.resumeId, experience: saved }, new FormBuilder());
  });

  it('preserves the calendar dates and experience type when saving an existing entry', () => {
    expect(component.startDate.value.getDate()).toBe(1);

    component.submit();

    expect(dialog.close).toHaveBeenCalledOnceWith({
      company: 'Example', title: 'Developer', startDate: '2020-02-01', endDate: '2022-05-01',
      current: false, type: 'INTERNSHIP'
    });
  });

  it('clears the end date when marked as current', () => {
    component.form.get('current')!.setValue(true);

    component.submit();

    expect(component.endDate.disabled).toBeTrue();
    expect(dialog.close).toHaveBeenCalledOnceWith({
      company: 'Example', title: 'Developer', startDate: '2020-02-01', endDate: null,
      current: true, type: 'INTERNSHIP'
    });
  });
});
