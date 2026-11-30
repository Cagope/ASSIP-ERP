import { firstValueFrom } from 'rxjs';
import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';

import { Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';
import { SubZonasApi, SubZona } from './sub-zonas.api';
import { ZonasApi, Zona } from '../zonas/zonas.api';
import { SubZonasExporterService } from './sub-zonas-exporter.service';
import { SubZonasPrintService } from './sub-zonas-print.service';

@Component({
  selector: 'app-sub-zona-list',
  standalone: true,
  imports: [HeaderActionsComponent, FormsModule],
  templateUrl: './sub-zona-list.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./sub-zona-list.component.scss']
})
export class SubZonaListComponent implements OnInit {
  private readonly api = inject(SubZonasApi);
  private readonly zonasApi = inject(ZonasApi);
  private readonly exporter = inject(SubZonasExporterService);
  private readonly printer = inject(SubZonasPrintService);
  private readonly router = inject(Router);

  subzonas: SubZona[] = [];
  subzonasFiltradas: SubZona[] = [];
  zonas: Zona[] = [];

  filtroCodigo = '';
  filtroNombre = '';
  filtroZona = '';

  private codigoAplicado = '';
  private nombreAplicado = '';
  private zonaAplicada = '';
  cargando = false;
  error = '';

  ngOnInit(): void {
    this.cargarZonas();
    this.cargar();
  }

  cargar(): void {
    this.cargando = true;
    this.error = '';
    this.api.listar().subscribe({
      next: (data) => {
        this.subzonas = data;
        this.aplicarFiltros();
        this.cargando = false;
      },
      error: () => {
        this.error = 'Error al cargar subzonas';
        this.cargando = false;
      }
    });
  }

  cargarZonas(): void {
    this.zonasApi.listar().subscribe({
      next: (data) => {
        this.zonas = [...data].sort((a, b) =>
          a.nombreZona.localeCompare(b.nombreZona, 'es')
        );
      },
      error: () => {
        this.error = 'No se pudo cargar el catálogo de zonas.';
      }
    });
  }

  mostrarZona(subzona: SubZona): string {
    const idZona = subzona.zona?.idZona;
    const zona = this.zonas.find((item) => item.idZona === idZona);
    if (zona) {
      return `${zona.codigoZona} - ${zona.nombreZona}`;
    }
    return subzona.zona?.nombreZona ?? '';
  }

  private normalizar(valor: string | undefined | null): string {
    return (valor ?? '')
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .toLocaleLowerCase('es')
      .trim();
  }

  private aplicarFiltros(): void {
    this.subzonasFiltradas = this.subzonas.filter((subzona) => {
      const coincideCodigo = !this.codigoAplicado ||
        this.normalizar(subzona.codigoSubZona).includes(this.codigoAplicado);
      const coincideNombre = !this.nombreAplicado ||
        this.normalizar(subzona.nombreSubZona).includes(this.nombreAplicado);
      const coincideZona = !this.zonaAplicada ||
        String(subzona.zona?.idZona ?? '') === this.zonaAplicada;

      return coincideCodigo && coincideNombre && coincideZona;
    });
  }

  buscar(): void {
    this.codigoAplicado = this.normalizar(this.filtroCodigo);
    this.nombreAplicado = this.normalizar(this.filtroNombre);
    this.zonaAplicada = this.filtroZona;
    this.aplicarFiltros();
    if (!this.cargando && !this.error) void this.auditarListado('CONSULTA');
  }

  limpiar(): void {
    this.filtroCodigo = '';
    this.filtroNombre = '';
    this.filtroZona = '';
    this.codigoAplicado = '';
    this.nombreAplicado = '';
    this.zonaAplicada = '';
    this.aplicarFiltros();
  }

  nuevaSubZona(): void {
    this.router.navigate(['/general/sub-zonas/nuevo']);
  }

  editarSubZona(id: number): void {
    this.router.navigate(['/general/sub-zonas', id, 'editar']);
  }

  eliminarSubZona(id: number): void {
    if (!confirm('¿Eliminar esta subzona?')) return;
    this.api.eliminar(id).subscribe(() => this.cargar());
  }

  private async auditarListado(operacion: 'CONSULTA' | 'EXCEL' | 'IMPRESION'): Promise<void> {
    const zona = this.zonas.find(z => String(z.idZona) === this.zonaAplicada);
    const nombreZona = zona ? `${zona.codigoZona} - ${zona.nombreZona}` : '';
    try {
      await firstValueFrom(this.api.auditarListado(operacion, this.codigoAplicado,
        this.nombreAplicado, nombreZona, this.subzonasFiltradas.length));
    } catch {
      alert('No fue posible registrar la auditoría del listado.');
    }
  }

  async exportarExcel(): Promise<void> {
    if (!this.subzonasFiltradas.length) {
      alert('No hay datos para exportar.');
      return;
    }
    try {
      await this.exporter.exportarSubZonas(this.subzonasFiltradas);
      await this.auditarListado('EXCEL');
    } catch {
      alert('Error exportando subzonas.');
    }
  }

  imprimirListado(): void {
    if (this.printer.imprimir(this.subzonasFiltradas)) {
      void this.auditarListado('IMPRESION');
    }
  }
}
