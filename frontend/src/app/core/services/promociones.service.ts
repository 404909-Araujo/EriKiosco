import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Promocion } from '../models';

export interface PromocionForm {
  nombre: string;
  precio: number;
  fechaDesde: string | null;
  fechaHasta: string | null;
  cortaAlAgotarStock: boolean;
  items: { productoId: number; cantidad: number }[];
}

@Injectable({ providedIn: 'root' })
export class PromocionesService {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/promociones`;

  /** Con soloVigentes trae únicamente las que se pueden vender hoy. */
  listar(soloVigentes = false): Observable<Promocion[]> {
    return this.http.get<Promocion[]>(this.url, { params: { soloVigentes } });
  }

  crear(p: PromocionForm): Observable<Promocion> {
    return this.http.post<Promocion>(this.url, p);
  }

  actualizar(id: number, p: PromocionForm): Observable<Promocion> {
    return this.http.put<Promocion>(`${this.url}/${id}`, p);
  }

  cambiarEstado(id: number, activo: boolean): Observable<void> {
    return this.http.patch<void>(`${this.url}/${id}/${activo ? 'activar' : 'desactivar'}`, null);
  }
}
