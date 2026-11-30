import { Component, OnInit, inject, ChangeDetectionStrategy, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { GeneralApi } from '../../../../shared/general/general.api';
import { DatosBasicosAsociadosApi } from './datos-basicos-asociados.api';
import { DatosBasicosAsociadosExporterService } from './datos-basicos-asociados-exporter.service';
@Component({
  standalone: true,
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [CommonModule, FormsModule, HeaderActionsComponent],
  templateUrl: './datos-basicos-asociados.component.html',
  styleUrls: ['./datos-basicos-asociados.component.scss']
})
export class DatosBasicosAsociadosComponent implements OnInit {
  private api = inject(DatosBasicosAsociadosApi);
  private general = inject(GeneralApi);
  private exporter = inject(DatosBasicosAsociadosExporterService);
  private readonly cdr = inject(ChangeDetectorRef);
  private catalogoFormas: any[] = [];
  cargandoFiltros = true;
  agencias: any[] = [];
  formas: any[] = [];
  filtros = { agencia: 0, codigoForma: '01', tipoPersona: '0', fechaCorte: new Date().toISOString().split('T')[0] };
  resultado: any = null;
  consultado: any;
  cargando = false;
  error = '';
  async ngOnInit() {
    try {
      const [agencias, formas] = await Promise.all([
        firstValueFrom(this.general.listarAgencias()),
        this.api.listarFormasAhorro()
      ]);

      this.agencias = (agencias ?? []).map(a => ({
        ...a,
        idAgencia: Number(a.idAgencia)
      }));
      this.catalogoFormas = formas ?? [];
      this.actualizarFormas();
    } catch {
      this.error = 'No se pudieron cargar los filtros.';
    } finally {
      this.cargandoFiltros = false;
      this.cdr.detectChanges();
    }
  }

  actualizarFormas() {
    this.resultado = null;
    const autorizadas = new Set(this.agencias.map(a => Number(a.idAgencia)));
    const disponibles = this.catalogoFormas.filter(f =>
      autorizadas.has(Number(f.idAgencia)) &&
      (this.filtros.agencia === 0 || Number(f.idAgencia) === this.filtros.agencia)
    );
    this.formas = Array.from(new Map(disponibles.map(f => {
      const codigoForma = String(f.codigoForma).trim().padStart(2, '0');
      return [codigoForma, { ...f, codigoForma }] as const;
    })).values()).sort((a, b) => a.codigoForma.localeCompare(b.codigoForma));

    if (this.filtros.codigoForma !== '0' &&
        !this.formas.some(f => f.codigoForma === this.filtros.codigoForma)) {
      this.filtros.codigoForma = '0';
    }
  }

  async buscar() {
    if (this.cargandoFiltros || this.cargando || !this.agencias.length || !this.filtros.fechaCorte) return;
    this.cargando = true;
    this.resultado = null;
    this.error = '';
    try {
      this.consultado = { ...this.filtros };
      this.resultado = await this.api.consultar(this.consultado);
    } catch { this.error = 'No se pudo consultar el informe.'; }
    finally {
      this.cargando = false;
      this.cdr.detectChanges();
    }
  }
  exportar() {
    if (this.resultado) this.exporter.exportar(this.resultado, this.consultado);
  }
}
