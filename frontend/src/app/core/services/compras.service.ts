import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Compra, FormaPagoCompra } from '../models';

export interface NuevaCompra {
  proveedorId: number;
  /** EFECTIVO_CAJA registra el egreso; las otras formas no mueven la caja */
  formaPago: FormaPagoCompra;
  items: { productoId: number; cantidad: number; precioUnitario: number }[];
}

@Injectable({ providedIn: 'root' })
export class ComprasService {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/compras`;

  listar(fecha?: string): Observable<Compra[]> {
    const params = fecha ? new HttpParams().set('fecha', fecha) : undefined;
    return this.http.get<Compra[]>(this.url, { params });
  }

  registrar(compra: NuevaCompra): Observable<Compra> {
    return this.http.post<Compra>(this.url, compra);
  }

  anular(id: number): Observable<Compra> {
    return this.http.patch<Compra>(`${this.url}/${id}/anular`, null);
  }
}
