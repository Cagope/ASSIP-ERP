import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { GeneralApi } from '../../../../shared/general/general.api';
import { NumericFormatDirective } from '../../../../shared/utils/numeric-format.directive';

import {
  SaldosMenoresApi,
  SaldosMenoresItem,
  SaldosMenoresResumen
} from './saldos-menores.api';

import {
  SaldosMenoresExporterService
} from './saldos-menores-exporter.service';

@Component({
  selector: 'app-saldos-menores',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    HeaderActionsComponent,
    NumericFormatDirective
  ],
  templateUrl: './saldos-menores.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./saldos-menores.component.scss']
})
export class SaldosMenoresComponent implements OnInit {

  private readonly api = inject(SaldosMenoresApi);
  private readonly generalApi = inject(GeneralApi);
  private readonly exporter = inject(SaldosMenoresExporterService);

  agencias: any[] = [];
  formas: any[] = [];

  filtros = {
    fechaCorte: this.fechaHoy(),
    idAgencia: 0,
    codigoForma: '0',
    valorMaximo: 100000
  };

  cargando = false;
  error = '';

  resumen: SaldosMenoresResumen | null = null;
  items: SaldosMenoresItem[] = [];
  grupos: {
    codigoForma: string;
    nombreForma: string;
    items: SaldosMenoresItem[];
    totalSaldo: number;
    pagina: number;
  }[] = [];

  readonly tamanoPagina = 100;

  async ngOnInit(): Promise<void> {
    await this.cargarCatalogos();
  }

  async cargarCatalogos(): Promise<void> {
    try {
      const agencias =
        await this.generalApi.listarAgencias().toPromise();

      this.agencias = agencias || [];
    } catch (e) {
      console.error(e);
      this.agencias = [];
    }

    try {
      const formas =
        await this.api.listarFormasAhorro();

      this.formas = Array.from(
        new Map(
          (formas || []).map((f: any) => [
            f.codigoForma,
            f
          ])
        ).values()
      ).sort((a: any, b: any) =>
        String(a.codigoForma)
          .localeCompare(String(b.codigoForma))
      );
    } catch (e) {
      console.error(e);
      this.formas = [];
    }
  }

  async buscar(): Promise<void> {
    this.error = '';

    const valorMaximo =
      Number(
        String(this.filtros.valorMaximo || 0)
          .replace(/,/g, '')
      );

    if (!this.filtros.fechaCorte) {
      this.error = 'Debe seleccionar la fecha de corte.';
      return;
    }

    if (!valorMaximo || valorMaximo <= 0) {
      this.error = 'Debe indicar un valor máximo.';
      return;
    }

    this.cargando = true;
    this.resumen = null;
    this.items = [];
    this.grupos = [];

    try {
      const response =
        await this.api.consultar({
          fechaCorte: this.filtros.fechaCorte,
          idAgencia: Number(this.filtros.idAgencia),
          codigoForma: this.filtros.codigoForma || '0',
          valorMaximo
        });

      this.resumen = response.resumen;
      this.items = response.items || [];
      this.construirGrupos();

    } catch (e: any) {
      console.error(e);

      this.error =
        e?.error?.message ||
        'No fue posible consultar el informe.';

    } finally {
      this.cargando = false;
    }
  }

  limpiar(): void {
    this.filtros = {
      fechaCorte: this.fechaHoy(),
      idAgencia: 0,
      codigoForma: '0',
      valorMaximo: 100000
    };

    this.resumen = null;
    this.items = [];
    this.grupos = [];
    this.error = '';
  }

  private construirGrupos(): void {
    const mapa = new Map<string, {
      codigoForma: string;
      nombreForma: string;
      items: SaldosMenoresItem[];
      totalSaldo: number;
      pagina: number;
    }>();

    for (const item of this.items) {
      const codigo = String(item.codigoForma || 'SIN_FORMA');
      let grupo = mapa.get(codigo);

      if (!grupo) {
        grupo = {
          codigoForma: codigo,
          nombreForma: item.nombreForma || 'Sin descripción',
          items: [],
          totalSaldo: 0,
          pagina: 1
        };
        mapa.set(codigo, grupo);
      }

      grupo.items.push(item);
      grupo.totalSaldo += Number(item.saldoCorte || 0);
    }

    this.grupos = Array.from(mapa.values()).sort((a, b) =>
      a.codigoForma.localeCompare(b.codigoForma)
    );
  }

  totalPaginas(total: number): number {
    return Math.ceil(total / this.tamanoPagina);
  }

  cambiarPagina(codigoForma: string, nuevaPagina: number): void {
    const grupo = this.grupos.find(g => g.codigoForma === codigoForma);
    if (!grupo) {
      return;
    }

    const totalPaginas = Math.ceil(grupo.items.length / this.tamanoPagina);
    if (nuevaPagina >= 1 && nuevaPagina <= totalPaginas) {
      grupo.pagina = nuevaPagina;
    }
  }

  exportar(): void {
    this.exporter.exportarExcel(
      this.resumen,
      this.items,
      this.filtros.fechaCorte
    );
  }

  imprimir(): void {
    window.print();
  }

  private fechaHoy(): string {
    return new Date()
      .toISOString()
      .substring(0, 10);
  }

}
