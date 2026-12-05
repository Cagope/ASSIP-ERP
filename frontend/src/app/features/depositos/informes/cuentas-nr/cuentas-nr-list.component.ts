import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { CuentasNRApi } from './cuentas-nr.api';
import { GeneralApi } from '../../../../shared/general/general.api';
import { FormasAhorroApi } from '../../formas-ahorro/formas-ahorro.api';
import { CuentasNRExporterService } from './cuentas-nr-exporter.service';
import { CuentasNRPrintService } from './cuentas-nr-print.service';

@Component({
  selector: 'app-cuentas-nr-list',
  standalone: true,
  imports: [CommonModule, FormsModule, HeaderActionsComponent],
  templateUrl: './cuentas-nr-list.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./cuentas-nr-list.component.scss']
})
export class CuentasNRListComponent implements OnInit {

  // APIs
  private readonly api = inject(CuentasNRApi);
  private readonly generalApi = inject(GeneralApi);
  private readonly formasApi = inject(FormasAhorroApi);
  private readonly exporter = inject(CuentasNRExporterService);
  private readonly printer = inject(CuentasNRPrintService);

  // Catálogos
  agencias: any[] = [];
  formas: any[] = [];

  // Filtros
  filtros: {
    agencia: string;
    forma: string;
    tipoInforme: 'NUEVAS' | 'RETIRADAS';
    fechaInicial: string;
    fechaFinal: string;
  } = {
    agencia: '0',
    forma: '',
    tipoInforme: 'NUEVAS',
    fechaInicial: '',
    fechaFinal: ''
  };

  resumen: { titulo: string; filas: { nombre: string; cantidad: number; color: string }[] }[] = [];
  titulares = 0;
  saldoTotal = 0;
  private revision = 0;

  private readonly entero = new Intl.NumberFormat('es-CO');
  private readonly moneda = new Intl.NumberFormat('es-CO', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });

  numero(valor: number): string {
    return this.entero.format(valor);
  }

  dinero(valor: number): string {
    return this.moneda.format(valor);
  }

  invalidar(): void {
    this.revision++;
    this.resultados = [];
    this.resumen = [];
    this.titulares = 0;
    this.saldoTotal = 0;
    this.error = '';
  }

  private prepararResumen(): void {
    const nuevas = this.filtros.tipoInforme === 'NUEVAS';
    this.titulares = new Set(this.resultados.map(x => String(x.documento ?? '').trim()).filter(Boolean)).size;
    this.saldoTotal = this.resultados.reduce((total, x) =>
      total + (Number(nuevas ? x.saldo_inicial : x.ultimo_saldo) || 0), 0);
    const agrupar = (campo: (x: any) => string, color: string) => {
      const grupos = new Map<string, number>();
      for (const x of this.resultados) {
        const nombre = campo(x) || 'Sin información';
        grupos.set(nombre, (grupos.get(nombre) ?? 0) + 1);
      }
      return Array.from(grupos, ([nombre, cantidad]) => ({ nombre, cantidad, color }));
    };
    const meses = agrupar(x => String(nuevas ? x.fecha_apertura ?? '' : x.fecha_retiro ?? '').slice(0, 7), nuevas ? '#26966f' : '#cf4545');
    meses.sort((a, b) => a.nombre.localeCompare(b.nombre));
    const formas = agrupar(x => String(x.forma ?? ''), '#1e6095');
    const catalogo: Record<string, string> = {
      'APORTES SOCIALES': '#1e6095',
      'AHORRO ORDINARIO': '#26966f',
      'AHORRO ESCOLAR': '#e58b25',
      'CON ORDEN DE PAGO': '#d6b400',
      'AHORRO PAGA DIARIO': '#8649b5',
      'TARJETA DEBITO': '#cf4545',
      'T.A.C. PROYECTAMOS': '#64748b'
    };
    for (const fila of formas) {
      const nombre = fila.nombre.toUpperCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '');
      const clave = Object.keys(catalogo).find(k => nombre.includes(k));
      fila.color = clave ? catalogo[clave] : '#64748b';
    }
    this.resumen = [
      { titulo: 'Distribución mensual', filas: meses },
      { titulo: 'Distribución por forma de ahorro', filas: formas },
      { titulo: 'Distribución por agencia', filas: agrupar(x => String(x.agencia ?? ''), '#1e6095') }
    ];
  }

  ancho(cantidad: number, filas: { cantidad: number }[]): number {
    return cantidad * 100 / Math.max(1, ...filas.map(f => f.cantidad));
  }

  participacion(cantidad: number): string {
    return this.moneda.format(this.resultados.length ? cantidad * 100 / this.resultados.length : 0) + ' %';
  }

  cargando = false;
  error = '';
  resultados: any[] = [];

  // ============================================================
  // 🔄 Cargar combos
  // ============================================================
  async ngOnInit(): Promise<void> {
    try {
      // 🔹 Agencias
      const ag = await this.generalApi.listarAgencias().toPromise();
      this.agencias = ag ?? [];

      // 🔹 Formas de ahorro
      const fo =
        await this.formasApi.listar().toPromise();

      this.formas = Array.from(
        new Map(
          (fo || []).map(f => [
            f.codigoForma,
            f
          ])
        ).values()
      ).sort((a: any, b: any) =>
        String(a.codigoForma)
          .localeCompare(String(b.codigoForma))
      );

    } catch (e) {
      console.error('Error cargando catálogos:', e);
      this.agencias = [];
      this.formas = [];
    }
  }

  // ============================================================
  // 🔍 Buscar
  // ============================================================
  async buscar(): Promise<void> {
    if (this.cargando) return;
    this.invalidar();
    const revision = this.revision;

    if (!this.filtros.forma || this.filtros.forma === '0') {
      this.error = 'Seleccione una forma.';
      return;
    }

    if (!this.filtros.fechaInicial || !this.filtros.fechaFinal) {
      this.error = 'Debe indicar el rango de fechas.';
      return;
    }

    if (this.filtros.fechaInicial > this.filtros.fechaFinal) {
      this.error = 'La fecha inicial no puede superar la final.';
      return;
    }

    this.cargando = true;

    try {
      const body = {
        idAgencia: Number(this.filtros.agencia || 0),
        forma: this.filtros.forma,
        tipoInforme: this.filtros.tipoInforme,
        fechaInicial: this.filtros.fechaInicial,
        fechaFinal: this.filtros.fechaFinal
      };

      const res: any = await this.api.consultar(body);
      if (revision !== this.revision) return;
      this.resultados = Array.isArray(res) ? res : [];
      this.prepararResumen();

    } catch (e) {
      console.error('Error consultando cuentas NR:', e);
      if (revision === this.revision) {
        this.error = 'No se pudo obtener la información.';
      }
    } finally {
      this.cargando = false;
    }
  }

  // ============================================================
  // 🧹 Limpiar
  // ============================================================
  limpiar(): void {
    this.filtros = {
      agencia: '0',
      forma: '',
      tipoInforme: 'NUEVAS',
      fechaInicial: '',
      fechaFinal: ''
    };

    this.invalidar();
  }

  // ============================================================
  // 📤 Exportar
  // ============================================================
  exportar(): void {
    if (!this.resultados.length) {
      alert('No hay datos para exportar.');
      return;
    }

    this.exporter.exportarExcel(
      this.resultados,
      this.filtros.tipoInforme
    );
  }

  // ============================================================
  // 🖨️ Imprimir
  // ============================================================
  imprimir(): void {
    if (!this.resultados.length) {
      alert('No hay datos para imprimir.');
      return;
    }

    // 🔵 Agrupar (usa el método del exporter)
    const agrupado = (this.exporter as any).agrupar(
      this.resultados,
      this.filtros.tipoInforme
    );

    // 🔵 Llamar al print con datos agrupados
    this.printer.imprimir(
      agrupado,
      {
        fechaInicial: this.filtros.fechaInicial,
        fechaFinal: this.filtros.fechaFinal,
        tipoInforme: this.filtros.tipoInforme
      }
    );
  }

}
