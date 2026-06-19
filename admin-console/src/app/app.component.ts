import { Component, inject } from '@angular/core';
import { Router, RouterOutlet } from '@angular/router';
import {
  BrightrailAppShellComponent,
  BrightrailBadgeComponent,
  BrightrailButtonComponent,
  BrightrailPageHeaderActionsDirective,
  BrightrailPageHeaderComponent,
  BrightrailPageSubtitleDirective,
  BrightrailPageTitleDirective,
  BrightrailSidebarComponent,
  BrightrailTopBarComponent,
} from 'brightrail';

interface NavItem {
  label: string;
  path: string;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [
    RouterOutlet,
    BrightrailAppShellComponent,
    BrightrailTopBarComponent,
    BrightrailSidebarComponent,
    BrightrailPageHeaderComponent,
    BrightrailPageTitleDirective,
    BrightrailPageSubtitleDirective,
    BrightrailPageHeaderActionsDirective,
    BrightrailButtonComponent,
    BrightrailBadgeComponent,
  ],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss',
})
export class AppComponent {
  private readonly router = inject(Router);

  readonly navItems: NavItem[] = [
    { label: 'Dashboard', path: '/' },
    { label: 'Platform links', path: '/links' },
  ];

  readonly externalLinks = [
    { label: 'Developer portal', href: '/portal' },
    { label: 'OIDC discovery', href: '/.well-known/openid-configuration' },
  ];

  navigate(path: string): void {
    void this.router.navigateByUrl(path);
  }

  openExternal(href: string): void {
    window.location.assign(href);
  }

  isActive(path: string): boolean {
    return this.router.url === path || (path !== '/' && this.router.url.startsWith(path));
  }
}
