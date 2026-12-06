import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';
import { TicketService } from './core/ticket.service';
import { ActualizacionesService } from './core/actualizaciones.service';
import { TicketComponent } from './core/ticket.component';
import { TemaService } from './core/tema.service';
import { ConexionService } from './core/conexion.service';

interface OpcionMenu {
  ruta: string;
  nombre: string;
  icono: string;
  soloAdmin?: boolean;
}

const GRUPOS: { titulo: string; opciones: OpcionMenu[] }[] = [
  {
    titulo: 'Día a día',
    opciones: [
      { ruta: '/inicio', nombre: 'Inicio', icono: 'bi-house-door', soloAdmin: true },
      { ruta: '/venta', nombre: 'Vender', icono: 'bi-cart3' },
      { ruta: '/caja', nombre: 'Caja', icono: 'bi-safe' },
      { ruta: '/ventas', nombre: 'Ventas', icono: 'bi-receipt' },
    ],
  },
  {
    titulo: 'Inventario',
    opciones: [
      { ruta: '/compras', nombre: 'Compras', icono: 'bi-truck' },
      { ruta: '/productos', nombre: 'Productos', icono: 'bi-box-seam', soloAdmin: true },
      { ruta: '/ajustes-stock', nombre: 'Ajuste de stock', icono: 'bi-box-arrow-down', soloAdmin: true },
      { ruta: '/proveedores', nombre: 'Proveedores', icono: 'bi-building', soloAdmin: true },
    ],
  },
  {
    titulo: 'Administración',
    opciones: [
      { ruta: '/reportes', nombre: 'Reportes', icono: 'bi-graph-up', soloAdmin: true },
      { ruta: '/usuarios', nombre: 'Usuarios', icono: 'bi-people', soloAdmin: true },
      { ruta: '/auditoria', nombre: 'Auditoría', icono: 'bi-journal-text', soloAdmin: true },
    ],
  },
];

const CLAVE_PLEGADO = 'erikiosco.menu-plegado';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, TicketComponent],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent {
  auth = inject(AuthService);
  tickets = inject(TicketService);
  actualizaciones = inject(ActualizacionesService);
  conexion = inject(ConexionService);
  private tema = inject(TemaService); // aplica el tema guardado al abrir la app
  menuAbierto = signal(false);
  plegado = signal(leerPlegado());

  /** Solo los grupos y opciones que puede usar este usuario. */
  grupos = computed(() => {
    const admin = this.auth.esAdmin();
    return GRUPOS
      .map(g => ({ ...g, opciones: g.opciones.filter(o => admin || !o.soloAdmin) }))
      .filter(g => g.opciones.length);
  });
  rutaInicial = computed(() => this.auth.esAdmin() ? '/inicio' : '/venta');

  cerrarMenu(): void {
    this.menuAbierto.set(false);
  }

  alternarPlegado(): void {
    const nuevo = !this.plegado();
    this.plegado.set(nuevo);
    try {
      localStorage.setItem(CLAVE_PLEGADO, String(nuevo));
    } catch {
      // sin almacenamiento: dura hasta recargar
    }
  }
}

function leerPlegado(): boolean {
  try {
    return localStorage.getItem(CLAVE_PLEGADO) === 'true';
  } catch {
    return false;
  }
}
