import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';

import { RouterModule, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';

import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';
import { EmpleadosApi, EmpleadoListDTO } from './empleados.api';
import { EmpleadosPrintService } from './empleados-print.service';
import { EmpleadosExporterService } from './empleados-exporter.service';

import { GeneralApi, AgenciaDTO } from '../../../shared/general/general.api';
import { SessionService } from '../../../core/auth/session.service';

@Component({
  standalone: true,
  selector: 'app-empleados-list',
  templateUrl: './empleados-list.component.html',
  styleUrls: ['./empleados-list.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [RouterModule, FormsModule, HeaderActionsComponent],
})
export class EmpleadosListComponent implements OnInit {

  private readonly api = inject(EmpleadosApi);
  private readonly router = inject(Router);
  private readonly session = inject(SessionService);

  private readonly printService = inject(EmpleadosPrintService);
  private readonly exporterService = inject(EmpleadosExporterService);

  private readonly generalApi = inject(GeneralApi);

  empleados: EmpleadoListDTO[] = [];
  loading = false;

  agencias: AgenciaDTO[] = [];
  agenciaFiltro: number | null = null;
  documentoFiltro = '';
  nombresFiltro = '';
  primerApellidoFiltro = '';
  segundoApellidoFiltro = '';

  private filtrosAplicados = {
    agencia: null as number | null,
    documento: '',
    nombres: '',
    primerApellido: '',
    segundoApellido: ''
  };

  get puedeEditar(): boolean {
    return this.session.tienePermiso('NOMINA_EMPLEADOS_EDIT');
  }

  get agenciasAutorizadas(): AgenciaDTO[] {
    const ids = new Set(this.session.agenciasSig()
      .map(a => a.idAgencia)
      .filter((id): id is number => id !== null));
    return this.agencias.filter(a => ids.has(a.idAgencia));
  }

  ngOnInit(): void {
    this.cargarAgencias();
    this.cargar();
  }

  private cargarAgencias(): void {
    this.generalApi.listarAgencias().subscribe({
      next: data => this.agencias = data ?? [],
      error: err => console.error('Error cargando agencias de nómina', err)
    });
  }

  cargar(): void {
    this.loading = true;
    this.api.listar().subscribe({
      next: data => {
        this.empleados = data ?? [];
        this.loading = false;
      },
      error: err => {
        console.error('Error listando empleados nómina', err);
        this.empleados = [];
        this.loading = false;
      }
    });
  }

  buscar(): void {
    this.filtrosAplicados = {
      agencia: this.agenciaFiltro,
      documento: this.normalizar(this.documentoFiltro),
      nombres: this.normalizar(this.nombresFiltro),
      primerApellido: this.normalizar(this.primerApellidoFiltro),
      segundoApellido: this.normalizar(this.segundoApellidoFiltro)
    };
  }

  limpiar(): void {
    this.agenciaFiltro = null;
    this.documentoFiltro = '';
    this.nombresFiltro = '';
    this.primerApellidoFiltro = '';
    this.segundoApellidoFiltro = '';
    this.buscar();
  }

  private normalizar(valor: string | undefined): string {
    return (valor ?? '').trim().toLocaleLowerCase('es-CO');
  }

  nombreCompleto(e: EmpleadoListDTO): string {
    return [e.nombres, e.primerApellido, e.segundoApellido]
      .filter(Boolean).join(' ').trim();
  }

  nombreAgencia(id: number): string {
    const agencia = this.agenciasAutorizadas.find(a => a.idAgencia === id);
    return agencia?.nombreAgencia ?? '—';
  }

  get empleadosFiltrados(): EmpleadoListDTO[] {
    const f = this.filtrosAplicados;
    const autorizadas = new Set(this.session.agenciasSig()
      .map(a => a.idAgencia)
      .filter((id): id is number => id !== null));

    return this.empleados.filter(e =>
      autorizadas.has(e.idAgencia) &&
      (f.agencia === null || e.idAgencia === f.agencia) &&
      this.normalizar(e.documento).includes(f.documento) &&
      this.normalizar(e.nombres).includes(f.nombres) &&
      this.normalizar(e.primerApellido).includes(f.primerApellido) &&
      this.normalizar(e.segundoApellido).includes(f.segundoApellido)
    );
  }

  // =========================================================
  // ✅ ACCIONES HEADER
  // =========================================================

  nuevo(): void {
    if (!this.puedeEditar) return;

    this.router.navigate(['/nomina/empleados/nuevo']);
  }

  refrescar(): void {
    this.cargar();
  }

  imprimir(): void {
    this.printService.imprimir(this.empleadosFiltrados);
  }

  exportar(): void {
    this.exporterService.exportar(this.empleadosFiltrados);
  }

  // =========================================================
  // ✅ ACCIONES FILA
  // =========================================================

  editar(id: number): void {
    if (!this.puedeEditar) return;

    this.router.navigate([`/nomina/empleados/${id}/editar`]);
  }

  eliminar(id: number): void {

    if (!this.puedeEditar) return;

    const ok = confirm('¿Desea eliminar este empleado?');
    if (!ok) return;

    this.api.eliminar(id).subscribe({
      next: () => this.cargar(),
      error: (err) => {
        console.error('Error eliminando empleado', err);
        alert('No se pudo eliminar el empleado.');
      }
    });
  }
}
