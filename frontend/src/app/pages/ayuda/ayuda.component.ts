import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { EstadoService } from '../../core/estado.service';

/**
 * Ayuda para el día a día. La idea es que el dueño del kiosco no tenga que buscar un archivo:
 * las respuestas están dentro del sistema, en el mismo menú.
 */
@Component({
  selector: 'app-ayuda',
  imports: [RouterLink],
  template: `
    <h1 class="h3 mb-3"><i class="bi bi-question-circle"></i> Ayuda</h1>

    <div class="row g-3">
      <div class="col-lg-7">
        <div class="card mb-3">
          <div class="card-body">
            <h2 class="h5">Lo básico del día</h2>
            <ol class="mb-0">
              <li class="mb-2"><strong>Abrí la caja</strong> con la plata que tenés para dar cambio (menú <a routerLink="/caja">Caja</a>).</li>
              <li class="mb-2"><strong>Vendé</strong> tocando los productos o pasando el código de barras (menú <a routerLink="/venta">Vender</a>).</li>
              <li class="mb-2"><strong>Cobrá</strong> eligiendo efectivo, tarjeta o transferencia. Si configuraste la impresora, el ticket sale solo.</li>
              <li><strong>Cerrá la caja</strong> al final del día y contá el efectivo. El sistema te dice si sobra o falta.</li>
            </ol>
          </div>
        </div>

        <div class="card mb-3">
          <div class="card-body">
            <h2 class="h5">Si no hay internet</h2>
            <p class="mb-0 text-muted">
              El sistema vive en internet, así que <strong>sin conexión no se puede vender</strong>.
              Cuando se corta, la pantalla lo avisa arriba de todo. Esperá a que vuelva:
              no cierres la caja ni apagues la compu. Las ventas que ya se guardaron no se pierden.
            </p>
          </div>
        </div>

        <div class="card mb-3">
          <div class="card-body">
            <h2 class="h5">Impresora de tickets</h2>
            <p class="text-muted">
              En <a routerLink="/mi-cuenta">Mi cuenta</a> podés poner el nombre del negocio, el encabezado,
              el ancho del papel (58 u 80 mm) y probar la impresión. La impresora se elige en el navegador
              o en la configuración de la Chromebook, como cualquier otra impresión.
            </p>
            <p class="mb-0 text-muted">
              Si el ticket sale cortado o en blanco, revisá que el papel esté del lado térmico y que el ancho
              elegido sea el de la impresora.
            </p>
          </div>
        </div>

        @if (auth.esAdmin()) {
          <div class="card mb-3">
            <div class="card-body">
              <h2 class="h5">Tus datos</h2>
              <p class="text-muted">
                En <a routerLink="/mi-cuenta">Mi cuenta</a> podés descargar un <strong>respaldo</strong> con
                todos los datos en planillas (sirve para el contador o para guardar en Drive) y un
                <strong>diagnóstico</strong> para mandar si algo falla.
              </p>
              <p class="mb-0 text-muted">
                El respaldo de la base lo hace el proveedor de internet todos los días. Igual conviene
                bajar el respaldo en planillas una vez por semana y guardarlo fuera de la compu.
              </p>
            </div>
          </div>
        }

        <div class="card">
          <div class="card-body">
            <h2 class="h5">Contraseña olvidada</h2>
            <p class="mb-0 text-muted">
              En la pantalla de inicio de sesión tocá <strong>“Olvidé mi contraseña”</strong>.
              Si sos cajero, pedile a un administrador un código de un solo uso.
              Si sos administrador, podés usar la clave maestra.
            </p>
          </div>
        </div>
      </div>

      <div class="col-lg-5">
        <div class="card mb-3">
          <div class="card-body">
            <h2 class="h5">Datos del sistema</h2>
            <dl class="row mb-0 small">
              <dt class="col-5">Versión</dt>
              <dd class="col-7">{{ estado.version() || '—' }}</dd>
              <dt class="col-5">Hora del servidor</dt>
              <dd class="col-7">{{ estado.horaDelServidor() || '—' }}</dd>
              <dt class="col-5">Tu usuario</dt>
              <dd class="col-7">{{ auth.usuario()?.nombre }} ({{ auth.usuario()?.rol }})</dd>
            </dl>
          </div>
        </div>

        <div class="alert alert-warning">
          <h2 class="h6"><i class="bi bi-exclamation-triangle"></i> Esto no es una factura</h2>
          <p class="mb-0 small">
            El ticket que imprime el sistema es un comprobante interno, no fiscal.
            No reemplaza a la factura de ARCA/AFIP.
          </p>
        </div>

        <div class="card">
          <div class="card-body">
            <h2 class="h5">¿Necesitás ayuda?</h2>
            <p class="mb-0 text-muted small">
              Anotá qué estabas haciendo y qué mensaje apareció. Si sos administrador, descargá el
              diagnóstico desde <a routerLink="/mi-cuenta">Mi cuenta</a> y mandalo junto con el mensaje:
              con eso se puede ver el error sin conectarse a tu compu.
            </p>
          </div>
        </div>
      </div>
    </div>
  `,
})
export class AyudaComponent {
  auth = inject(AuthService);
  estado = inject(EstadoService);
}
