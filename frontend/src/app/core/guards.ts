import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Solo usuarios logueados. */
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.logueado() ? true : inject(Router).createUrlTree(['/login']);
};

/** Solo ADMIN; un cajero vuelve a la pantalla de venta. */
export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  if (!auth.logueado()) return inject(Router).createUrlTree(['/login']);
  return auth.esAdmin() ? true : inject(Router).createUrlTree(['/venta']);
};
