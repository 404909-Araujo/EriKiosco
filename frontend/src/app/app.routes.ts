import { Routes } from '@angular/router';
import { adminGuard, authGuard } from './core/guards';

export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./pages/login/login.component').then(m => m.LoginComponent) },
  { path: 'recuperar', loadComponent: () => import('./pages/recuperar/recuperar.component').then(m => m.RecuperarComponent) },

  // cualquier usuario logueado
  { path: 'venta', canActivate: [authGuard], loadComponent: () => import('./pages/venta/venta.component').then(m => m.VentaComponent) },
  { path: 'caja', canActivate: [authGuard], loadComponent: () => import('./pages/caja/caja.component').then(m => m.CajaComponent) },
  { path: 'ventas', canActivate: [authGuard], loadComponent: () => import('./pages/ventas/ventas.component').then(m => m.VentasComponent) },
  { path: 'compras', canActivate: [authGuard], loadComponent: () => import('./pages/compras/compras.component').then(m => m.ComprasComponent) },
  { path: 'mi-cuenta', canActivate: [authGuard], loadComponent: () => import('./pages/mi-cuenta/mi-cuenta.component').then(m => m.MiCuentaComponent) },
  { path: 'ayuda', canActivate: [authGuard], loadComponent: () => import('./pages/ayuda/ayuda.component').then(m => m.AyudaComponent) },

  // solo ADMIN
  { path: 'inicio', canActivate: [adminGuard], loadComponent: () => import('./pages/inicio/inicio.component').then(m => m.InicioComponent) },
  { path: 'productos', canActivate: [adminGuard], loadComponent: () => import('./pages/productos/productos.component').then(m => m.ProductosComponent) },
  { path: 'proveedores', canActivate: [adminGuard], loadComponent: () => import('./pages/proveedores/proveedores.component').then(m => m.ProveedoresComponent) },
  { path: 'ajustes-stock', canActivate: [adminGuard], loadComponent: () => import('./pages/ajustes-stock/ajustes-stock.component').then(m => m.AjustesStockComponent) },
  { path: 'usuarios', canActivate: [adminGuard], loadComponent: () => import('./pages/usuarios/usuarios.component').then(m => m.UsuariosComponent) },
  { path: 'reportes', canActivate: [adminGuard], loadComponent: () => import('./pages/reportes/reportes.component').then(m => m.ReportesComponent) },

  { path: 'auditoria', canActivate: [adminGuard], loadComponent: () => import('./pages/auditoria/auditoria.component').then(m => m.AuditoriaComponent) },

  { path: '', pathMatch: 'full', redirectTo: 'venta' },
  { path: '**', redirectTo: 'venta' },
];
