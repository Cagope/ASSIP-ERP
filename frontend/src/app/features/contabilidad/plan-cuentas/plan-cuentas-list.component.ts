import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';

import { Router } from '@angular/router';
import { SessionService } from '../../../core/auth/session.service';

import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';
import { PlanCuentasApi, PlanCuenta } from './plan-cuentas.api';
import { PlanCuentasExporterService } from './plan-cuentas-exporter.service';
import { PlanCuentasPrintService } from './plan-cuentas-print.service';

/**
 * 📋 Listado del Plan de Cuentas
 * ------------------------------------------------------------
 * Permite visualizar, exportar e imprimir el catálogo contable
 * de cada agencia.
 */
@Component({
  selector: 'app-plan-cuentas-list',
  standalone: true,
  imports: [HeaderActionsComponent],
  templateUrl: './plan-cuentas-list.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./plan-cuentas-list.component.scss']
})
export class PlanCuentasListComponent implements OnInit {

  private readonly api = inject(PlanCuentasApi);
  private readonly exporter = inject(PlanCuentasExporterService);
  private readonly printer = inject(PlanCuentasPrintService);
  private readonly router = inject(Router);
  private readonly session = inject(SessionService);

  get puedeAdministrar(): boolean {
    return this.session.tienePermiso('CONTABILIDAD_PARAMETRIZACION_ADMIN');
  }

  cuentas: PlanCuenta[] = [];
  cargando = false;
  error = '';

  ngOnInit(): void {
    const recargaInterna = this.router.getCurrentNavigation()?.extras.state?.['recargaPlanCuentas'] === true;
    this.cargar(!recargaInterna);
  }

  cargar(auditar = true): void {
    this.cargando = true;

    // ⚠️ Por ahora usamos agencia 2 (igual que en tus pruebas PowerShell)
    const idAgencia = 2;

    this.api.listar(idAgencia).subscribe({
      next: (data) => {
        this.cuentas = data;
        if (auditar) this.auditarListado(idAgencia, 'CONSULTA');
      },
      error: () => (this.error = 'Error al cargar el plan de cuentas'),
      complete: () => (this.cargando = false)
    });
  }


  nuevaCuenta(): void {
    this.router.navigate(['/contabilidad/plan-cuentas/nuevo']);
  }

  editarCuenta(id: number): void {
    this.router.navigate(['/contabilidad/plan-cuentas', id, 'editar']);
  }

  eliminarCuenta(c: PlanCuenta): void {
    if (!confirm('¿Eliminar esta cuenta contable?')) return;
    if (!c.id) return;  // ← ahora id correcto

    this.api.eliminar(c.id, c.idAgencia).subscribe(() => {
      this.cargar(false);
    });
  }

  async exportarExcel(): Promise<void> {
    if (!this.cuentas.length) return;
    await this.exporter.exportar(this.cuentas);
    this.auditarListado(this.cuentas[0].idAgencia, 'EXCEL');
  }

  private auditarListado(idAgencia: number, operacion: string): void {
    this.api.auditarListado(idAgencia, operacion, this.cuentas.length).subscribe({
      error: () => (this.error = 'No fue posible registrar la auditoría del plan de cuentas.')
    });
  }

  imprimirListado(): void {
    if (this.printer.imprimir(this.cuentas)) {
      this.auditarListado(this.cuentas[0].idAgencia, 'IMPRESION');
    }
  }
}
