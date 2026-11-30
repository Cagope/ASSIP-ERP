import { firstValueFrom } from 'rxjs';
import { MensajesUiService } from '../../../shared/services/mensajes-ui.service';
import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { Router } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';

import { ZonasApi, Zona } from './zonas.api';
import { ZonasExporterService } from './zonas-exporter.service';
import { printDirect } from '../../../shared/print/print-base.template';
import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';

@Component({
  selector: 'app-zona-list',
  standalone: true,
  imports: [HeaderActionsComponent, FormsModule],
  templateUrl: './zona-list.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./zona-list.component.scss']
})
export class ZonaListComponent implements OnInit {
  private readonly mensajesUi = inject(MensajesUiService);

  private readonly api = inject(ZonasApi);
  private readonly exporter = inject(ZonasExporterService);
  private readonly router = inject(Router);

  zonas: Zona[] = [];
  zonasFiltradas: Zona[] = [];
  filtroCodigo = '';
  filtroNombre = '';
  private codigoAplicado = '';
  private nombreAplicado = '';

  private normalizar(valor: string): string {
    return valor.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().trim();
  }

  buscar(): void {
    this.codigoAplicado = this.normalizar(this.filtroCodigo);
    this.nombreAplicado = this.normalizar(this.filtroNombre);
    this.aplicarFiltros();
    void this.auditarListado('CONSULTA');
  }

  limpiar(): void {
    this.filtroCodigo = '';
    this.filtroNombre = '';
    this.codigoAplicado = '';
    this.nombreAplicado = '';
    this.aplicarFiltros();
  }

  private aplicarFiltros(): void {
    this.zonasFiltradas = this.zonas.filter(z =>
      (!this.codigoAplicado || this.normalizar(z.codigoZona ?? '').includes(this.codigoAplicado)) &&
      (!this.nombreAplicado || this.normalizar(z.nombreZona ?? '').includes(this.nombreAplicado))
    );
  }
  cargando = false;
  error?: string;

  async ngOnInit(): Promise<void> {
    this.cargando = true;
    try {
      const data = await this.api.listar().toPromise();
      this.zonas = data ?? [];
      this.aplicarFiltros();
    } catch (err) {
      this.error = (err as HttpErrorResponse).message || 'Error cargando zonas';
    } finally {
      this.cargando = false;
    }
  }

  nuevaZona(): void {
    this.router.navigate(['/general/zonas/nuevo']);
  }

  editarZona(id: number): void {
    this.router.navigate([`/general/zonas/${id}/editar`]);
  }

  eliminarZona(id: number): void {
    if (!this.mensajesUi.confirmar('¿Desea eliminar esta zona de forma permanente?')) return;

    this.api.eliminar(id).subscribe({
      next: () => this.ngOnInit(),
      error: (err) => this.mensajesUi.informar(`❌ Error eliminando la zona: ${err.message}`),
    });
  }

  private async auditarListado(operacion: 'CONSULTA' | 'EXCEL' | 'IMPRESION'): Promise<void> {
    try {
      await firstValueFrom(this.api.auditarListado(operacion, this.codigoAplicado,
        this.nombreAplicado, this.zonasFiltradas.length));
    } catch {
      this.mensajesUi.informar('No fue posible registrar la auditoría del listado.');
    }
  }

  async exportarExcel(): Promise<void> {
    if (!this.zonasFiltradas.length) {
      this.mensajesUi.informar('No hay zonas para exportar.');
      return;
    }
    try {
      await this.exporter.exportar(this.zonasFiltradas);
      await this.auditarListado('EXCEL');
    } catch {
      this.mensajesUi.informar('Error exportando zonas.');
    }
  }

  /** 🖨️ Imprimir listado limpio de zonas */
  imprimirListado(): void {
    if (this.zonasFiltradas.length === 0) {
      this.mensajesUi.informar('⚠️ No hay zonas para imprimir.');
      return;
    }

    setTimeout(() => {
      const tablaEl = document.getElementById('tabla-zonas');
      if (!tablaEl) {
        this.mensajesUi.informar('⚠️ No se encontró la tabla de zonas.');
        return;
      }

      const tabla = tablaEl.cloneNode(true) as HTMLElement;

      // Limpia la columna de acciones antes de imprimir
      tabla.querySelectorAll('th, td').forEach(el => {
        if (el.textContent?.trim() === 'Acciones' ||
            el.textContent?.includes('✏️') ||
            el.textContent?.includes('🗑️')) {
          el.remove();
        }
      });

      printDirect(tabla.outerHTML, {
        title: 'INFORME DE ZONAS',
        detalle1: 'Listado general de zonas registradas en el sistema',
        detalle2: '',
        user: 'admin'
      });
      void this.auditarListado('IMPRESION');
    }, 300);
  }
}
