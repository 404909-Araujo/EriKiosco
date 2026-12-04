import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { LoginResponse } from './models';

const CLAVE = 'erikiosco.sesion';
const CLAVE_USUARIO = 'erikiosco.usuario';

/** Sesión del usuario logueado. El token se guarda en localStorage para sobrevivir a un F5. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);

  private sesion = signal<LoginResponse | null>(this.leerSesionGuardada());

  readonly usuario = this.sesion.asReadonly();
  readonly logueado = computed(() => this.sesion() !== null);
  readonly esAdmin = computed(() => this.sesion()?.rol === 'ADMIN');

  get token(): string | null {
    return this.sesion()?.token ?? null;
  }

  login(nombre: string, contrasena: string): Observable<LoginResponse> {
    return this.http
      .post<LoginResponse>(`${environment.apiUrl}/usuarios/login`, { nombre, contrasena })
      .pipe(tap(r => this.iniciarSesion(r)));
  }

  /** Si la base está vacía, la pantalla de login tiene que ofrecer crear el primer ADMIN. */
  requiereAdminInicial(): Observable<{ requiereAdmin: boolean }> {
    return this.http.get<{ requiereAdmin: boolean }>(`${environment.apiUrl}/usuarios/primer-admin`);
  }

  /** Crea el primer ADMIN (solo con la base vacía) y deja la sesión iniciada. */
  crearAdminInicial(nombre: string, contrasena: string): Observable<LoginResponse> {
    return this.http
      .post<LoginResponse>(`${environment.apiUrl}/usuarios/primer-admin`, { nombre, contrasena })
      .pipe(tap(r => this.iniciarSesion(r)));
  }

  /** Pide una cuenta de cajero; queda inactiva hasta que un ADMIN la active. */
  solicitarCuenta(nombre: string, contrasena: string): Observable<{ mensaje: string }> {
    return this.http.post<{ mensaje: string }>(`${environment.apiUrl}/usuarios/solicitar-cuenta`, {
      nombre,
      contrasena,
    });
  }

  /** Guarda una sesión que ya vino del servidor (por ejemplo, al crear el primer ADMIN). */
  iniciarSesion(r: LoginResponse): void {
    localStorage.setItem(CLAVE, JSON.stringify(r));
    this.sesion.set(r);
  }

  logout(): void {
    localStorage.removeItem(CLAVE);
    this.sesion.set(null);
    this.router.navigate(['/login']);
  }

  /** Último usuario que inició sesión en este equipo. Solo el nombre: la contraseña nunca se guarda. */
  usuarioRecordado(): string {
    try {
      return localStorage.getItem(CLAVE_USUARIO) ?? '';
    } catch {
      return '';
    }
  }

  recordarUsuario(nombre: string): void {
    try {
      localStorage.setItem(CLAVE_USUARIO, nombre.trim());
    } catch {
      // Si el navegador bloquea el almacenamiento, no se recuerda y listo.
    }
  }

  olvidarUsuario(): void {
    try {
      localStorage.removeItem(CLAVE_USUARIO);
    } catch {
      // idem
    }
  }

  private leerSesionGuardada(): LoginResponse | null {
    try {
      const guardada = localStorage.getItem(CLAVE);
      if (!guardada) return null;
      const sesion: LoginResponse = JSON.parse(guardada);
      // si el token ya venció, no sirve de nada conservarlo
      if (new Date(sesion.expiraEn).getTime() <= Date.now()) {
        localStorage.removeItem(CLAVE);
        return null;
      }
      return sesion;
    } catch {
      return null;
    }
  }
}
