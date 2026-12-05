import { Component, OnInit, inject, ChangeDetectorRef, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { Agencia, Fila, Filtros, Informe, LimitesEfectivoApi } from './limites-efectivo.api';

@Component({
  standalone: true,
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [CommonModule, FormsModule, HeaderActionsComponent],
  templateUrl: './limites-efectivo.component.html',
  styleUrls: ['./limites-efectivo.component.scss']
})
export class LimitesEfectivoComponent implements OnInit {
  private readonly api = inject(LimitesEfectivoApi);
  private readonly cdr = inject(ChangeDetectorRef);
  private consultado: Filtros | null = null;
  agencias: Agencia[] = [];
  resultado: Informe | null = null;
  cargandoFiltros = true;
  cargando = false;
  exportando = false;
  error = '';
  filtros: Filtros = {
    agencia: 0,
    modalidad: 'FECHA',
    fecha: this.fechaLocal(new Date()),
    tipoCaja: 'TODAS',
    estado: 'TODOS'
  };

  readonly indicadores = [
    { clave: 'cajas', titulo: 'CAJAS CONSULTADAS', color: 'blue' },
    { clave: 'normales', titulo: 'DENTRO DE LÍMITES', color: 'green' },
    { clave: 'excesos', titulo: 'CON EXCESO', color: 'red' },
    { clave: 'deficits', titulo: 'CON DÉFICIT O BAJO FONDO', color: 'amber' },
    { clave: 'sinInformacion', titulo: 'SIN INFORMACIÓN', color: 'gray' },
    { clave: 'sinProvision', titulo: 'SIN PROVISIÓN', color: 'gray' },
    { clave: 'pendientesCierre', titulo: 'CON CIERRES ANTERIORES PENDIENTES', color: 'amber' }
  ];

  readonly importes = [
    { clave: 'efectivo_total', titulo: 'EFECTIVO TOTAL' },
    { clave: 'exceso_caja', titulo: 'EXCESO DE CAJA' },
    { clave: 'deficit_caja', titulo: 'DÉFICIT DE CAJA' },
    { clave: 'exceso_ventanilla', titulo: 'EXCESO DE VENTANILLA' },
    { clave: 'bajo_fondo_ventanilla', titulo: 'BAJO FONDO SUGERIDO' }
  ];

  private fechaLocal(fecha: Date): string {
    return `${fecha.getFullYear()}-${String(fecha.getMonth() + 1).padStart(2, '0')}-${String(fecha.getDate()).padStart(2, '0')}`;
  }

  get ocupado(): boolean {
    return this.cargandoFiltros || this.cargando || this.exportando;
  }

  async ngOnInit() {
    try {
      this.agencias = await this.api.agencias();
    } catch {
      this.error = 'No se pudieron cargar las agencias.';
    } finally {
      this.cargandoFiltros = false;
      this.cdr.detectChanges();
    }
  }

  invalidar() {
    this.resultado = null;
    this.consultado = null;
    this.error = '';
  }

  async buscar() {
    if (this.ocupado || !this.agencias.length) return;
    this.invalidar();
    if (this.filtros.modalidad === 'FECHA' && !this.filtros.fecha) {
      this.error = 'Seleccione la fecha operativa.';
      return;
    }
    this.cargando = true;
    try {
      const filtros = { ...this.filtros };
      this.resultado = await this.api.consultar(filtros);
      this.consultado = filtros;
    } catch {
      this.error = 'No se pudo consultar el informe.';
    } finally {
      this.cargando = false;
      this.cdr.detectChanges();
    }
  }

  async exportar() {
    if (this.ocupado || !this.consultado || !this.resultado?.filas.length) return;
    this.exportando = true;
    this.error = '';
    try {
      const archivo = await this.api.exportar(this.consultado);
      const url = URL.createObjectURL(archivo);
      const enlace = document.createElement('a');
      enlace.href = url;
      enlace.download = 'limites_efectivo.xlsx';
      enlace.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch {
      this.error = 'No se pudo exportar el informe.';
    } finally {
      this.exportando = false;
      this.cdr.detectChanges();
    }
  }

  // Una escala común por control permite comparar saldo y límite.
  porcentaje(valor: number | null, saldo: number | null, limite: number | null): number {
    return 100 * Math.max(0, valor ?? 0) / Math.max(1, saldo ?? 0, limite ?? 0);
  }

  claseSaldo(saldo: number | null, minimo: number | null, maximo: number | null): string {
    if (saldo === null || minimo === null || maximo === null) return 'sin-info';
    if (saldo > maximo) return 'exceso';
    if (saldo < minimo) return 'deficit';
    return 'normal';
  }

  get alertas(): Fila[] {
    return (this.resultado?.filas ?? []).filter(f =>
      f.estado_control !== 'NORMAL' || f.provisiones_anteriores > 0
    );
  }
}
