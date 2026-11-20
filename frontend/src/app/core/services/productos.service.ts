import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { PrecioNuevo, Producto, Redondeo } from '../models';

export type ProductoForm = Omit<Producto, 'id' | 'activo'>;

export interface PedidoVistaPrevia {
  porcentaje: number;
  redondeo: Redondeo;
  categoria: string | null;
  idProveedor: number | null;
}

export interface PedidoAplicarPrecios {
  porcentaje: number;
  redondeo: Redondeo;
  productos: { productoId: number; precioActual: number }[];
}

@Injectable({ providedIn: 'root' })
export class ProductosService {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/productos`;

  listar(buscar = '', soloActivos = false): Observable<Producto[]> {
    let params = new HttpParams().set('soloActivos', soloActivos);
    if (buscar.trim()) params = params.set('buscar', buscar.trim());
    return this.http.get<Producto[]>(this.url, { params });
  }

  porCodigo(codigo: string): Observable<Producto> {
    return this.http.get<Producto>(`${this.url}/codigo/${encodeURIComponent(codigo)}`);
  }

  stockBajo(): Observable<Producto[]> {
    return this.http.get<Producto[]>(`${this.url}/stock-bajo`);
  }

  crear(p: ProductoForm): Observable<Producto> {
    return this.http.post<Producto>(this.url, p);
  }

  actualizar(id: number, p: ProductoForm): Observable<Producto> {
    return this.http.put<Producto>(`${this.url}/${id}`, p);
  }

  cambiarEstado(id: number, activo: boolean): Observable<void> {
    return this.http.patch<void>(`${this.url}/${id}/${activo ? 'activar' : 'desactivar'}`, null);
  }

  vistaPreviaDePrecios(pedido: PedidoVistaPrevia): Observable<PrecioNuevo[]> {
    return this.http.post<PrecioNuevo[]>(`${this.url}/precios/vista-previa`, pedido);
  }

  aplicarPrecios(pedido: PedidoAplicarPrecios): Observable<PrecioNuevo[]> {
    return this.http.post<PrecioNuevo[]>(`${this.url}/precios/aplicar`, pedido);
  }
}
