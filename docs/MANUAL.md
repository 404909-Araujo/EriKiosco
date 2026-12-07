# EriKiosco: manual de uso

## Entrar

Tocá el ícono **EriKiosco** (en la Chromebook o en el celular) y entrá con tu usuario y contraseña.
Si te equivocás 5 veces seguidas, el usuario queda bloqueado 15 minutos.

Si marcás **Recordar mi usuario en este equipo**, la próxima vez el nombre ya aparece escrito. La contraseña no
se guarda en la app: si querés, Chrome la guarda cuando te ofrece hacerlo.

Hay dos tipos de usuario:

- **Administrador:** puede hacer todo, incluso cargar productos, cambiar precios, crear usuarios y ver reportes.
- **Cajero:** vende, abre y cierra la caja y carga la mercadería que llega.

### La primera vez

Cuando el sistema está recién instalado y no tiene ningún usuario, la pantalla de entrada muestra
**“Primer uso: creá el administrador del kiosco”**. Elegí un usuario y una contraseña (mínimo 8 caracteres)
y tocá **Crear administrador**: entra directo y ya podés cargar proveedores, productos y cajeros.

El nombre del negocio y los datos del ticket se configuran después en **Mi cuenta**.

### Si no tenés usuario

En la pantalla de entrada tocá **¿No tenés usuario? Pedí una cuenta**. Elegí un usuario y una contraseña (mínimo 8
caracteres) y tocá **Pedir cuenta**. Queda **pendiente**: un administrador tiene que activarla desde **Usuarios**
para que puedas entrar.

## Si olvidaste tu contraseña

1. Pedile a la persona administradora que te genere un **código de recuperación**: en **Usuarios**, toca el botón
   del escudito en tu fila. Te lo va a leer o a dar por escrito: se muestra **una sola vez** y vence en 24 horas.
   Si el sistema tiene configurado WhatsApp, el código también le llega solo al teléfono del kiosco.
2. En la pantalla de entrada toca **¿Olvidaste tu contraseña?** → **Tengo un código**, escribí tu usuario, el código
   y la contraseña nueva (dos veces) → **Cambiar contraseña**.
3. Si sos la administradora y no podés entrar, usá la pestaña **Soy ADMIN** con la *clave de recuperación* del
   sistema (la tiene quien instaló el servidor, en `RECUPERACION_CLAVE`).

Sin internet también funciona: el código aparece en la pantalla de Usuarios y se lo puede dictar en persona.

## El día a día

### 1. Abrir la caja
**Caja** → escribí cuánta plata hay para cambio → **Abrir caja**. Sin caja abierta no se puede vender.

### 2. Vender
En **Vender**:
1. Buscá el producto escribiendo el nombre (o escaneá el código, si hay lector). Tocá el producto para sumarlo.
2. Las **promociones** aparecen arriba: se suman igual que un producto.
3. Si el producto también se vende por caja, en el carrito podés elegir **Unidad** o **Caja ×N**. Escanear el código
   de la caja lo suma directamente como caja cerrada. Las cajas se venden enteras.
4. Elegí cómo paga: efectivo, débito, crédito, transferencia o QR.
5. Si paga en efectivo, poné **con cuánto paga** y te muestra el vuelto.
6. **Cobrar.**

Atajos de teclado: **F2** cobrar · **F4** cambiar el método de pago · **F6** "paga con" · **F9** vaciar · **Esc** borrar la búsqueda.

### 3. Si sale o entra plata de la caja
Por ejemplo, le pagás al sodero o retirás plata: **Caja → Movimientos de efectivo** → **Sale** (o **Entra**),
monto y motivo → **Registrar**. Así el cierre de caja da bien.

### 4. Cuando llega mercadería
**Compras** → elegí el proveedor → agregá cada producto con la cantidad y lo que costó → **Registrar compra**.
Si llegó en cajas, en **Presentación** elegí **Caja ×N** y cargá la cantidad de cajas y el costo de la caja completa:
el sistema suma todas las unidades al stock y guarda el costo por unidad suelta. En **Forma de pago** elegí
**Efectivo de la caja** (descuenta la plata de la caja), **Transferencia** u **Otro / a cuenta** (no mueven la caja).

### 5. Cerrar la caja
**Caja** → contá la plata → escribila en **Efectivo contado** → **Cerrar caja**. Te dice si sobra o falta.
Si te olvidaste de algo, el administrador puede corregir el contado después desde el historial.

## Para la administradora

- **Productos:** agregar, editar, desactivar. Los productos con poco stock tienen un aviso ⚠.
  Si un producto también se vende por caja, cargá **Unidades por caja** y **Precio de la caja** (opcionalmente el
  código de barras de la caja). La caja tiene un tamaño fijo: si viene de otro tamaño, es otro producto. El stock se
  sigue guardando en unidades y la lista muestra cuántas cajas y unidades sueltas hay.
- **Actualizar precios:** sube (o baja) un porcentaje a todos, a una categoría o a un proveedor. Primero muestra cómo
  quedan y recién se guardan cuando confirmás.
- **Importar:** cargar muchos productos desde una planilla de Excel (guardada como CSV). Hay una plantilla de ejemplo.
- **Promociones:** combos de productos a un precio especial (por ejemplo, gaseosa + 2 alfajores). Se les puede poner
  vencimiento o hacer que terminen cuando se agote el stock.
- **Ajuste de stock:** para cuando se rompe algo, vence o retirás mercadería para uso propio. Descuenta el stock y
  guarda el valor al costo como información: **no descuenta plata de la caja**.
- **Ventas:** las ventas de cada día; desde ahí se **anula** una venta mal hecha (el stock vuelve).
- **Reportes:** cuánto se vendió, cuánto se ganó, cuánto se compró a cada proveedor y cuánta plata salió de la caja.
  Son dos miradas distintas: la **ganancia** (ventas menos costo de lo vendido) y las **salidas de plata**.
- **Usuarios:** crear usuarios para quien atienda, elegir si son administradores o cajeros, cambiarles la
  contraseña, activar las cuentas pendientes (aparecen como **Inactivo**) o desactivarlos.
- **Auditoría:** quién anuló, corrigió o cambió precios, y cuándo.
- **Mi cuenta:** cambiar tu contraseña y configurar el ticket (nombre del kiosco).

## Si algo no anda

- **No carga o dice que no hay conexión:** revisá el internet. Si se cortó, compartí datos desde el celular.
- **Aparece "Hay una versión nueva":** tocá **Actualizar ahora**.
- **Te olvidaste la contraseña:** pedile a otro administrador (o a soporte) que te la cambie.
