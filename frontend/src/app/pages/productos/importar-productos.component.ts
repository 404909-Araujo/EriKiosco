import { Component, computed, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Proveedor, ResultadoImportacion } from '../../core/models';
import { FilaImportacion, PedidoImportacion, ProductosService } from '../../core/services/productos.service';
import { generarCsv, leerTexto, normalizarEncabezado, parsearCsv } from '../../core/csv';
import { mensajeDeError } from '../../core/errores';

type Campo = keyof Omit<FilaImportacion, 'numero'>;

/** Encabezados aceptados para cada columna (ya normalizados: sin acentos, espacios ni mayúsculas). */
const COLUMNAS: Record<Campo, string[]> = {
  codigoBarras: ['codigo', 'codigodebarras', 'codigobarras', 'cod', 'ean', 'barras'],
  nombre: ['nombre', 'producto', 'descripcion', 'articulo'],
  categoria: ['categoria', 'rubro'],
  precio: ['precio', 'precioventa', 'preciodeventa', 'pventa'],
  costo: ['costo', 'preciocosto', 'preciodecosto', 'pcosto'],
  stockActual: ['stock', 'stockactual', 'cantidad', 'existencia'],
  stockMinimo: ['stockminimo', 'minimo', 'stockmin'],
  proveedor: ['proveedor', 'distribuidor'],
};

/** Importación de productos desde un CSV: elegir archivo → vista previa por fila → importar. */
@Component({
  selector: 'app-importar-productos',
  imports: [FormsModule],
  templateUrl: './importar-productos.component.html',
})
export class ImportarProductosComponent {
  private productosService = inject(ProductosService);

  proveedores = input.required<Proveedor[]>();
  cerrar = output<void>();
  importado = output<ResultadoImportacion>();

  nombreArchivo = signal('');
  columnasReconocidas = signal<string[]>([]);
  idProveedorPorDefecto = signal<number | null>(null);
  private filas: FilaImportacion[] = [];
  resultado = signal<ResultadoImportacion | null>(null);
  soloErrores = signal(false);
  cargando = signal(false);
  error = signal('');

  proveedoresActivos = computed(() => this.proveedores().filter(p => p.activo));
  filasVisibles = computed(() => {
    const r = this.resultado();
    if (!r) return [];
    return this.soloErrores() ? r.filas.filter(f => f.accion === 'ERROR') : r.filas;
  });

  async elegirArchivo(evento: Event): Promise<void> {
    const archivo = (evento.target as HTMLInputElement).files?.[0];
    this.resultado.set(null);
    this.error.set('');
    if (!archivo) return;
    this.nombreArchivo.set(archivo.name);
    if (/\.xlsx?$/i.test(archivo.name)) {
      this.error.set('Ese es un archivo de Excel. Abrilo en Excel y usá "Guardar como" → "CSV UTF-8 (delimitado por comas)".');
      return;
    }
    try {
      const tabla = parsearCsv(await leerTexto(archivo));
      if (tabla.length < 2) {
        this.error.set('El archivo no tiene filas de productos (la primera fila tiene que ser el encabezado).');
        return;
      }
      const indices = this.mapearColumnas(tabla[0]);
      if (indices.codigoBarras === undefined && indices.nombre === undefined) {
        this.error.set('No encontré la columna "codigo" ni la columna "nombre". Descargá la plantilla para ver el formato.');
        return;
      }
      this.columnasReconocidas.set(Object.keys(indices));
      this.filas = tabla.slice(1).map((celdas, i) => {
        const fila: FilaImportacion = { numero: i + 2 };
        for (const [campo, indice] of Object.entries(indices) as [Campo, number][]) {
          const valor = (celdas[indice] ?? '').trim();
          if (valor) fila[campo] = valor;
        }
        return fila;
      });
      this.analizar();
    } catch {
      this.error.set('No se pudo leer el archivo.');
    }
  }

  cambiarProveedorPorDefecto(id: number | null): void {
    this.idProveedorPorDefecto.set(id);
    if (this.filas.length) this.analizar();
  }

  analizar(): void {
    this.cargando.set(true);
    this.error.set('');
    this.productosService.vistaPreviaDeImportacion(this.pedido()).subscribe({
      next: r => { this.resultado.set(r); this.soloErrores.set(r.conErrores > 0); this.cargando.set(false); },
      error: err => { this.error.set(mensajeDeError(err)); this.cargando.set(false); },
    });
  }

  importar(): void {
    this.cargando.set(true);
    this.error.set('');
    this.productosService.importar(this.pedido()).subscribe({
      next: r => { this.cargando.set(false); this.importado.emit(r); },
      error: err => { this.error.set(mensajeDeError(err)); this.cargando.set(false); },
    });
  }

  descargarPlantilla(): void {
    const csv = generarCsv([
      ['codigo', 'nombre', 'categoria', 'precio', 'costo', 'stock', 'stock minimo', 'proveedor'],
      ['7790580123456', 'Alfajor triple', 'Golosinas', '1350', '700', '24', '6', this.proveedoresActivos()[0]?.nombre ?? ''],
      ['', 'Agua 500 ml', 'Bebidas', '900,50', '', '12', '4', ''],
    ]);
    const enlace = document.createElement('a');
    enlace.href = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8' }));
    enlace.download = 'plantilla-productos.csv';
    enlace.click();
    URL.revokeObjectURL(enlace.href);
  }

  nombreAccion(accion: string): string {
    return accion === 'ALTA' ? 'Nuevo' : accion === 'ACTUALIZACION' ? 'Actualiza' : 'Error';
  }

  private pedido(): PedidoImportacion {
    return { idProveedorPorDefecto: this.idProveedorPorDefecto(), filas: this.filas };
  }

  private mapearColumnas(encabezado: string[]): Partial<Record<Campo, number>> {
    const indices: Partial<Record<Campo, number>> = {};
    encabezado.forEach((titulo, i) => {
      const clave = normalizarEncabezado(titulo);
      const campo = (Object.keys(COLUMNAS) as Campo[]).find(c => COLUMNAS[c].includes(clave));
      if (campo && indices[campo] === undefined) indices[campo] = i;
    });
    return indices;
  }
}
