import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, catchError, of, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Caja } from '../models';

@Injectable({ providedIn: 'root' })
export class CajaService {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/caja`;

  /** La caja abierta, o null si no hay ninguna (el backend responde 404). */
  actual(): Observable<Caja | null> {
    return this.http.get<Caja>(`${this.url}/actual`).pipe(
      catchError((err: HttpErrorResponse) => err.status === 404 ? of(null) : throwError(() => err))
    );
  }

  abrir(montoInicial: number): Observable<Caja> {
    return this.http.post<Caja>(`${this.url}/abrir`, { montoInicial });
  }

  cerrar(efectivoContado: number, observaciones: string): Observable<Caja> {
    return this.http.post<Caja>(`${this.url}/cerrar`, { efectivoContado, observaciones: observaciones || null });
  }

  /** Corrige el efectivo contado y las observaciones de una caja ya cerrada (solo ADMIN). */
  corregirArqueo(id: number, efectivoContado: number, observaciones: string): Observable<Caja> {
    return this.http.put<Caja>(`${this.url}/${id}/arqueo`, { efectivoContado, observaciones: observaciones || null });
  }

  historial(): Observable<Caja[]> {
    return this.http.get<Caja[]>(this.url);
  }
}
