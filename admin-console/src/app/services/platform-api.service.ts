import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { HealthResponse, OpenIdConfiguration } from '../models/platform.models';

@Injectable({ providedIn: 'root' })
export class PlatformApiService {
  private readonly http = inject(HttpClient);

  fetchHealth(): Observable<HealthResponse> {
    return this.http.get<HealthResponse>('/health');
  }

  fetchDiscovery(): Observable<OpenIdConfiguration> {
    return this.http.get<OpenIdConfiguration>('/.well-known/openid-configuration');
  }
}
