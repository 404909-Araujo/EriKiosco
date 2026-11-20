import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, catchError, of, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Caja, MovimientoCaja, Pagina, TipoMovimiento } from '../models';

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

  registrarMovimiento(tipo: TipoMovimiento, monto: number, motivo: string): Observable<MovimientoCaja> {
    return this.http.post<MovimientoCaja>(`${this.url}/movimientos`, { tipo, monto, motivo });
  }

  /** Anula un movimiento de la caja abierta (solo ADMIN). */
  anularMovimiento(id: number): Observable<MovimientoCaja> {
    return this.http.patch<MovimientoCaja>(`${this.url}/movimientos/${id}/anular`, null);
  }

  historial(pagina = 0, tamano = 15): Observable<Pagina<Caja>> {
    return this.http.get<Pagina<Caja>>(this.url, { params: { pagina, tamano } });
  }
}
