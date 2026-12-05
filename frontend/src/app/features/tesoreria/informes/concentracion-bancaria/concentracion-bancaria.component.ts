import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, DestroyRef, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, map, timeout, Observable } from 'rxjs';
import { ConcentracionBancariaApi } from './concentracion-bancaria.api';
import {
  AgenciaConcentracionBancaria,
  AuxiliarConcentracionBancaria,
  ConcentracionBancariaRequest,
  ConcentracionBancariaResponse,
  FilaConcentracionBancaria
} from './concentracion-bancaria.models';

interface GrupoInforme {
  nombre: string;
  filas: FilaConcentracionBancaria[];
  total: number;
}

@Component({
  selector: 'app-concentracion-bancaria',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './concentracion-bancaria.component.html',
  styleUrl: './concentracion-bancaria.component.scss'
})
export class ConcentracionBancariaComponent implements OnInit {
  private readonly api = inject(ConcentracionBancariaApi);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly destroyRef = inject(DestroyRef);

  readonly hoy = this.fechaLocal(new Date());
  readonly grupos = [{ codigo: '1110', nombre: 'CONCENTRACIÓN BANCARIA' }];
  filtro: ConcentracionBancariaRequest = {
    idAgencia: null,
    fechaCorte: this.hoy,
    grupo: '1110',
    modalidad: 'RESUMIDO'
  };
  agencias: AgenciaConcentracionBancaria[] = [];
  resultado: ConcentracionBancariaResponse | null = null;
  secciones: GrupoInforme[] = [];
  cargando = false;
  exportando = false;
  private cuentaAuxiliar: FilaConcentracionBancaria | null = null;
  agenciasListas = false;
  error = '';
  auxiliar: AuxiliarConcentracionBancaria | null = null;
  auxiliarAbierto = false;
  cargandoAuxiliar = false;
  errorAuxiliar = '';
  expandidos = new Set<string>();
  graficos: { titulo: string; datos: { nombre: string; anterior: number | null; actual: number }[] }[] = [];

  alternar(codigo: string): void {
    if (this.expandidos.has(codigo)) {
      this.expandidos.delete(codigo);
    } else {
      this.expandidos.add(codigo);
    }
  }

  composicion(fila: FilaConcentracionBancaria): FilaConcentracionBancaria[] {
    return (this.resultado?.cuentas ?? []).filter(c =>
      c.codigo_cuenta === fila.codigo_cuenta || c.grupo === fila.codigo_cuenta);
  }

  abrirAuxiliar(fila: FilaConcentracionBancaria): void {
    if (!this.resultado || !fila.id_agencia || !fila.id_catalogo_cuenta || this.cargandoAuxiliar) {
      return;
    }
    this.cuentaAuxiliar = fila;
    this.auxiliarAbierto = true;
    this.cargandoAuxiliar = true;
    this.auxiliar = null;
    this.errorAuxiliar = '';
    this.api.auxiliar(fila.id_agencia, fila.id_catalogo_cuenta, this.resultado.fechaCorte).pipe(
      timeout(120000),
      takeUntilDestroyed(this.destroyRef),
      finalize(() => {
        this.cargandoAuxiliar = false;
        this.cdr.markForCheck();
      })
    ).subscribe({
      next: datos => { this.auxiliar = datos; },
      error: err => {
        this.errorAuxiliar = err?.error?.message || err?.error?.mensaje || 'No fue posible consultar el auxiliar.';
      }
    });
  }

  exportarExcel(): void {
    if (!this.resultado || this.exportando) return;
    this.descargarExcel(this.api.exportarExcel({ ...this.filtro }),
      `concentracion_bancaria_${this.resultado.modalidad}_${this.resultado.fechaCorte}.xlsx`);
  }

  exportarAuxiliaresExcel(): void {
    if (!this.resultado || this.exportando || this.cargando) {
      return;
    }
    this.descargarExcel(this.api.exportarAuxiliaresExcel({ ...this.filtro }),
      `auxiliares_concentracion_bancaria_${this.resultado.fechaCorte}.xlsx`);
  }

  exportarAuxiliarExcel(): void {
    const cuenta = this.cuentaAuxiliar;
    if (!this.auxiliar || !this.resultado || !cuenta?.id_agencia ||
        !cuenta.id_catalogo_cuenta || this.exportando) return;
    this.descargarExcel(this.api.exportarAuxiliarExcel(cuenta.id_agencia,
      cuenta.id_catalogo_cuenta, this.resultado.fechaCorte),
      `auxiliar_concentracion_bancaria_${cuenta.codigo_agencia}_${cuenta.codigo_cuenta}_${this.resultado.fechaCorte}.xlsx`);
  }

  private descargarExcel(peticion: Observable<Blob>, nombre: string): void {
    this.exportando = true;
    peticion.pipe(
      timeout(120000),
      takeUntilDestroyed(this.destroyRef),
      finalize(() => {
        this.exportando = false;
        this.cdr.markForCheck();
      })
    ).subscribe({
      next: archivo => {
        const url = URL.createObjectURL(archivo);
        const enlace = document.createElement('a');
        enlace.href = url;
        enlace.download = nombre;
        enlace.click();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      },
      error: () => {
        if (this.auxiliarAbierto) this.errorAuxiliar = 'No fue posible exportar el auxiliar.';
        else this.error = 'No fue posible exportar el informe.';
      }
    });
  }

  historico: { nombre: string; anterior: number | null; actual: number }[] = [];
  anterior: number | null = null;
  historicoBancos: { nombre: string; datos: { nombre: string; anterior: number | null; actual: number }[] }[] = [];

  private prepararGraficos(r: ConcentracionBancariaResponse): void {
    const sumar = (filas: { saldo: number | null }[]) =>
      filas.reduce((s, c) => s + Number(c.saldo ?? 0), 0);
    const comparativas = r.cuentasComparativas ?? [];
    const completa = r.agencias.every(a =>
      comparativas.some(c => c.id_agencia === a.id_agencia) &&
      comparativas.filter(c => c.id_agencia === a.id_agencia).every(c => c.saldo != null));
    this.anterior = completa ? sumar(comparativas) : null;
    const porcentaje = (valor: number, total: number) => total > 0 ? valor / total * 100 : 0;
    const previoValido = completa && this.anterior !== null && this.anterior > 0 &&
      [...new Set(comparativas.map(c => c.grupo))].every(g => sumar(comparativas.filter(c => c.grupo === g)) >= 0);
    this.graficos = r.hhi == null ? [] : [{
      titulo: 'Participación por entidad financiera (%)',
      datos: r.bancos.map(b => ({
        nombre: b.nombre_cuenta,
        actual: Number(b.participacion ?? 0),
        anterior: previoValido ? porcentaje(sumar(comparativas.filter(c => c.grupo === b.grupo)), this.anterior!) : null
      }))
    }, {
      titulo: 'Participación por agencia (%)',
      datos: r.agencias.filter(a => sumar(r.cuentas.filter(c => c.id_agencia === a.id_agencia)) !== 0).map(a => ({
        nombre: a.nombre_agencia,
        actual: porcentaje(sumar(r.cuentas.filter(c => c.id_agencia === a.id_agencia)), r.total),
        anterior: previoValido ? porcentaje(sumar(comparativas.filter(c => c.id_agencia === a.id_agencia)), this.anterior!) : null
      }))
    }];
    const fechas = [...new Set(r.historico.map(h => h.corte))].sort();
    const grupos = [...new Set(r.historico.map(h => h.grupo))];
    this.historicoBancos = grupos.map(grupo => ({
      nombre: r.historico.find(h => h.grupo === grupo)?.nombre_banco ?? grupo,
      datos: fechas.map(fecha => {
        const filas = r.historico.filter(h => h.corte === fecha);
        const total = sumar(filas);
        const valido = total > 0 && filas.every(h => h.estado === 'CERRADO' && h.saldo != null) &&
          r.agencias.every(a => filas.some(h => h.id_agencia === a.id_agencia)) &&
          grupos.every(g => sumar(filas.filter(h => h.grupo === g)) >= 0);
        return { nombre: fecha.slice(0, 7), anterior: valido ? porcentaje(sumar(filas.filter(h => h.grupo === grupo)), total) : null, actual: 0 };
      })
    })).filter(g => g.datos.some(d => d.anterior !== null && d.anterior !== 0));
  }

  altura(valor: number | null, datos: { anterior: number | null; actual: number }[]): number {
    const maximo = Math.max(1, ...datos.flatMap(d => [Math.abs(d.anterior ?? 0), Math.abs(d.actual)]));
    return Math.abs(valor ?? 0) / maximo * 100;
  }


  ngOnInit(): void {
    this.cargando = true;
    this.api.agencias().pipe(
      timeout(30000),
      takeUntilDestroyed(this.destroyRef),
      finalize(() => {
        this.cargando = false;
        this.cdr.markForCheck();
      })
    ).subscribe({
      next: agencias => {
        this.agencias = agencias;
        this.agenciasListas = agencias.length > 0;
        if (!this.agenciasListas) {
          this.error = 'No tiene agencias autorizadas.';
        }
      },
      error: err => this.mostrarError(err, 'No fue posible consultar las agencias.')
    });
  }

  limpiar(): void {
    this.resultado = null;
    this.secciones = [];
    this.graficos = [];
    this.expandidos.clear();
    this.error = '';
  }

  consultar(): void {
    if (this.cargando || !this.agenciasListas) {
      return;
    }
    this.limpiar();
    if (!this.filtro.fechaCorte || this.filtro.fechaCorte > this.hoy) {
      this.error = 'Seleccione una fecha de corte válida.';
      return;
    }
    this.cargando = true;
    this.api.consultar({ ...this.filtro }).pipe(
      timeout(120000),
      map(respuesta => ({ respuesta, secciones: this.agrupar(respuesta.filas) })),
      takeUntilDestroyed(this.destroyRef),
      finalize(() => {
        this.cargando = false;
        this.cdr.markForCheck();
      })
    ).subscribe({
      next: datos => {
        this.resultado = datos.respuesta;
        this.secciones = datos.secciones;
        this.prepararGraficos(datos.respuesta);
      },
      error: err => this.mostrarError(err, 'No fue posible completar la consulta.')
    });
  }

  // Los subtotales se presentan por grupo; el total general viene del backend.
  private agrupar(filas: FilaConcentracionBancaria[]): GrupoInforme[] {
    const grupos = new Map<string, FilaConcentracionBancaria[]>();
    for (const fila of filas) {
      const codigo = fila.codigo_cuenta.slice(0, 4);
      const registros = grupos.get(codigo) ?? [];
      registros.push(fila);
      grupos.set(codigo, registros);
    }
    return [...grupos.entries()].sort(([a], [b]) => a.localeCompare(b))
      .map(([codigo, registros]) => ({
        nombre: this.grupos.find(g => g.codigo === codigo)?.nombre ?? codigo,
        filas: registros,
        total: registros.reduce((suma, fila) => suma + Math.round(Number(fila.saldo) * 100), 0) / 100
      }));
  }

  private mostrarError(error: any, mensaje: string): void {
    console.error('Concentración bancaria:', error);
    this.error = error?.error?.message || error?.error?.mensaje || mensaje;
    this.cdr.markForCheck();
  }

  private fechaLocal(fecha: Date): string {
    const mes = String(fecha.getMonth() + 1).padStart(2, '0');
    const dia = String(fecha.getDate()).padStart(2, '0');
    return `${fecha.getFullYear()}-${mes}-${dia}`;
  }
}
