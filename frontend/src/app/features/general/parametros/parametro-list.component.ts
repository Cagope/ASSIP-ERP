import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';
import { ParametrosApi, Parametro } from './parametros.api';
import { AgenciasApi, Agencia } from '../agencias/agencia.api';
import { ParametrosExporterService } from './parametros-exporter.service';
import { ParametrosPrintService } from './parametros-print.service';

/**
 * 📋 Listado de Parámetros
 * ------------------------------------------------------------
 * Permite visualizar, exportar e imprimir los parámetros
 * configurables del sistema por agencia.
 */
@Component({
  selector: 'app-parametro-list',
  standalone: true,
  imports: [CommonModule, FormsModule, HeaderActionsComponent],
  templateUrl: './parametro-list.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./parametro-list.component.scss']
})
export class ParametroListComponent implements OnInit {
  private readonly api = inject(ParametrosApi);
  private readonly agenciasApi = inject(AgenciasApi);
  private readonly exporter = inject(ParametrosExporterService);
  private readonly printer = inject(ParametrosPrintService);
  private readonly router = inject(Router);

  parametros: Parametro[] = [];
  parametrosFiltrados: Parametro[] = [];
  agencias: Agencia[] = [];

  filtroAgencia = '';
  filtroCodigo = '';
  filtroNombre = '';
  cargando = false;
  error = '';

  ngOnInit(): void {
    this.cargar();
    this.cargarAgencias();
  }

  cargar(): void {
    this.cargando = true;
    this.error = '';
    this.api.listar().subscribe({
      next: (data) => {
        this.parametros = data;
        this.buscar();
        this.cargando = false;
      },
      error: () => {
        this.error = 'Error al cargar parámetros';
        this.cargando = false;
      }
    });
  }

  cargarAgencias(): void {
    this.agenciasApi.listar().subscribe({
      next: (data) => {
        this.agencias = data.slice().sort((a, b) =>
          a.nombreAgencia.localeCompare(b.nombreAgencia, 'es')
        );
      },
      error: () => {
        this.error = 'No se pudo cargar el catálogo de agencias.';
      }
    });
  }

  private normalizar(valor: string): string {
    return valor.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().trim();
  }

  buscar(): void {
    const codigo = this.filtroCodigo.trim();
    const nombre = this.normalizar(this.filtroNombre);
    this.parametrosFiltrados = this.parametros.filter(p =>
      (!this.filtroAgencia || String(p.idAgencia) === this.filtroAgencia) &&
      (!codigo || String(p.codigoParametro).includes(codigo)) &&
      (!nombre || this.normalizar(p.nombreParametro ?? '').includes(nombre))
    );
  }

  limpiar(): void {
    this.filtroAgencia = '';
    this.filtroCodigo = '';
    this.filtroNombre = '';
    this.buscar();
  }

  nombreAgencia(idAgencia: number): string {
    const agencia = this.agencias.find(a => a.idAgencia === idAgencia);
    return agencia
      ? `${agencia.codigoAgencia} - ${agencia.nombreAgencia}`
      : `Agencia ${idAgencia}`;
  }

  nuevoParametro(): void {
    this.router.navigate(['/general/parametros/nuevo']);
  }

  editarParametro(id: number): void {
    this.router.navigate(['/general/parametros', id, 'editar']);
  }

  eliminarParametro(id: number): void {
    if (!confirm('¿Eliminar este parámetro?')) return;
    this.api.eliminar(id).subscribe(() => this.cargar());
  }

  exportarExcel(): void {
    this.exporter.exportarParametros(this.parametrosFiltrados);
  }

  imprimirListado(): void {
    this.printer.imprimir(this.parametrosFiltrados);
  }
}
