import { TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { PlatformApiService } from './platform-api.service';

describe('PlatformApiService', () => {
  let service: PlatformApiService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
    });
    service = TestBed.inject(PlatformApiService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('fetchHealth calls /health', () => {
    service.fetchHealth().subscribe((response) => {
      expect(response.status).toBe('UP');
    });

    const request = httpMock.expectOne('/health');
    expect(request.request.method).toBe('GET');
    request.flush({ service: 'brightgate', status: 'UP' });
  });

  it('fetchDiscovery calls openid-configuration', () => {
    service.fetchDiscovery().subscribe((response) => {
      expect(response.issuer).toBe('http://localhost:8080');
    });

    const request = httpMock.expectOne('/.well-known/openid-configuration');
    request.flush({ issuer: 'http://localhost:8080' });
  });
});
