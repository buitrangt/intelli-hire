import { Component, LOCALE_ID } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { registerLocaleData } from '@angular/common';
import localeVi from '@angular/common/locales/vi';
import { bootstrapApplication } from '@angular/platform-browser';
import { provideRouter, RouterOutlet } from '@angular/router';
import { routes } from './routes';

registerLocaleData(localeVi);

@Component({ selector: 'ih-app', imports: [RouterOutlet], template: '<router-outlet />' })
class App {}

bootstrapApplication(App, {
  providers: [provideHttpClient(), provideRouter(routes), { provide: LOCALE_ID, useValue: 'vi' }]
}).catch(console.error);
