import { Injectable, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, Subject, catchError, distinctUntilChanged, map, of, startWith, switchMap } from 'rxjs';
import { AuthService } from './auth.service';
import { ProfileService } from './profile.service';

@Injectable({ providedIn: 'root' })
export class AccountAvatarService {
  private readonly profiles = inject(ProfileService);
  private readonly refresh = new Subject<void>();
  private readonly avatarUrl = signal<string | null>(null);
  private readonly avatarInitial = signal('U');
  private externalUrl: string | null = null;
  private objectUrl: string | null = null;

  readonly url = this.avatarUrl.asReadonly();
  readonly initial = this.avatarInitial.asReadonly();

  constructor() {
    inject(AuthService).currentUser$.pipe(
      distinctUntilChanged((previous, current) =>
        previous?.accountId === current?.accountId && previous?.username === current?.username),
      switchMap(user => {
        this.avatarInitial.set((user?.username.trim() || 'U').charAt(0).toUpperCase());
        this.externalUrl = null;
        this.setImage(null);
        if (!user) return EMPTY;

        return this.refresh.pipe(
          startWith(undefined),
          switchMap(() => this.profiles.getMyProfile().pipe(
            switchMap(profile => {
              const externalUrl = /^https?:\/\//i.test(profile.avatar_url ?? '') ? profile.avatar_url : null;
              const uploadedImage = profile.has_uploaded_avatar
                ? this.profiles.getAvatar().pipe(catchError(() => of(null)))
                : of(null);
              return uploadedImage.pipe(map(image => ({ image, externalUrl })));
            }),
            catchError(() => EMPTY)
          ))
        );
      }),
      takeUntilDestroyed()
    ).subscribe(({ image, externalUrl }) => {
      this.externalUrl = externalUrl;
      this.setImage(image);
    });
  }

  reload(): void {
    this.refresh.next();
  }

  imageFailed(url: string | null): void {
    if (!url || url !== this.url()) return;
    if (this.externalUrl === url) this.externalUrl = null;
    this.setImage(null);
  }

  private setImage(image: Blob | null): void {
    if (this.objectUrl) URL.revokeObjectURL(this.objectUrl);
    this.objectUrl = image ? URL.createObjectURL(image) : null;
    this.avatarUrl.set(this.objectUrl ?? this.externalUrl);
  }
}
