import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import {
  CreateHostRequest,
  Host,
  UpdateHostAssignmentsRequest,
  UpdateHostRequest,
  UpdateHostStatusRequest
} from '../models';

@Injectable({ providedIn: 'root' })
export class HostService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/organizer/hosts`;

  list(): Observable<Host[]> {
    return this.http.get<Host[]>(this.baseUrl);
  }

  create(payload: CreateHostRequest): Observable<Host> {
    return this.http.post<Host>(this.baseUrl, payload);
  }

  update(hostId: string, payload: UpdateHostRequest): Observable<Host> {
    return this.http.put<Host>(`${this.baseUrl}/${hostId}`, payload);
  }

  delete(hostId: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${hostId}`);
  }

  updateAssignments(hostId: string, payload: UpdateHostAssignmentsRequest): Observable<Host> {
    return this.http.put<Host>(`${this.baseUrl}/${hostId}/assignments`, payload);
  }

  updateStatus(hostId: string, payload: UpdateHostStatusRequest): Observable<Host> {
    return this.http.patch<Host>(`${this.baseUrl}/${hostId}/status`, payload);
  }

  resendInvitation(hostId: string): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${hostId}/resend-invitation`, {});
  }
}
