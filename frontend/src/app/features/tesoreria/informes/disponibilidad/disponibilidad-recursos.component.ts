import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, DestroyRef, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, map, timeout, Observable } from 'rxjs';
import { DisponibilidadRecursosApi } from './disponibilidad-recursos.api';
import {
  AgenciaDisponibilidad,
  AuxiliarDisponibilidad,
  DisponibilidadRequest,
  DisponibilidadResponse,
  FilaDisponibilidad
} from './disponibilidad-recursos.models';

interface GrupoInforme {
  nombre: string;
  filas: FilaDisponibilidad[];
  total: number;
}

@Component({
  selector: 'app-disponibilidad-recursos',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './disponibilidad-recursos.component.html',
  styleUrl: './disponibilidad-recursos.component.scss'
})
export class DisponibilidadRecursosComponent implements OnInit {
  private readonly api = inject(DisponibilidadRecursosApi);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly destroyRef = inject(DestroyRef);

  readonly hoy = this.fechaLocal(new Date());
  readonly grupos = [
    { codigo: '11', nombre: 'TODOS LOS GRUPOS' },
    { codigo: '1105', nombre: '1105 - CAJAS' },
    { codigo: '1110', nombre: '1110 - BANCOS' },
    { codigo: '1115', nombre: '1115 - EQUIVALENTES AL EFECTIVO' },
    { codigo: '1120', nombre: '1120 - EFECTIVO RESTRINGIDO' }
  ];
  filtro: DisponibilidadRequest = {
    idAgencia: null,
    fechaCorte: this.hoy,
    grupo: '11',
    modalidad: 'RESUMIDO'
  };
  agencias: AgenciaDisponibilidad[] = [];
  resultado: DisponibilidadResponse | null = null;
  secciones: GrupoInforme[] = [];
  cargando = false;
  exportando = false;
  private cuentaAuxiliar: FilaDisponibilidad | null = null;
  agenciasListas = false;
  error = '';
  auxiliar: AuxiliarDisponibilidad | null = null;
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

  composicion(fila: FilaDisponibilidad): FilaDisponibilidad[] {
    return (this.resultado?.cuentas ?? []).filter(c =>
      c.codigo_cuenta === fila.codigo_cuenta || c.codigo_banco_contable === fila.codigo_cuenta);
  }

  abrirAuxiliar(fila: FilaDisponibilidad): void {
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
      `disponibilidad_${this.resultado.modalidad}_${this.resultado.fechaCorte}.xlsx`);
  }

  exportarAuxiliaresExcel(): void {
    if (!this.resultado || this.exportando || this.cargando) {
      return;
    }
    this.descargarExcel(this.api.exportarAuxiliaresExcel({ ...this.filtro }),
      `auxiliares_disponibilidad_${this.resultado.fechaCorte}.xlsx`);
  }

  exportarAuxiliarExcel(): void {
    const cuenta = this.cuentaAuxiliar;
    if (!this.auxiliar || !this.resultado || !cuenta?.id_agencia ||
        !cuenta.id_catalogo_cuenta || this.exportando) return;
    this.descargarExcel(this.api.exportarAuxiliarExcel(cuenta.id_agencia,
      cuenta.id_catalogo_cuenta, this.resultado.fechaCorte),
      `auxiliar_disponibilidad_${cuenta.codigo_agencia}_${cuenta.codigo_cuenta}_${this.resultado.fechaCorte}.xlsx`);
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

  private prepararGraficos(r: DisponibilidadResponse): void {
    const construir = (titulo: string, clave: (c: FilaDisponibilidad) => string,
      nombre: (c: FilaDisponibilidad) => string, actual: FilaDisponibilidad[], anterior: FilaDisponibilidad[]) => {
      const claves = new Map<string, string>();
      for (const c of [...actual, ...anterior]) {
        if (Number(c.saldo) !== 0 && c.saldo != null) claves.set(clave(c), nombre(c));
      }
      const sumar = (filas: FilaDisponibilidad[]) => filas.reduce((s, c) => s + Number(c.saldo ?? 0), 0);
      return { titulo, datos: [...claves].map(([k, n]) => {
        const prev = anterior.filter(c => clave(c) === k);
        return { nombre: n, actual: sumar(actual.filter(c => clave(c) === k)),
          anterior: !prev.length || prev.some(c => c.saldo == null) ? null : sumar(prev) };
      }) };
    };
    const a = r.cuentas ?? [];
    const b = r.cuentasComparativas ?? [];
    this.graficos = [
      construir('Composición por grupo contable', c => c.grupo, c => c.grupo, a, b),
      construir('Recursos por entidad financiera', c => c.codigo_banco_contable ?? '', c => c.nombre_banco ?? '',
        a.filter(c => c.grupo === 'BANCOS'), b.filter(c => c.grupo === 'BANCOS')),
      construir('Recursos por agencia', c => c.codigo_agencia ?? '', c => c.nombre_agencia ?? '', a, b)
    ].filter(g => g.datos.length > 0);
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
  private agrupar(filas: FilaDisponibilidad[]): GrupoInforme[] {
    const grupos = new Map<string, FilaDisponibilidad[]>();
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
    console.error('Disponibilidad de recursos:', error);
    this.error = error?.error?.message || error?.error?.mensaje || mensaje;
    this.cdr.markForCheck();
  }

  private fechaLocal(fecha: Date): string {
    const mes = String(fecha.getMonth() + 1).padStart(2, '0');
    const dia = String(fecha.getDate()).padStart(2, '0');
    return `${fecha.getFullYear()}-${mes}-${dia}`;
  }
}
