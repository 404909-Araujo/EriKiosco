import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AjusteStock, MotivoAjusteStock } from '../models';

export interface NuevoAjusteStock {
  productoId: number;
  cantidad: number;
  motivo: MotivoAjusteStock;
  detalle?: string | null;
}

/** Bajas de stock sin venta (consumo propio, rotura, vencimiento). Solo ADMIN. */
@Injectable({ providedIn: 'root' })
export class AjustesStockService {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/ajustes-stock`;

  listar(fecha?: string): Observable<AjusteStock[]> {
    const params = fecha ? new HttpParams().set('fecha', fecha) : undefined;
    return this.http.get<AjusteStock[]>(this.url, { params });
  }

  registrar(ajuste: NuevoAjusteStock): Observable<AjusteStock> {
    return this.http.post<AjusteStock>(this.url, ajuste);
  }

  anular(id: number): Observable<AjusteStock> {
    return this.http.patch<AjusteStock>(`${this.url}/${id}/anular`, null);
  }
}
