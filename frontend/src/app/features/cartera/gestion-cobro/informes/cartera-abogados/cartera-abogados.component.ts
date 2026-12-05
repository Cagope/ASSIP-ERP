import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize, timeout } from 'rxjs';
import { CarteraAbogadosApi } from './cartera-abogados.api';
import { Agencia, Filtro, FiltrosDisponibles, Informe, Fila } from './cartera-abogados.models';

@Component({
  selector: 'app-cartera-abogados',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './cartera-abogados.component.html',
  styleUrl: './cartera-abogados.component.scss'
})
export class CarteraAbogadosComponent implements OnInit {
  private readonly api = inject(CarteraAbogadosApi);
  private readonly cdr = inject(ChangeDetectorRef);
  agencias: Agencia[] = [];
  opciones: FiltrosDisponibles = { abogados: [] };
  filtro: Filtro = {
    idAgencia: null, desde: '', hasta: '', estadoCredito: '', idAbogado: null
  };
  aplicado: Filtro | null = null;
  informe: Informe | null = null;
  ocupado = false;
  error = '';
  aviso = '';
  pestana: 'resumen' | 'detalle' | 'seguimiento' | 'recuperacion' = 'resumen';
  pagina = 1;
  readonly tamano = 50;
  readonly indicadores = [
    ['creditos_remitidos', 'Créditos remitidos'],
    ['abogados_asignados', 'Abogados asignados'],
    ['saldo_al_remitir', 'Saldo al remitir'],
    ['saldo_actual', 'Saldo actual'],
    ['capital_recuperado', 'Capital recuperado'],
    ['total_recaudado', 'Total recaudado'],
    ['porcentaje_recuperacion', 'Recuperación de capital (%)'],
    ['normalizado', 'Normalizados'],
    ['saldado', 'Saldados'],
    ['creditos_activos', 'Créditos activos'],
    ['creditos_sin_saldo_informado', 'Sin saldo informado']
  ];

  readonly comunes = [
    ['codigo_agencia', 'Agencia'], ['pagare', 'Pagaré'],
    ['documento', 'Documento'], ['nombre_persona', 'Titular'],
    ['nombre_abogado', 'Abogado'], ['fecha_remision', 'Remisión']
  ];

  readonly evolucion = [
    ['mora_al_remitir', 'Mora al remitir'], ['mora_actual', 'Mora actual'],
    ['variacion_mora', 'Variación mora'], ['dias_desde_remision', 'Días desde remisión'],
    ['saldo_al_remitir', 'Saldo al remitir'], ['saldo_actual', 'Saldo actual'],
    ['variacion_saldo', 'Disminución saldo'], ['estado_evolucion', 'Evolución']
  ];

  readonly recaudos = [
    ['cantidad_pagos', 'Pagos'], ['capital_recuperado', 'Capital recuperado'],
    ['intereses', 'Intereses'], ['intereses_mora', 'Intereses mora'],
    ['seguros', 'Seguros'], ['aportes', 'Aportes'], ['otros_conceptos', 'Otros conceptos'],
    ['total_recaudado', 'Total recaudado'], ['diferencia_conciliacion', 'Diferencia conciliación'],
    ['porcentaje_recuperacion', 'Recuperación (%)'],
    ['primer_pago_posterior', 'Primer pago'], ['ultimo_pago_posterior', 'Último pago'],
    ['criterio_recaudo', 'Criterio de recaudo']
  ];

  get columnas(): string[][] {
    if (this.pestana === 'seguimiento') {
      return [...this.comunes, ...this.evolucion, ['descripcion_estado_cartera', 'Estado crédito'],
        ['descripcion_estado_juridico', 'Estado jurídico']];
    }
    if (this.pestana === 'recuperacion') {
      return [...this.comunes, ['saldo_al_remitir', 'Saldo al remitir'], ...this.recaudos];
    }
    return [...this.comunes, ['hora_remision', 'Hora'], ['nombre_linea_credito', 'Línea'],
      ['descripcion_estado_cartera', 'Estado crédito'], ['descripcion_estado_juridico', 'Estado jurídico'],
      ...this.evolucion, ...this.recaudos];
  }

  ngOnInit(): void {
    const hoy = new Date();
    const mes = `${hoy.getMonth() + 1}`.padStart(2, '0');
    this.filtro.desde = `${hoy.getFullYear()}-${mes}-01`;
    this.filtro.hasta = `${hoy.getFullYear()}-${mes}-${String(hoy.getDate()).padStart(2, '0')}`;
    // El alcance consolidado no depende de la carga del catálogo.
    this.api.agencias().pipe(timeout(15000)).subscribe({
      next: agencias => {
        this.agencias = agencias;
        this.cdr.detectChanges();
      },
      error: () => {
        this.aviso = 'No se pudo cargar el catálogo de agencias. Puede consultar todas las autorizadas.';
        this.cdr.detectChanges();
      }
    });
    this.cambiarAgencia();
  }

  cambiarAgencia(): void {
    this.invalidar();
    this.filtro.idAbogado = null;
    this.opciones = { abogados: [] };
    this.ocupado = true;
    this.api.filtros(this.filtro.idAgencia).pipe(timeout(15000), finalize(() => this.terminar())).subscribe({
      next: opciones => this.opciones = opciones,
      error: e => this.fallo(e)
    });
  }

  invalidar(): void {
    this.informe = null;
    this.aplicado = null;
    this.pagina = 1;
    this.pestana = 'resumen';
    this.error = '';
  }

  consultar(): void {
    this.invalidar();
    if (!this.filtro.desde || !this.filtro.hasta || this.filtro.desde > this.filtro.hasta) {
      this.error = 'Seleccione un rango de fechas válido.';
      return;
    }
    const filtro = { ...this.filtro };
    this.ocupado = true;
    this.api.consultar(filtro).pipe(finalize(() => this.terminar())).subscribe({
      next: informe => { this.informe = informe; this.aplicado = filtro; },
      error: e => this.fallo(e)
    });
  }

  exportar(formato: 'excel' | 'pdf'): void {
    if (!this.aplicado || this.ocupado) return;
    const filtro = this.aplicado;
    this.error = '';
    this.ocupado = true;
    this.api.exportar(filtro, formato).pipe(finalize(() => this.terminar())).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        const enlace = document.createElement('a');
        enlace.href = url;
        enlace.download = `Cartera-abogados-${filtro.desde}-${filtro.hasta}.${formato === 'excel' ? 'xlsx' : 'pdf'}`;
        document.body.appendChild(enlace);
        enlace.click();
        enlace.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      },
      error: e => this.fallo(e)
    });
  }

  limpiar(): void {
    this.filtro = { idAgencia: null, desde: this.filtro.desde, hasta: this.filtro.hasta,
      estadoCredito: '', idAbogado: null };
    this.cambiarAgencia();
  }

  seleccionarPestana(pestana: 'resumen' | 'detalle' | 'seguimiento' | 'recuperacion'): void {
    this.pestana = pestana;
    this.pagina = 1;
  }

  get detalleFiltrado(): Fila[] {
    return this.pestana === 'resumen' ? [] : (this.informe?.[this.pestana] ?? []);
  }

  get paginas(): number {
    return Math.max(1, Math.ceil(this.detalleFiltrado.length / this.tamano));
  }

  get filas(): Fila[] {
    return this.detalleFiltrado.slice((this.pagina - 1) * this.tamano, this.pagina * this.tamano);
  }

  esMoneda(clave: string): boolean {
    return ['saldo_al_remitir', 'saldo_actual', 'variacion_saldo', 'capital_recuperado',
      'intereses', 'intereses_mora', 'seguros', 'aportes', 'otros_conceptos',
      'total_recaudado', 'diferencia_conciliacion'].includes(clave);
  }

  celda(fila: Fila, clave: string): string {
    if (clave === 'porcentaje_recuperacion' && fila[clave] != null) {
      return Number(fila[clave]).toLocaleString('es-CO', { maximumFractionDigits: 2 }) + ' %';
    }
    return this.mostrar(fila[clave], this.esMoneda(clave));
  }

  cantidad(valor: Fila[string] | undefined): number {
    return Number(valor ?? 0);
  }

  mostrar(valor: string | number | boolean | null | undefined, moneda: boolean): string {
    if (valor === null || valor === undefined || valor === '') return '—';
    if (typeof valor === 'boolean') return valor ? 'Sí' : 'No';
    return moneda ? Number(valor).toLocaleString('es-CO', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) : String(valor);
  }

  private terminar(): void {
    this.ocupado = false;
    this.cdr.detectChanges();
  }

  private fallo(e: any): void {
    this.error = typeof e?.error?.message === 'string' ? e.error.message : 'No fue posible completar la operación. HTTP ' + (e?.status ?? '');
    this.cdr.detectChanges();
  }
}
