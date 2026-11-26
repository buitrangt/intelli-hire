import { AsyncPipe, DecimalPipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { AdminQuestionService } from '../../../../core/services/admin-question.service';
import { AdminService } from '../../../../core/services/admin.service';
import { AuthService } from '../../../../core/services/auth.service';
import { ReportService } from '../../../reports/services/report.service';

@Component({
  standalone: true,
  imports: [AsyncPipe, DecimalPipe, RouterLink],
  templateUrl: './overview.component.html',
  styleUrl: '../../styles/admin-workspace.scss'
})
export class AdminOverviewComponent {
  private readonly admin = inject(AdminService);
  private readonly questions = inject(AdminQuestionService);
  private readonly reports = inject(ReportService);
  private readonly auth = inject(AuthService);

  readonly metrics = [
    {
      label: this.auth.isSuperAdmin ? 'Tài khoản đang hoạt động' : 'Tài khoản người dùng đang hoạt động',
      link: '/admin/accounts',
      action: 'Xem tài khoản',
      value: this.admin.listAccounts(0, 1, 'ACTIVE').pipe(map(page => page.totalElements), catchError(() => of('error' as const)))
    },
    {
      label: 'Câu hỏi chờ duyệt',
      link: '/admin/questions',
      action: 'Duyệt câu hỏi',
      value: this.questions.getPendingCount().pipe(catchError(() => of('error' as const)))
    },
    {
      label: 'Báo cáo phỏng vấn',
      link: '/admin/reports',
      action: 'Xem báo cáo',
      value: this.reports.getAdminReports(0, 1).pipe(map(page => page.total_elements), catchError(() => of('error' as const)))
    }
  ].filter(metric => metric.link !== '/admin/accounts' || this.auth.hasPermission('admin:accounts:read'));
}
