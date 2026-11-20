import { Component, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';
import { TicketService } from './core/ticket.service';
import { ActualizacionesService } from './core/actualizaciones.service';
import { TicketComponent } from './core/ticket.component';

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
  menuAbierto = signal(false);

  cerrarMenu(): void {
    this.menuAbierto.set(false);
  }
}
