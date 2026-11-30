import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';

import { RouterModule, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';

import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';
import {
  ConceptoCuentasContablesApi,
  ConceptoCuentaContableListDTO
} from './concepto-cuentas-contables.api';

import { ConceptoCuentasContablesPrintService } from './concepto-cuentas-contables-print.service';
import { ConceptoCuentasContablesExporterService } from './concepto-cuentas-contables-exporter.service';
import { SessionService } from '../../../core/auth/session.service';

@Component({
  standalone: true,
  selector: 'app-concepto-cuentas-contables-list',
  templateUrl: './concepto-cuentas-contables-list.component.html',
  styleUrls: ['./concepto-cuentas-contables-list.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [
    RouterModule,
    FormsModule,
    HeaderActionsComponent
],
})
export class ConceptoCuentasContablesListComponent implements OnInit {

  private readonly api = inject(ConceptoCuentasContablesApi);
  private readonly router = inject(Router);

  private readonly printService = inject(ConceptoCuentasContablesPrintService);
  private readonly exporterService = inject(ConceptoCuentasContablesExporterService);
  private readonly session = inject(SessionService);

  items: ConceptoCuentaContableListDTO[] = [];
  loading = false;

  filtroAgencia = '';
  filtroConcepto = '';
  filtroDebito = '';
  filtroCredito = '';
  filtroEstado = '';

  private criterios = {
    agencia: '', concepto: '', debito: '', credito: '', estado: ''
  };

  get agenciasDisponibles(): { id: number; nombre: string }[] {
    const mapa = new Map<number, string>();
    for (const item of this.items) {
      if (item.idAgencia != null) {
        mapa.set(item.idAgencia, item.nombreAgencia || `Agencia ${item.idAgencia}`);
      }
    }
    return Array.from(mapa, ([id, nombre]) => ({ id, nombre }))
      .sort((a, b) => a.id - b.id);
  }

  buscar(): void {
    this.criterios = {
      agencia: this.filtroAgencia,
      concepto: this.filtroConcepto.trim().toLocaleLowerCase(),
      debito: this.filtroDebito.trim().toLocaleLowerCase(),
      credito: this.filtroCredito.trim().toLocaleLowerCase(),
      estado: this.filtroEstado
    };
  }

  limpiar(): void {
    this.filtroAgencia = '';
    this.filtroConcepto = '';
    this.filtroDebito = '';
    this.filtroCredito = '';
    this.filtroEstado = '';
    this.buscar();
  }

  // =========================================================
  // PERMISOS
  // =========================================================

  get puedeEditar(): boolean {
    return this.session.tienePermiso('NOMINA_PARAMETROS_EDIT');
  }

  // =========================================================
  // INIT
  // =========================================================

  ngOnInit(): void {
    this.cargar();
  }

  // =========================================================
  // CARGAR - LISTADO GLOBAL
  // =========================================================

  cargar(): void {
    this.loading = true;

    this.api.listar().subscribe({
      next: (data) => {
        this.items = data ?? [];
        this.loading = false;
      },
      error: (err) => {
        console.error('Error listando concepto cuentas contables', err);
        this.items = [];
        this.loading = false;
      }
    });
  }

  // =========================================================
  // FILTRO
  // =========================================================

  get filtrados(): ConceptoCuentaContableListDTO[] {
    const { agencia, concepto, debito, credito, estado } = this.criterios;
    return this.items.filter(x =>
      (!agencia || String(x.idAgencia) === agencia) &&
      (!concepto || (x.codigoConcepto ?? '').toLocaleLowerCase().includes(concepto)) &&
      (!debito || (x.cuentaDebito ?? '').toLocaleLowerCase().includes(debito)) &&
      (!credito || (x.cuentaCredito ?? '').toLocaleLowerCase().includes(credito)) &&
      (!estado || (estado === 'activo' ? x.activo : !x.activo))
    );
  }

  // =========================================================
  // HEADER
  // =========================================================

  nuevo(): void {
    if (!this.puedeEditar) {
      return;
    }

    this.router.navigate([
      '/nomina/concepto-cuentas-contables/nuevo'
    ]);
  }

  refrescar(): void {
    this.cargar();
  }

  imprimir(): void {
    this.printService.imprimir(this.filtrados);
  }

  exportar(): void {
    this.exporterService.exportar(this.filtrados);
  }

  // =========================================================
  // FILA
  // =========================================================

  editar(idMapeo: number): void {
    if (!this.puedeEditar) {
      return;
    }

    this.router.navigate([
      `/nomina/concepto-cuentas-contables/${idMapeo}/editar`
    ]);
  }

  eliminar(idMapeo: number): void {
    if (!this.puedeEditar) {
      return;
    }

    const ok = confirm('¿Desea eliminar este mapeo contable?');

    if (!ok) {
      return;
    }

    this.api.eliminar(idMapeo).subscribe({
      next: () => this.cargar(),
      error: (err) => {
        console.error('Error eliminando mapeo contable', err);
        alert('No se pudo eliminar.');
      }
    });
  }
}
