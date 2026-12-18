import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { catchError, finalize, map, of, switchMap } from 'rxjs';
import { ReportPageResponse, ReportSummary } from '../../../../core/models/report.model';
import { AdminService } from '../../../../core/services/admin.service';
import { AuthService } from '../../../../core/services/auth.service';
import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
import { ReportService } from '../../../reports/services/report.service';

@Component({
  standalone: true,
  imports: [DatePipe, DecimalPipe, RouterLink, ViLabelPipe],
  templateUrl: './reports.component.html',
  styleUrl: '../../styles/admin-workspace.scss'
})
export class AdminReportsComponent implements OnInit {
  private readonly reports = inject(ReportService);
  private readonly accounts = inject(AdminService);
  private readonly auth = inject(AuthService);
  page: ReportPageResponse<ReportSummary> | null = null;
  usernames: Record<number, string> = {};
  loading = false;
  error = '';
  usernameLookupFailed = false;

  ngOnInit(): void {
    this.load(0);
  }

  load(page: number): void {
    this.loading = true;
    this.error = '';
    this.usernameLookupFailed = false;
    this.reports.getAdminReports(page).pipe(
      switchMap(response => {
        const ids = [...new Set(response.content.map(report => report.user_id)
          .filter(id => Number.isSafeInteger(id) && id > 0))];
        const usernames = ids.length > 0 && this.auth.hasPermission('admin:accounts:read')
          ? this.accounts.getAccountUsernames(ids)
          : of({});
        return usernames.pipe(
          map(names => ({ response, names, lookupFailed: false })),
          catchError(() => of({ response, names: {}, lookupFailed: true }))
        );
      }),
      finalize(() => { this.loading = false; })
    ).subscribe({
      next: ({ response, names, lookupFailed }) => {
        this.page = response;
        this.usernames = names;
        this.usernameLookupFailed = lookupFailed;
      },
      error: () => { this.error = 'Không tải được danh sách báo cáo.'; }
    });
  }
}
