import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environments/environment';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';
import { LinkedOAuthProvider } from '../models/auth.model';
import { PasswordStatus, Profile, UpdateProfileRequest } from '../models/profile.model';

@Injectable({ providedIn: 'root' })
export class ProfileService {
  constructor(private api: ApiService, private http: HttpClient) {}

  getMyProfile(): Observable<Profile> {
    return this.api.get<Profile>('/v1/profiles/me');
  }

  updateMyProfile(request: UpdateProfileRequest): Observable<Profile> {
    return this.api.put<Profile>('/v1/profiles/me', request);
  }

  uploadAvatar(file: File): Observable<void> {
    const body = new FormData();
    body.append('file', file);
    return this.api.post<void>('/v1/profiles/me/avatar', body);
  }

  getAvatar(): Observable<Blob> {
    return this.http.get(`${environment.apiUrl}/v1/profiles/me/avatar`, { responseType: 'blob' });
  }

  getPasswordStatus(): Observable<PasswordStatus> {
    return this.api.get<PasswordStatus>('/v1/accounts/me/password');
  }

  getLinkedProviders(): Observable<LinkedOAuthProvider[]> {
    return this.api.get<LinkedOAuthProvider[]>('/v1/oauth/me/providers');
  }

  unlinkProvider(provider: string): Observable<void> {
    return this.api.delete<void>(`/v1/oauth/${provider}/unlink`);
  }
}
