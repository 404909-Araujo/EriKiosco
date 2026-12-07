import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { MetodoPago, Venta } from '../models';

export interface NuevaVenta {
  metodoPago: MetodoPago;
  /** Productos sueltos o cajas cerradas. */
  items: { productoId: number; cantidad: number; porCaja?: boolean }[];
  /** Promociones completas. */
  promociones: { promocionId: number; cantidad: number }[];
}

@Injectable({ providedIn: 'root' })
export class VentasService {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/ventas`;

  /** Sin fecha trae todas las ventas activas; con fecha (AAAA-MM-DD), solo las de ese día. */
  listar(fecha?: string): Observable<Venta[]> {
    const params = fecha ? new HttpParams().set('fecha', fecha) : undefined;
    return this.http.get<Venta[]>(this.url, { params });
  }

  registrar(venta: NuevaVenta): Observable<Venta> {
    return this.http.post<Venta>(this.url, venta);
  }

  anular(id: number): Observable<Venta> {
    return this.http.patch<Venta>(`${this.url}/${id}/anular`, null);
  }
}
