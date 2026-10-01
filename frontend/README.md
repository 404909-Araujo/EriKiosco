# EriKiosco — frontend

Aplicación Angular 19 (componentes standalone, signals, formularios reactivos) con Bootstrap 5.

```bash
npm install     # la primera vez
npm start       # http://localhost:4200
```

Necesita el backend corriendo en `http://localhost:8080` (se cambia en `src/environments/environment.ts`).

## Estructura

```
src/app/
  core/
    models.ts            tipos de la API (los mismos DTOs del backend)
    auth.service.ts      login, sesión y rol del usuario (token en localStorage)
    auth.interceptor.ts  agrega el token a cada pedido; si vence, vuelve al login
    guards.ts            authGuard (logueado) y adminGuard (solo ADMIN)
    errores.ts           convierte los errores de la API en mensajes
    services/            un servicio por recurso (productos, ventas, caja, …)
  pages/
    login/        venta/ (venta rápida)   caja/        ventas/      compras/
    productos/    proveedores/            usuarios/    reportes/    mi-cuenta/
```

Las pantallas de productos, proveedores, usuarios y reportes son solo para ADMIN: el menú no las muestra
a un cajero y el `adminGuard` lo redirige si entra por URL (y de todas formas el backend responde 403).
