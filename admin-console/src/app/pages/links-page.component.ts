import { Component } from '@angular/core';
import {
  BrightrailCardComponent,
  BrightrailCardContentComponent,
  BrightrailCardHeaderComponent,
  BrightrailCardHeaderTitleDirective,
} from 'brightrail';

interface PlatformLink {
  label: string;
  href: string;
  description: string;
}

@Component({
  selector: 'app-links-page',
  standalone: true,
  imports: [
    BrightrailCardComponent,
    BrightrailCardHeaderComponent,
    BrightrailCardHeaderTitleDirective,
    BrightrailCardContentComponent,
  ],
  templateUrl: './links-page.component.html',
})
export class LinksPageComponent {
  readonly links: PlatformLink[] = [
    {
      label: 'Developer portal',
      href: '/portal',
      description: 'Register OIDC apps, users, IdPs, SCIM tokens, branding.',
    },
    {
      label: 'Universal login',
      href: '/login',
      description: 'End-user OAuth login page for connected applications.',
    },
    {
      label: 'Health',
      href: '/health',
      description: 'BrightGate liveness JSON endpoint.',
    },
    {
      label: 'OIDC discovery',
      href: '/.well-known/openid-configuration',
      description: 'OpenID Provider metadata for client apps.',
    },
    {
      label: 'SCIM config',
      href: '/scim/v2/ServiceProviderConfig',
      description: 'SCIM capabilities when provisioning is enabled.',
    },
    {
      label: 'API docs',
      href: '/swagger-ui',
      description: 'Swagger UI for OAuth, SCIM, and internal APIs.',
    },
  ];
}
