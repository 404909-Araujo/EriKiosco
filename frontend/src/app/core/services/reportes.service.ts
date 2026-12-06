import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ProductoVendido, ReporteGastos, ReporteVentas } from '../models';

@Injectable({ providedIn: 'root' })
export class ReportesService {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/reportes`;

  ventas(desde: string, hasta: string): Observable<ReporteVentas> {
    return this.http.get<ReporteVentas>(`${this.url}/ventas`, { params: { desde, hasta } });
  }

  gastos(desde: string, hasta: string): Observable<ReporteGastos> {
    return this.http.get<ReporteGastos>(`${this.url}/gastos`, { params: { desde, hasta } });
  }

  masVendidos(desde: string, hasta: string, limite = 10): Observable<ProductoVendido[]> {
    const params = new HttpParams().set('desde', desde).set('hasta', hasta).set('limite', limite);
    return this.http.get<ProductoVendido[]>(`${this.url}/productos-mas-vendidos`, { params });
  }
}
