import { Component, ElementRef, HostListener, OnDestroy, OnInit, ViewChild } from '@angular/core';
import { Router, RouterOutlet, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { AdminQuestionService } from '../../core/services/admin-question.service';
import { ThemeService } from '../../core/services/theme.service';
import { AccountAvatarComponent } from '../../shared/components/account-avatar/account-avatar.component';

interface WorkspaceLink {
  label: string;
  path: string;
  icon: string;
  permission?: string;
  superAdminOnly?: boolean;
}

const USER_NAVIGATION: { title: string; links: WorkspaceLink[] }[] = [
  {
    title: 'Tổng quan',
    links: [{ label: 'Hôm nay', path: '/home', icon: 'space_dashboard' }]
  },
  {
    title: 'Chuẩn bị',
    links: [
      { label: 'Thư viện CV', path: '/resumes', icon: 'description' },
      { label: 'Mô tả công việc', path: '/job-descriptions', icon: 'work_outline' }
    ]
  },
  {
    title: 'Luyện tập',
    links: [
      { label: 'Ngân hàng câu hỏi', path: '/questions', icon: 'quiz' },
      { label: 'Câu hỏi đã gửi', path: '/questions/submitted', icon: 'outbox' },
      { label: 'Phỏng vấn', path: '/interviews', icon: 'forum' },
      { label: 'Báo cáo', path: '/reports', icon: 'bar_chart' }
    ]
  }
];

/** Question-catalog tools an admin reaches from "Danh mục câu hỏi" (/questions/overview). */
const ADMIN_CATALOG_PAGES = ['/questions/overview', '/questions/topics', '/questions/tags', '/questions/difficulties',
  '/questions/articles', '/questions/random-lab', '/questions/bulk-import'];

const ADMIN_NAVIGATION: typeof USER_NAVIGATION = [
  {
    title: 'Quản trị',
    links: [
      { label: 'Tổng quan', path: '/admin', icon: 'space_dashboard' },
      { label: 'Tài khoản', path: '/admin/accounts', icon: 'group', permission: 'admin:accounts:read' },
      { label: 'Câu hỏi', path: '/admin/questions', icon: 'fact_check' },
      { label: 'Danh mục câu hỏi', path: '/questions/overview', icon: 'category' },
      { label: 'Báo cáo', path: '/admin/reports', icon: 'bar_chart' },
      { label: 'Vai trò & quyền', path: '/admin/roles', icon: 'admin_panel_settings', permission: 'admin:roles:read', superAdminOnly: true }
    ]
  }
];

@Component({
  selector: 'app-main-layout',
  standalone: true,
  imports: [RouterOutlet, RouterLink, AccountAvatarComponent],
  templateUrl: './main-layout.component.html',
  styleUrl: './main-layout.component.scss'
})
export class MainLayoutComponent implements OnInit, OnDestroy {
  menuOpen = false;
  navigationOpen = false;
  pendingCount = 0;
  @ViewChild('navigationTrigger') private navigationTrigger!: ElementRef<HTMLButtonElement>;
  @ViewChild('workspaceNavigation') private workspaceNavigation!: ElementRef<HTMLElement>;
  @ViewChild('accountTrigger') private accountTrigger!: ElementRef<HTMLButtonElement>;
  @ViewChild('workspaceContent') private workspaceContent!: ElementRef<HTMLElement>;
  private pollInterval: ReturnType<typeof setInterval> | null = null;
  private countSub: Subscription | null = null;

  constructor(
    public auth: AuthService,
    private adminQuestionService: AdminQuestionService,
    public theme: ThemeService,
    private router: Router
  ) {}

  get homePath(): string {
    return this.auth.isAdmin ? '/admin' : '/home';
  }

  get navigation() {
    if (!this.auth.isAdmin) return USER_NAVIGATION;
    return ADMIN_NAVIGATION.map(group => ({
      ...group,
      links: group.links.filter(link =>
        (!link.superAdminOnly || this.auth.isSuperAdmin)
        && (!link.permission || this.auth.hasPermission(link.permission)))
    }));
  }

  get activeLink(): WorkspaceLink | undefined {
    const path = this.router.url.split(/[?#]/, 1)[0];
    const url = this.auth.isAdmin && ADMIN_CATALOG_PAGES.includes(path) ? '/questions/overview'
      : this.auth.isAdmin && path.startsWith('/questions/') ? '/admin/questions'
      // Users reach the create page from "Câu hỏi đã gửi", not from the bank.
      : path === '/questions/create' ? '/questions/submitted'
      : path;
    return this.navigation.flatMap(group => group.links).reverse().find(
      link => url === link.path || url.startsWith(link.path + '/')
    );
  }

  get workspaceLocation(): string {
    const path = this.router.url.split(/[?#]/, 1)[0];
    if (path === '/account/profile') return 'Hồ sơ';
    if (path === '/account/security') return 'Bảo mật';
    return this.activeLink?.label ?? 'Tài khoản cá nhân';
  }

  ngOnInit(): void {
    if (this.auth.isAdmin) {
      this.adminQuestionService.refreshPendingCount();
      this.countSub = this.adminQuestionService.pendingCount$.subscribe(
        count => { this.pendingCount = count; }
      );
      this.pollInterval = setInterval(() => this.adminQuestionService.refreshPendingCount(), 10_000);
    }
  }

  ngOnDestroy(): void {
    if (this.pollInterval) clearInterval(this.pollInterval);
    this.countSub?.unsubscribe();
  }

  toggleMenu(event: MouseEvent): void {
    event.stopPropagation();
    this.navigationOpen = false;
    this.menuOpen = !this.menuOpen;
  }

  toggleNavigation(event: MouseEvent): void {
    event.stopPropagation();
    this.menuOpen = false;
    this.navigationOpen = !this.navigationOpen;
    if (this.navigationOpen) {
      requestAnimationFrame(() => {
        if (this.navigationOpen) {
          const navigation = this.workspaceNavigation.nativeElement;
          (navigation.querySelector<HTMLAnchorElement>('a.active') ?? navigation.querySelector('a'))?.focus();
        }
      });
    }
  }

  openPage(event: MouseEvent): void {
    if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
    this.navigationOpen = false;
    this.menuOpen = false;
    this.workspaceContent.nativeElement.scrollTop = 0;
    this.focusContent();
  }

  focusContent(): void {
    this.workspaceContent.nativeElement.focus({ preventScroll: true });
  }

  @HostListener('document:click')
  onDocumentClick(): void {
    this.menuOpen = false;
    this.navigationOpen = false;
  }

  @HostListener('document:keydown.escape', ['$event'])
  onEscape(event: KeyboardEvent): void {
    if (this.menuOpen) {
      this.menuOpen = false;
      this.accountTrigger.nativeElement.focus();
      event.preventDefault();
    } else if (this.navigationOpen) {
      this.navigationOpen = false;
      this.navigationTrigger.nativeElement.focus();
      event.preventDefault();
    }
  }

  logout(): void {
    this.menuOpen = false;
    this.auth.logout();
  }
}
