import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, DestroyRef, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, map, timeout, Observable } from 'rxjs';
import { FondoLiquidezApi } from './fondo-liquidez.api';
import {
  AgenciaFondoLiquidez,
  AuxiliarFondoLiquidez,
  FondoLiquidezRequest,
  FondoLiquidezResponse,
  FilaFondoLiquidez
} from './fondo-liquidez.models';

interface GrupoInforme {
  nombre: string;
  filas: FilaFondoLiquidez[];
  total: number;
}

@Component({
  selector: 'app-fondo-liquidez',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './fondo-liquidez.component.html',
  styleUrl: './fondo-liquidez.component.scss'
})
export class FondoLiquidezComponent implements OnInit {
  private readonly api = inject(FondoLiquidezApi);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly destroyRef = inject(DestroyRef);

  readonly hoy = this.fechaLocal(new Date());
  readonly grupos = [{ codigo: '1120', nombre: 'FONDO DE LIQUIDEZ' }];
  filtro: FondoLiquidezRequest = {
    idAgencia: null,
    fechaCorte: this.hoy,
    grupo: '1120',
    modalidad: 'RESUMIDO'
  };
  agencias: AgenciaFondoLiquidez[] = [];
  resultado: FondoLiquidezResponse | null = null;
  secciones: GrupoInforme[] = [];
  cargando = false;
  exportando = false;
  private cuentaAuxiliar: FilaFondoLiquidez | null = null;
  agenciasListas = false;
  error = '';
  auxiliar: AuxiliarFondoLiquidez | null = null;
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

  composicion(fila: FilaFondoLiquidez): FilaFondoLiquidez[] {
    return (this.resultado?.cuentas ?? []).filter(c =>
      c.codigo_cuenta === fila.codigo_cuenta || c.codigo_banco_contable === fila.codigo_cuenta);
  }

  abrirAuxiliar(fila: FilaFondoLiquidez): void {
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
      `fondo_liquidez_${this.resultado.modalidad}_${this.resultado.fechaCorte}.xlsx`);
  }

  exportarAuxiliaresExcel(): void {
    if (!this.resultado || this.exportando || this.cargando) {
      return;
    }
    this.descargarExcel(this.api.exportarAuxiliaresExcel({ ...this.filtro }),
      `auxiliares_fondo_liquidez_${this.resultado.fechaCorte}.xlsx`);
  }

  exportarAuxiliarExcel(): void {
    const cuenta = this.cuentaAuxiliar;
    if (!this.auxiliar || !this.resultado || !cuenta?.id_agencia ||
        !cuenta.id_catalogo_cuenta || this.exportando) return;
    this.descargarExcel(this.api.exportarAuxiliarExcel(cuenta.id_agencia,
      cuenta.id_catalogo_cuenta, this.resultado.fechaCorte),
      `auxiliar_fondo_liquidez_${cuenta.codigo_agencia}_${cuenta.codigo_cuenta}_${this.resultado.fechaCorte}.xlsx`);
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
  promedio: number | null = null;
  mesesValidos = 0;
  anterior: number | null = null;
  ahorros = 0;
  cdt = 0;

  private prepararGraficos(r: FondoLiquidezResponse): void {
    const sumar = (filas: FilaFondoLiquidez[]) =>
      filas.reduce((s, c) => s + Math.round(Number(c.saldo ?? 0) * 100), 0) / 100;
    const instrumento = (c: FilaFondoLiquidez) => c.codigo_cuenta === '11200501' ? 'Ahorros' : 'CDT';
    const comparativas = r.cuentasComparativas ?? [];
    const completa = comparativas.length > 0 && r.agencias.every(a =>
      comparativas.some(c => c.id_agencia === a.id_agencia) &&
      comparativas.filter(c => c.id_agencia === a.id_agencia).every(c => c.saldo != null));
    this.anterior = completa ? sumar(comparativas) : null;
    this.ahorros = sumar(r.cuentas.filter(c => instrumento(c) === 'Ahorros'));
    this.cdt = sumar(r.cuentas.filter(c => instrumento(c) === 'CDT'));
    const construir = (titulo: string, clave: (c: FilaFondoLiquidez) => string) => {
      const nombres = new Set([...r.cuentas, ...comparativas].filter(c => Number(c.saldo) !== 0).map(clave));
      return { titulo, datos: [...nombres].map(nombre => ({
        nombre,
        actual: sumar(r.cuentas.filter(c => clave(c) === nombre)),
        anterior: completa ? sumar(comparativas.filter(c => clave(c) === nombre)) : null
      })) };
    };
    this.graficos = [
      construir('Composición por instrumento', instrumento),
      construir('Composición por cuenta', c => c.nombre_cuenta),
      construir('Composición por agencia', c => c.nombre_agencia ?? '')
    ].filter(g => g.datos.length > 0);
    const fechas = [...new Set((r.historico ?? []).map(h => h.corte))].sort();
    this.historico = fechas.map(fecha => {
      const filas = r.historico.filter(h => h.corte === fecha);
      const valido = r.agencias.every(a => filas.some(h => h.id_agencia === a.id_agencia && h.estado === 'CERRADO' && h.saldo != null));
      return { nombre: fecha.slice(0, 7), anterior: valido ? filas.reduce((s, h) => s + Number(h.saldo), 0) : null, actual: 0 };
    });
    const validos = this.historico.filter(h => h.anterior != null);
    this.mesesValidos = validos.length;
    this.promedio = validos.length ? validos.reduce((s, h) => s + Number(h.anterior), 0) / validos.length : null;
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
  private agrupar(filas: FilaFondoLiquidez[]): GrupoInforme[] {
    const grupos = new Map<string, FilaFondoLiquidez[]>();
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
    console.error('Fondo de liquidez:', error);
    this.error = error?.error?.message || error?.error?.mensaje || mensaje;
    this.cdr.markForCheck();
  }

  private fechaLocal(fecha: Date): string {
    const mes = String(fecha.getMonth() + 1).padStart(2, '0');
    const dia = String(fecha.getDate()).padStart(2, '0');
    return `${fecha.getFullYear()}-${mes}-${dia}`;
  }
}
