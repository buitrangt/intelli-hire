import { Component, effect, HostListener, inject, signal, untracked } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map } from 'rxjs';
import { Api } from './api';
import { ModerationCount } from './moderation-count';

const candidateLinks = [
  { title: 'Chuẩn bị', links: [
    { label: 'Thư viện CV', url: '/resumes', icon: 'description' },
    { label: 'Mô tả công việc', url: '/job-descriptions', icon: 'work_outline' }
  ] },
  { title: 'Luyện tập', links: [
    { label: 'Ngân hàng câu hỏi', url: '/questions', icon: 'quiz' },
    { label: 'Câu hỏi đã gửi', url: '/questions/submitted', icon: 'outbox' },
    { label: 'Phỏng vấn', url: '/interviews', icon: 'forum' },
    { label: 'Báo cáo', url: '/reports', icon: 'bar_chart' }
  ] }
];
const staffLinks = [{ title: 'Quản trị', links: [
  { label: 'Tài khoản', url: '/admin/accounts', icon: 'group' },
  { label: 'Câu hỏi', url: '/admin/questions', icon: 'fact_check' }
] }];

@Component({
  imports: [RouterLink, RouterOutlet],
  template: `
    <a class="skip-link" href="#noi-dung" (click)="skip($event, content)">Đến nội dung chính</a>
    <div class="workspace">
      <aside class="sidebar">
        <a class="wordmark" [routerLink]="api.home()">Intelli<span>Hire</span></a>
        <nav aria-label="Điều hướng chính">
          @for (group of groups; track group.title) {
            <div class="nav-group">
              <h2>{{ group.title }}</h2>
              @for (link of group.links; track link.url) {
                <a [routerLink]="link.url" [class.active]="active(link.url)"
                   [attr.aria-current]="active(link.url) ? 'page' : null">
                  <span class="material-icons" aria-hidden="true">{{ link.icon }}</span>{{ link.label }}
                  @if (link.url === '/admin/questions' && (count.pending() ?? 0) > 0) {
                    <span class="nav-counter" [attr.aria-label]="count.pending() + ' câu chờ duyệt'">{{ count.pending() }}</span>
                  }
                </a>
              }
            </div>
          }
        </nav>
      </aside>
      <div class="workspace-main">
        <header class="topbar">
          <span>{{ locationLabel }}</span>
          <div class="account">
            <button #trigger class="button account-trigger" type="button"
                    [attr.aria-expanded]="menuOpen()" (click)="menuOpen.set(!menuOpen())">
              <span class="avatar" aria-hidden="true">{{ initial }}</span>
              {{ api.session()?.username || 'Tài khoản' }}
              <span class="material-icons" aria-hidden="true">expand_more</span>
            </button>
            @if (menuOpen()) {
              <div class="account-popover" (keydown.escape)="menuOpen.set(false); trigger.focus()">
                <a class="button" routerLink="/account/profile" (click)="menuOpen.set(false)">Hồ sơ</a>
                <a class="button" routerLink="/account/security" (click)="menuOpen.set(false)">Bảo mật</a>
                <button class="button secondary" type="button" (click)="logout()">Đăng xuất</button>
              </div>
            }
          </div>
        </header>
        <main class="page" tabindex="-1" id="noi-dung" #content><router-outlet /></main>
      </div>
    </div>
  `
})
export class Workspace {
  readonly api = inject(Api);
  readonly count = inject(ModerationCount);
  private readonly router = inject(Router);
  private readonly url = toSignal(this.router.events.pipe(
    filter((event): event is NavigationEnd => event instanceof NavigationEnd),
    map(event => event.urlAfterRedirects)
  ), { initialValue: this.router.url });

  readonly menuOpen = signal(false);
  get groups() { return this.api.isAdmin() ? staffLinks : candidateLinks; }

  constructor() {
    effect(() => {
      if (!this.api.session()) void this.router.navigateByUrl('/auth/login');
    });
    effect(() => {
      const path = this.url();
      if (this.api.isAdmin() && path.startsWith('/admin')) {
        untracked(() => void this.count.refresh());
      }
    });
  }

  get initial(): string {
    return [...(this.api.session()?.username || 'T')][0].toLocaleUpperCase('vi');
  }

  get locationLabel(): string {
    if (this.active('/account/profile')) return 'Hồ sơ';
    if (this.active('/account/security')) return 'Bảo mật';
    return this.groups.flatMap(group => group.links).find(link => this.active(link.url))?.label ?? 'IntelliHire';
  }

  active(path: string): boolean {
    const current = this.url().split(/[?#]/, 1)[0];
    if (path === '/admin/questions' && this.api.isAdmin() && current.startsWith('/questions')) return true;
    if (path === '/questions' && current === '/questions/submitted') return false;
    return current === path || current.startsWith(path + '/');
  }

  skip(event: Event, content: HTMLElement): void {
    event.preventDefault();
    content.focus();
  }

  @HostListener('document:click', ['$event'])
  closeOutside(event: MouseEvent): void {
    if (event.target instanceof Element && !event.target.closest('.account')) this.menuOpen.set(false);
  }

  async logout(): Promise<void> {
    this.menuOpen.set(false);
    try {
      await this.api.logout();
    } catch {
      this.api.clearSession();
    } finally {
      await this.router.navigateByUrl('/auth/login');
    }
  }
}
