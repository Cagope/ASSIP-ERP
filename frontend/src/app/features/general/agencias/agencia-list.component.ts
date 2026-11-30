import { firstValueFrom } from 'rxjs';
import { MensajesUiService } from '../../../shared/services/mensajes-ui.service';
import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { Router } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';

import { AgenciasApi, Agencia } from './agencia.api';
import { AgenciasExporterService } from './agencias-exporter.service';
import { CatalogosApi, Departamento, Ciudad } from '../../../shared/catalogos/catalogos.api';
import { printDirect } from '../../../shared/print/print-base.template';
import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';


@Component({
  selector: 'app-agencia-list',
  standalone: true,
  imports: [HeaderActionsComponent, FormsModule],
  templateUrl: './agencia-list.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./agencia-list.component.scss']
})
export class AgenciaListComponent implements OnInit {
  private readonly mensajesUi = inject(MensajesUiService);

  private readonly api = inject(AgenciasApi);
  private readonly exporter = inject(AgenciasExporterService);
  private readonly router = inject(Router);
  private readonly catalogos = inject(CatalogosApi);

  agencias: (Agencia & { nombreDepartamento?: string; nombreCiudad?: string })[] = [];
  agenciasFiltradas: (Agencia & { nombreDepartamento?: string; nombreCiudad?: string })[] = [];
  filtroCodigo = '';
  filtroNombre = '';
  private codigoAplicado = '';
  private nombreAplicado = '';

  departamentos: Departamento[] = [];
  ciudades: Ciudad[] = [];

  cargando = false;
  error?: string;

  async ngOnInit(): Promise<void> {
    this.cargando = true;
    try {
      const [deps, cits, ags] = await Promise.all([
        this.catalogos.listarDepartamentos().toPromise(),
        this.catalogos.listarTodasLasCiudades().toPromise(),
        this.api.listar().toPromise(),
      ]);

      this.departamentos = deps ?? [];
      this.ciudades = cits ?? [];

      this.agencias = (ags ?? []).map((a) => ({
        ...a,
        nombreDepartamento: this.obtenerNombreDepartamento(a.idDepartamento),
        nombreCiudad: this.obtenerNombreCiudad(a.idCiudad),
      }));
    } catch (err) {
      this.error = (err as HttpErrorResponse).message || 'Error cargando agencias';
    } finally {
      this.cargando = false;
    }
  }

  private normalizar(valor: string): string {
    return valor.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLocaleLowerCase().trim();
  }

  private aplicarFiltros(): void {
    this.agenciasFiltradas = this.agencias.filter((agencia) =>
      (!this.codigoAplicado || this.normalizar(agencia.codigoAgencia ?? '').includes(this.codigoAplicado)) &&
      (!this.nombreAplicado || this.normalizar(agencia.nombreAgencia ?? '').includes(this.nombreAplicado))
    );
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

  private obtenerNombreDepartamento(id?: number): string {
    const dep = this.departamentos.find((d) => d.idDepartamento === id);
    return dep?.nombreDepartamento ?? '';
  }

  private obtenerNombreCiudad(id?: number): string {
    const c = this.ciudades.find((ci) => ci.idCiudad === id);
    return c?.nombreCiudad ?? '';
  }

  nuevaAgencia(): void {
    this.router.navigate(['/general/agencias/nueva']);
  }

  editarAgencia(id: number): void {
    this.router.navigate(['/general/agencias', id]);
  }

  eliminarAgencia(id: number): void {
    if (!this.mensajesUi.confirmar('¿Desea eliminar esta agencia de forma permanente?')) return;

    this.api.eliminar(id).subscribe({
      next: () => this.ngOnInit(),
      error: (err) => this.mensajesUi.informar(`❌ Error eliminando la agencia: ${err.message}`),
    });
  }

  private async auditarListado(operacion: 'CONSULTA' | 'EXCEL' | 'IMPRESION'): Promise<void> {
    try {
      await firstValueFrom(this.api.auditarListado(operacion, this.codigoAplicado,
        this.nombreAplicado, this.agenciasFiltradas.length));
    } catch {
      this.mensajesUi.informar('No fue posible registrar la auditoría del listado.');
    }
  }

  async exportarExcel(): Promise<void> {
    if (!this.agenciasFiltradas.length) {
      this.mensajesUi.informar('No hay agencias para exportar.');
      return;
    }
    try {
      await this.exporter.exportarExcel(this.agenciasFiltradas);
      await this.auditarListado('EXCEL');
    } catch {
      this.mensajesUi.informar('Error exportando agencias.');
    }
  }

  /** 🖨️ Imprimir listado limpio de agencias */
  imprimirListado(): void {
    if (this.agenciasFiltradas.length === 0) {
      this.mensajesUi.informar('⚠️ No hay agencias para imprimir.');
      return;
    }

    // Espera un ciclo de render antes de capturar el HTML
    setTimeout(() => {
      const tablaEl = document.getElementById('tabla-agencias');
      if (!tablaEl) {
        this.mensajesUi.informar('⚠️ No se encontró la tabla de agencias.');
        return;
      }

      // Clonar el contenido ya renderizado (asegura filas completas)
      const tabla = tablaEl.cloneNode(true) as HTMLElement;

      // Limpiar columna de acciones
      tabla.querySelectorAll('th, td').forEach(el => {
        if (el.textContent?.trim() === 'Acciones' || el.textContent?.includes('✏️') || el.textContent?.includes('🗑️')) {
          el.remove();
        }
      });

      // Pasar el HTML al generador
      printDirect(tabla.outerHTML, {
        title: 'INFORME DE AGENCIAS',
        detalle1: 'Listado general de agencias registradas en el sistema',
        detalle2: '', // opcional
        user: 'admin'
      });
      void this.auditarListado('IMPRESION');
    }, 300); // <-- deja 300 ms para garantizar que el DOM esté completo
  }

}
