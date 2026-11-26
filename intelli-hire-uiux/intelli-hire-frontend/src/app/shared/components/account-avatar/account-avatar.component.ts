import { Component, inject } from '@angular/core';
import { AccountAvatarService } from '../../../core/services/account-avatar.service';

@Component({
  selector: 'app-account-avatar',
  standalone: true,
  template: `
    @if (avatar.url(); as url) {
      <img #image [src]="url" alt="" referrerpolicy="no-referrer"
           (error)="avatar.imageFailed(image.getAttribute('src'))" />
    } @else {
      {{ avatar.initial() }}
    }
  `,
  styles: `
    :host {
      display: grid;
      flex: none;
      width: var(--avatar-size, 30px);
      height: var(--avatar-size, 30px);
      place-items: center;
      overflow: hidden;
      border-radius: var(--radius-sm);
      background: var(--cyan-glow);
      color: var(--brand-bright);
      font-weight: 700;
    }

    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }
  `
})
export class AccountAvatarComponent {
  readonly avatar = inject(AccountAvatarService);
}
