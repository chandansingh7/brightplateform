import { Component, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { catchError, map, of } from 'rxjs';
import {
  BrightrailAlertComponent,
  BrightrailCardComponent,
  BrightrailCardContentComponent,
  BrightrailCardHeaderComponent,
  BrightrailCardHeaderTitleDirective,
  BrightrailSkeletonComponent,
} from 'brightrail';
import { PlatformApiService } from '../services/platform-api.service';

@Component({
  selector: 'app-dashboard-page',
  standalone: true,
  imports: [
    BrightrailCardComponent,
    BrightrailCardHeaderComponent,
    BrightrailCardHeaderTitleDirective,
    BrightrailCardContentComponent,
    BrightrailAlertComponent,
    BrightrailSkeletonComponent,
  ],
  templateUrl: './dashboard-page.component.html',
})
export class DashboardPageComponent {
  private readonly platformApi = inject(PlatformApiService);

  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  readonly health = toSignal(
    this.platformApi.fetchHealth().pipe(
      map((response) => {
        this.loading.set(false);
        return response;
      }),
      catchError((err: Error) => {
        this.loading.set(false);
        this.error.set(err.message ?? 'Could not reach BrightGate');
        return of(null);
      }),
    ),
    { initialValue: null },
  );

  readonly discovery = toSignal(
    this.platformApi.fetchDiscovery().pipe(catchError(() => of(null))),
    { initialValue: null },
  );
}
