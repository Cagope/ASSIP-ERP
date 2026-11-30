import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AgenciaSesion, SessionService } from '../../../core/auth/session.service';

import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';
import { EmpleadoContratosApi, EmpleadoContratoListDTO } from './empleado-contratos.api';

import { EmpleadoContratosPrintService } from './empleado-contratos-print.service';
import { EmpleadoContratosExporterService } from './empleado-contratos-exporter.service';

@Component({
  standalone: true,
  selector: 'app-empleado-contratos-list',
  templateUrl: './empleado-contratos-list.component.html',
  styleUrls: ['./empleado-contratos-list.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [CommonModule, RouterModule, FormsModule, HeaderActionsComponent],
})
export class EmpleadoContratosListComponent implements OnInit {

  private readonly api = inject(EmpleadoContratosApi);
  private readonly router = inject(Router);
  private readonly session = inject(SessionService);

  private readonly printService = inject(EmpleadoContratosPrintService);
  private readonly exporterService = inject(EmpleadoContratosExporterService);

  contratos: EmpleadoContratoListDTO[] = [];
  loading = false;

  // Filtros editables y filtros aplicados: BUSCAR no modifica el listado hasta confirmar.
  filtros = this.vacios();
  aplicados = this.vacios();

  get agencias(): AgenciaSesion[] {
    return this.session.getAgencias().filter(a => a.idAgencia != null);
  }

  private vacios() {
    return { agencia: '', documento: '', nombres: '', primerApellido: '', segundoApellido: '', periodo: '' };
  }

  buscar(): void {
    this.aplicados = { ...this.filtros };
  }

  limpiar(): void {
    this.filtros = this.vacios();
    this.aplicados = this.vacios();
  }

  private coincide(valor: string | null | undefined, filtro: string): boolean {
    return !filtro.trim() || (valor ?? '').toLocaleLowerCase().includes(filtro.trim().toLocaleLowerCase());
  }

  get puedeEditar(): boolean {
    return this.session.tienePermiso('NOMINA_EMPLEADOS_EDIT');
  }

  ngOnInit(): void {
    this.cargar();
  }

  // =========================
  // CARGAR
  // =========================

  cargar(): void {

    this.loading = true;

    this.api.listar().subscribe({
      next: (data) => {
        this.contratos = data ?? [];
        this.loading = false;
      },
      error: (err) => {
        console.error('Error listando contratos', err);
        this.contratos = [];
        this.loading = false;
      }
    });
  }

  // =========================
  // MÉTODOS PUENTE (compatibilidad con HTML actual)
  // =========================

  documentoEmpleado(idEmpleado: number): string {
    const c = this.contratos.find(x => x.idEmpleado === idEmpleado);
    return c?.documentoEmpleado ?? '';
  }

  nombreEmpleado(idEmpleado: number): string {
    const c = this.contratos.find(x => x.idEmpleado === idEmpleado);
    return c?.nombreEmpleado ?? '';
  }

  // =========================
  // FILTRO
  // =========================

  get filtrados(): EmpleadoContratoListDTO[] {
    const f = this.aplicados;
    const autorizadas = new Set(this.agencias.map(a => a.idAgencia));
    return this.contratos.filter(c =>
      c.idAgencia != null && autorizadas.has(c.idAgencia) &&
      (!f.agencia || c.idAgencia === Number(f.agencia)) &&
      this.coincide(c.documentoEmpleado, f.documento) &&
      this.coincide(c.nombresEmpleado, f.nombres) &&
      this.coincide(c.primerApellidoEmpleado, f.primerApellido) &&
      this.coincide(c.segundoApellidoEmpleado, f.segundoApellido) &&
      this.coincide(c.periodoPago, f.periodo)
    );
  }
  // =========================
  // HEADER
  // =========================

 nuevo(): void {
   if (!this.puedeEditar) return;

   this.router.navigate(['/nomina/empleado-contratos/nuevo']);
 }

  refrescar(): void {
    this.cargar();
  }

  imprimir(): void {
    this.printService.imprimir(this.filtrados, new Map(), new Map());
  }

  exportar(): void {
    this.exporterService.exportar(this.filtrados);
  }


  // =========================
  // FILA
  // =========================

  editar(id: number): void {
    if (!this.puedeEditar) return;

    this.router.navigate([`/nomina/empleado-contratos/${id}/editar`]);
  }

  eliminar(id: number): void {

    if (!this.puedeEditar) return;

    const ok = confirm('¿Desea eliminar este contrato?');
    if (!ok) return;

    this.api.eliminar(id).subscribe({
      next: () => this.cargar(),
      error: (err) => {
        console.error('Error eliminando contrato', err);
        alert('No se pudo eliminar el contrato.');
      }
    });
  }
}
