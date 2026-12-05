import { Component, OnInit, inject, ChangeDetectorRef, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { Filtros, Informe, Opciones, OperacionesPendientesInformeApi } from './operaciones-pendientes.api';

@Component({
  standalone: true,
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [CommonModule, FormsModule, HeaderActionsComponent],
  templateUrl: './operaciones-pendientes.component.html',
  styleUrls: ['./operaciones-pendientes.component.scss']
})
export class OperacionesPendientesInformeComponent implements OnInit {
  private readonly api = inject(OperacionesPendientesInformeApi);
  private readonly cdr = inject(ChangeDetectorRef);
  private consultado: Filtros | null = null;
  opciones: Opciones | null = null;
  resultado: Informe | null = null;
  cargandoFiltros = true;
  cargando = false;
  exportando = false;
  error = '';
  filtros: Filtros = {
    agencia: 0,
    modulo: 'TODOS',
    proceso: 'TODOS',
    naturaleza: 'TODAS',
    estado: 'TODOS',
    antiguedad: 'TODOS',
    tercero: '',
    funcionario: 'TODOS'
  };

  get ocupado(): boolean {
    return this.cargandoFiltros || this.cargando || this.exportando;
  }

  get procesos(): string[] {
    const filas = this.opciones?.procesos ?? [];
    return [...new Set(filas.filter(p => this.filtros.modulo === 'TODOS' ||
      p.modulo === this.filtros.modulo).map(p => p.proceso))].sort();
  }

  async ngOnInit() {
    try {
      this.opciones = await this.api.filtros();
    } catch {
      this.error = 'No se pudieron cargar los filtros. Verifique sus permisos.';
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

  cambiarModulo() {
    this.filtros.proceso = 'TODOS';
    this.invalidar();
  }

  async buscar() {
    if (this.ocupado || !this.opciones?.agencias.length) return;
    this.invalidar();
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
      enlace.download = 'operaciones_pendientes.xlsx';
      enlace.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch {
      this.error = 'No se pudo exportar el informe.';
    } finally {
      this.exportando = false;
      this.cdr.detectChanges();
    }
  }

  etiqueta(valor: string): string {
    return valor.replace(/_/g, ' ');
  }

  porcentaje(valor: number, total: number): number {
    return total > 0 ? 100 * valor / total : 0;
  }
}
