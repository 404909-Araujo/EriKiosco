import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Proveedor } from '../models';

export type ProveedorForm = Omit<Proveedor, 'id' | 'activo'>;

@Injectable({ providedIn: 'root' })
export class ProveedoresService {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/proveedores`;

  listar(): Observable<Proveedor[]> {
    return this.http.get<Proveedor[]>(this.url);
  }

  crear(p: ProveedorForm): Observable<Proveedor> {
    return this.http.post<Proveedor>(this.url, p);
  }

  actualizar(id: number, p: ProveedorForm): Observable<Proveedor> {
    return this.http.put<Proveedor>(`${this.url}/${id}`, p);
  }

  cambiarEstado(id: number, activo: boolean): Observable<void> {
    return this.http.patch<void>(`${this.url}/${id}/${activo ? 'activar' : 'desactivar'}`, null);
  }
}
