import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/** Agrega el token a cada pedido y, si el backend responde 401 (token vencido), cierra la sesión. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const token = auth.token;
  const pedido = token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;

  return next(pedido).pipe(
    catchError((err: HttpErrorResponse) => {
      const esLogin = req.url.endsWith('/usuarios/login');
      if (err.status === 401 && !esLogin) {
        auth.logout();
      }
      return throwError(() => err);
    })
  );
};
