import { provideLocationMocks } from '@angular/common/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { fakeAsync, TestBed, tick } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { RegisterComponent } from '../register/register.component';
import { VerifyEmailComponent } from './verify-email.component';

describe('Xác minh email sau đăng ký', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  const email = 'candidate@example.com';
  const resendUrl = '/api/v1/auth/resend-verification';

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideLocationMocks(), provideHttpClient(), provideHttpClientTesting(),
        provideRouter([
          { path: 'auth/register', component: RegisterComponent },
          { path: 'auth/verify-email', component: VerifyEmailComponent }
        ])
      ]
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('chuyển sang xác minh sau đăng ký và chỉ cho gửi lại sau đủ 60 giây', fakeAsync(() => {
    let register!: RegisterComponent;
    RouterTestingHarness.create().then(async result => {
      harness = result;
      register = await harness.navigateByUrl('/auth/register', RegisterComponent);
    });
    tick();
    register.form.patchValue({
      email, username: 'candidate', password: 'Password123!', confirmPassword: 'Password123!'
    });
    register.submit();
    http.expectOne('/api/v1/auth/register').flush({
      data: { account_id: 1, email, username: 'candidate', message: 'Đăng ký thành công' }
    });
    tick();
    harness.detectChanges();

    const router = TestBed.inject(Router);
    expect(router.url).toBe('/auth/verify-email');
    if (router.url !== '/auth/verify-email') return;

    const page = harness.routeNativeElement!;
    const button = page.querySelector<HTMLButtonElement>('button[type=submit]')!;
    expect(page.querySelector<HTMLInputElement>('input[type=email]')?.value).toBe(email);
    expect(button.disabled).toBeTrue();
    expect(button.textContent).toContain('60 giây');

    tick(59_000);
    harness.detectChanges();
    button.click();
    http.expectNone(resendUrl);
    expect(button.disabled).toBeTrue();
    expect(button.textContent).toContain('1 giây');

    tick(1_000);
    harness.detectChanges();
    expect(button.disabled).toBeFalse();
    button.click();
    const resend = http.expectOne({ method: 'POST', url: resendUrl });
    expect(resend.request.body).toEqual({ email });
    resend.flush({ data: null });
    harness.detectChanges();

    expect(button.disabled).toBeTrue();
    expect(button.textContent).toContain('60 giây');
    tick(60_000);
    harness.detectChanges();
    expect(button.disabled).toBeFalse();
  }));
});
