import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Rol, Usuario, CodigoRecuperacion } from '../models';

@Injectable({ providedIn: 'root' })
export class UsuariosService {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/usuarios`;

  listar(): Observable<Usuario[]> {
    return this.http.get<Usuario[]>(this.url);
  }

  crear(nombre: string, rol: Rol, contrasena: string): Observable<Usuario> {
    return this.http.post<Usuario>(this.url, { nombre, rol, contrasena });
  }

  actualizar(id: number, nombre: string, rol: Rol): Observable<Usuario> {
    return this.http.put<Usuario>(`${this.url}/${id}`, { nombre, rol });
  }

  cambiarEstado(id: number, activo: boolean): Observable<void> {
    return this.http.patch<void>(`${this.url}/${id}/${activo ? 'activar' : 'desactivar'}`, null);
  }

  resetearContrasena(id: number, contrasenaNueva: string): Observable<void> {
    return this.http.put<void>(`${this.url}/${id}/contrasena`, { contrasenaNueva });
  }

  cambiarMiContrasena(contrasenaActual: string, contrasenaNueva: string): Observable<void> {
    return this.http.put<void>(`${this.url}/me/contrasena`, { contrasenaActual, contrasenaNueva });
  }

  /** Un ADMIN genera un código de un solo uso para que ese usuario recupere su contraseña. */
  generarCodigoRecuperacion(id: number): Observable<CodigoRecuperacion> {
    return this.http.post<CodigoRecuperacion>(`${this.url}/${id}/codigo-recuperacion`, null);
  }

  /** Sin sesión: cambia la contraseña con un código de recuperación. */
  recuperarContrasena(nombre: string, codigo: string, contrasenaNueva: string): Observable<void> {
    return this.http.post<void>(`${this.url}/recuperacion`, { nombre, codigo, contrasenaNueva });
  }

  /** Sin sesión: resetea la contraseña de un ADMIN con la clave maestra del servidor. */
  recuperarAdmin(nombre: string, clave: string, contrasenaNueva: string): Observable<void> {
    return this.http.post<void>(`${this.url}/recuperacion/admin`, { nombre, clave, contrasenaNueva });
  }
}
