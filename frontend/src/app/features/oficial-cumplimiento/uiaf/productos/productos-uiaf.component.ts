import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { SessionService } from '../../../../core/auth/session.service';
import { ProductosUiafApi } from './productos-uiaf.api';
import { ProductoUiaf, ProductosUiafFiltros } from './productos-uiaf.models';

@Component({
  selector: 'app-productos-uiaf',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './productos-uiaf.component.html',
  styleUrl: './productos-uiaf.component.scss',
  changeDetection: ChangeDetectionStrategy.Eager
})
export class ProductosUiafComponent {
  private readonly api = inject(ProductosUiafApi);
  private readonly session = inject(SessionService);
  private readonly destroyRef = inject(DestroyRef);

  readonly meses = [
    'ENERO', 'FEBRERO', 'MARZO', 'ABRIL', 'MAYO', 'JUNIO',
    'JULIO', 'AGOSTO', 'SEPTIEMBRE', 'OCTUBRE', 'NOVIEMBRE', 'DICIEMBRE'
  ];
  readonly anios = Array.from({ length: 8 }, (_, i) => new Date().getFullYear() - i);

  anio = new Date().getFullYear();
  mes = new Date().getMonth() || 12;
  registros: ProductoUiaf[] = [];
  cargando = false;
  exportando = false;
  consultado: ProductosUiafFiltros | null = null;
  error = '';
  mensaje = '';

  // La consulta conserva todos los registros para exportación y resumen.
  // La tabla visualiza únicamente la página seleccionada.
  mostrarDetalle = false;
  paginaActual = 1;
  readonly tamanosPagina = [25, 50, 100];
  tamanoPagina = 25;

  get totalPaginas(): number {
    return Math.max(1, Math.ceil(this.registros.length / this.tamanoPagina));
  }

  get registrosPagina(): ProductoUiaf[] {
    const inicio = (this.paginaActual - 1) * this.tamanoPagina;
    return this.registros.slice(inicio, inicio + this.tamanoPagina);
  }

  get primerRegistro(): number {
    return this.registros.length ? (this.paginaActual - 1) * this.tamanoPagina + 1 : 0;
  }

  get ultimoRegistro(): number {
    return Math.min(this.paginaActual * this.tamanoPagina, this.registros.length);
  }

  cambiarTamanoPagina(): void {
    this.paginaActual = 1;
  }

  irAPagina(pagina: number): void {
    if (Number.isInteger(pagina) && pagina >= 1 && pagina <= this.totalPaginas) {
      this.paginaActual = pagina;
    }
  }

  alternarDetalle(): void {
    this.mostrarDetalle = !this.mostrarDetalle;
  }

  get puedeExportar(): boolean {
    return !!this.consultado && this.registros.length > 0 &&
      !this.cargando && !this.exportando &&
      this.consultado.anio === this.anio &&
      this.consultado.mes === Number(this.mes) &&
      this.session.tienePermiso('UIAF_PRODUCTOS_EXPORT');
  }

  get totalEntradas(): number {
    return this.registros.reduce((a, b) => a + Number(b.valorEntradas ?? 0), 0);
  }

  get totalSalidas(): number {
    return this.registros.reduce((a, b) => a + Number(b.valorSalidas ?? 0), 0);
  }

  get totalSaldos(): number {
    return this.registros.reduce((a, b) => a + Number(b.valorSaldo ?? 0), 0);
  }

  /** Descripciones de presentación; los códigos de cada registro llegan del backend. */
  private readonly descripcionesUiaf: Record<string, string> = {
    '01': 'AHORRO A LA VISTA',
    '05': 'CDAT',
    '08': 'CRÉDITO DE CONSUMO',
    '09': 'CRÉDITO COMERCIAL',
    '10': 'CRÉDITO DE VIVIENDA',
    '11': 'MICROCRÉDITO',
    '17': 'OTRAS COLOCACIONES',
    '67': 'AHORRO CONTRACTUAL / TAC',
    '68': 'AHORRO PERMANENTE',
    '70': 'APORTES SOCIALES'
  };

  resumenPorTipo: Array<{
    codigo: string;
    descripcion: string;
    cantidad: number;
    saldo: number;
  }> = [];

  private construirResumenPorTipo(): void {
    const acumulado = new Map<string, { cantidad: number; saldo: number }>();

    for (const producto of this.registros) {
      const codigo = String(producto.tipoProducto ?? '').trim().padStart(2, '0');
      const anterior = acumulado.get(codigo) ?? { cantidad: 0, saldo: 0 };
      anterior.cantidad += 1;
      anterior.saldo += Number(producto.valorSaldo ?? 0);
      acumulado.set(codigo, anterior);
    }

    this.resumenPorTipo = [...acumulado.entries()]
      .sort(([codigoA], [codigoB]) => codigoA.localeCompare(codigoB, 'es', { numeric: true }))
      .map(([codigo, valores]) => ({
        codigo,
        descripcion: this.descripcionesUiaf[codigo] ?? 'PRODUCTO UIAF ' + codigo,
        cantidad: valores.cantidad,
        saldo: valores.saldo
      }));
  }

  private filtros(): ProductosUiafFiltros | null {
    if (!Number.isInteger(Number(this.anio)) || !Number.isInteger(Number(this.mes)) ||
        Number(this.mes) < 1 || Number(this.mes) > 12) {
      this.error = 'SELECCIONE AÑO Y MES.';
      return null;
    }
    return { anio: Number(this.anio), mes: Number(this.mes) };
  }

  invalidar(): void {
    this.consultado = null;
    this.registros = [];
    this.resumenPorTipo = [];
    this.mostrarDetalle = false;
    this.paginaActual = 1;
    this.error = '';
    this.mensaje = '';
  }

  consultar(): void {
    if (this.cargando || this.exportando) return;
    this.invalidar();
    const filtros = this.filtros();
    if (!filtros) return;
    this.cargando = true;
    this.api.consultar(filtros)
      .pipe(takeUntilDestroyed(this.destroyRef), finalize(() => this.cargando = false))
      .subscribe({
        next: registros => {
          this.registros = registros ?? [];
          this.construirResumenPorTipo();
          this.consultado = filtros;
          this.mensaje = `CONSULTA FINALIZADA: ${this.registros.length} PRODUCTOS.`;
        },
        error: (err: HttpErrorResponse) => { this.error = this.mensajeError(err); }
      });
  }

  exportar(tipo: 'productos' | 'titulares'): void {
    if (!this.puedeExportar || !this.consultado) return;
    this.error = '';
    this.mensaje = '';
    this.exportando = true;
    const peticion = tipo === 'productos'
      ? this.api.exportarProductos(this.consultado)
      : this.api.exportarTitulares(this.consultado);
    peticion.pipe(takeUntilDestroyed(this.destroyRef), finalize(() => this.exportando = false))
      .subscribe({
        next: archivo => {
          const url = URL.createObjectURL(archivo);
          const enlace = document.createElement('a');
          enlace.href = url;
          const fecha = new Date(this.consultado!.anio, this.consultado!.mes, 0);
          const fechaCorte = `${fecha.getFullYear()}${String(fecha.getMonth() + 1).padStart(2, '0')}${String(fecha.getDate()).padStart(2, '0')}`;
          const numeroArchivo = tipo === 'productos' ? '1' : '2';
          enlace.download = `PRODUCTOS_UIAF_${fechaCorte}_00_${numeroArchivo}_V4.xlsx`;
          enlace.click();
          URL.revokeObjectURL(url);
          this.mensaje = 'ARCHIVO EXCEL GENERADO.';
        },
        error: (err: HttpErrorResponse) => { this.error = this.mensajeError(err); }
      });
  }

  private mensajeError(error: HttpErrorResponse): string {
    if (error.status === 403) return 'NO TIENE PERMISO PARA CONSULTAR EL CONSOLIDADO DE AMBAS AGENCIAS.';
    if (error.status === 401) return 'LA SESIÓN NO ESTÁ AUTORIZADA.';
    if (typeof error.error === 'string' && error.error.trim()) return error.error;
    if (error.error?.message) return String(error.error.message);
    return `NO FUE POSIBLE COMPLETAR LA OPERACIÓN (HTTP ${error.status || 'SIN RESPUESTA'}).`;
  }
}
