import { Component, inject, DestroyRef, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, timeout } from 'rxjs';
import { PrimerAvisoApi, ArchivoCarta, CartasGeneradas, BloqueGenerado } from './primer-aviso.api';
import { Agencia, Credito, PrimerAvisoResponse } from './primer-aviso.models';

@Component({
  selector: 'app-primer-aviso',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './primer-aviso.component.html',
  styleUrls: ['./primer-aviso.component.scss']
})
export class PrimerAvisoComponent {
  private readonly api = inject(PrimerAvisoApi);
  private readonly destroy = inject(DestroyRef);
  private readonly cdr = inject(ChangeDetectorRef);

  agencias: Agencia[] = [];
  agencia: number | null = null;
  corte = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'America/Bogota', year: 'numeric', month: '2-digit', day: '2-digit'
  }).format(new Date());
  buscar = '';
  linea = '';
  zona = '';
  municipio = '';
  subzona = '';
  bloqueAbierto = false;
  bloqueGenerado: BloqueGenerado | null = null;
  observacionBloque = '';
  seleccion = new Set<number>();
  ocupado = false;
  error = '';
  mensaje = '';
  gestionando = false;
  cartasGeneradas: CartasGeneradas | null = null;
  observacion = '';
  resultado: PrimerAvisoResponse | null = null;
  seleccionado: Credito | null = null;

  constructor() {
    this.ocupado = true;
    this.api.agencias().pipe(
      timeout(30000),
      takeUntilDestroyed(this.destroy),
      finalize(() => { this.ocupado = false; this.cdr.markForCheck(); })
    ).subscribe({
      next: agencias => {
        this.agencias = agencias;
        if (agencias.length === 1) this.agencia = agencias[0].id_agencia;
        if (!agencias.length) this.error = 'No hay agencias autorizadas.';
      },
      error: e => this.error = e.error?.message || 'No fue posible cargar agencias.'
    });
  }

  get lineas(): Credito[] {
    return Array.from(new Map((this.resultado?.detalle ?? []).map(
      fila => [fila.codigo_linea_credito, fila]
    )).values());
  }

  get filas(): Credito[] {
    return (this.resultado?.detalle ?? []).filter(fila => {
      if (this.linea && fila.codigo_linea_credito !== this.linea) return false;
      return (!this.zona || fila.nombre_zona === this.zona)
        && (!this.municipio || fila.nombre_ciudad === this.municipio)
        && (!this.subzona || fila.nombre_sub_zona === this.subzona);
    });
  }

  get gestionados(): number {
    return this.filas.filter(fila => fila.ultimo_primer_aviso === this.corte).length;
  }

  invalidar(): void {

    this.gestionando = false;
    this.resultado = null;
    this.seleccionado = null;
    this.linea = '';
    this.zona = '';
    this.municipio = '';
    this.subzona = '';
    this.bloqueAbierto = false;
    this.seleccion.clear();
    this.error = '';
  }

  consultar(): void {
    if (this.agencia === null || this.ocupado) return;
    this.invalidar();
    this.ocupado = true;
    this.api.consultar(this.corte, this.agencia, this.buscar.trim()).pipe(
      timeout(120000),
      takeUntilDestroyed(this.destroy),
      finalize(() => { this.ocupado = false; this.cdr.markForCheck(); })
    ).subscribe({
      next: resultado => this.resultado = resultado,
      error: e => this.error = e.error?.message || e.error?.mensaje || 'No fue posible consultar los créditos.'
    });
  }
  get zonas(): string[] {
    return [...new Set((this.resultado?.detalle ?? [])
      .map(f => f.nombre_zona).filter((z): z is string => !!z))].sort();
  }

  cambiarFiltros(): void {
    this.gestionando = false;
    this.bloqueAbierto = false;
    this.seleccion.clear();
    this.seleccionado = null;
  }

  marcar(fila: Credito, marcado: boolean): void {
    if (marcado && !this.ocupado && fila.ultimo_primer_aviso !== this.corte && !this.buscar.trim()) {
      this.seleccion.add(fila.id_cartera_credito);
    } else {
      this.seleccion.delete(fila.id_cartera_credito);
    }
  }

  marcarTodos(marcado: boolean): void {
    this.filas.forEach(fila => this.marcar(fila, marcado));
  }

  get todosMarcados(): boolean {
    const elegibles = this.filas.filter(f => f.ultimo_primer_aviso !== this.corte);
    return elegibles.length > 0 && elegibles.every(
      fila => this.seleccion.has(fila.id_cartera_credito));
  }
  destinatarios(fila: Credito): import('./primer-aviso.models').Destinatario[] {
    return [fila, ...(fila.codeudores ?? [])];
  }
  gestionar(fila: Credito): void {
    this.seleccionado = fila;
    this.gestionando = true;
    this.error = '';
    this.mensaje = '';
    const fecha = this.corte.split('-').reverse().join('/');
    this.observacion = `SE GENERA PARA ENVIO CARTA DE PRIMER AVISO. FECHA DE GENERACIÓN ${fecha}`;
  }

  guardarIndividual(): void {
    const fila = this.seleccionado;
    if (!fila || this.ocupado || !this.observacion.trim()) return;
    this.ocupado = true;
    this.error = '';
    this.api.generarIndividual(fila.id_cartera_credito, fila.pagare, this.observacion.trim()).pipe(
      takeUntilDestroyed(this.destroy),
      finalize(() => { this.ocupado = false; this.cdr.markForCheck(); })
    ).subscribe({
      next: cartas => {
        this.cartasGeneradas = cartas;
        fila.ultimo_primer_aviso = this.corte;
        this.gestionando = false;
        this.seleccionado = null;
        this.mensaje = 'Gestiones registradas y cartas generadas correctamente.';
      },
      error: async e => {
        try {
          const datos = e.error instanceof Blob ? JSON.parse(await e.error.text()) : e.error;
          this.error = datos?.message || datos?.mensaje || 'No fue posible generar las cartas.';
        } catch {
          this.error = 'No fue posible confirmar la generación. Consulte antes de reintentar.';
        }
        this.cdr.markForCheck();
      }
    });
  }

  descargarCarta(archivo: ArchivoCarta): void {
    if (!archivo?.contenido || !archivo.nombre) {
      this.error = 'El archivo no está disponible para descargar.';
      this.cdr.markForCheck();
      return;
    }

    try {
      const binario = atob(archivo.contenido);
      const bytes = new Uint8Array(binario.length);
      for (let i = 0; i < binario.length; i++) {
        bytes[i] = binario.charCodeAt(i);
      }
      const tipo = archivo.nombre.endsWith('.zip') ? 'application/zip' : 'application/pdf';
      const url = URL.createObjectURL(new Blob([bytes], { type: tipo }));
      const enlace = document.createElement('a');
      enlace.href = url;
      enlace.download = archivo.nombre;
      document.body.appendChild(enlace);
      enlace.click();
      enlace.remove();
      setTimeout(() => URL.revokeObjectURL(url), 30000);
    } catch {
      this.error = 'No fue posible descargar ' + archivo.nombre + '. Intente con el botón de descarga.';
      this.cdr.markForCheck();
    }
  }


  get municipios(): string[] {
    return [...new Set((this.resultado?.detalle ?? []).map(f => f.nombre_ciudad)
      .filter((v): v is string => !!v))].sort();
  }

  get subzonas(): string[] {
    return [...new Set((this.resultado?.detalle ?? []).map(f => f.nombre_sub_zona)
      .filter((v): v is string => !!v))].sort();
  }

  get seleccionadosBloque(): Credito[] {
    return this.filas.filter(f => this.seleccion.has(f.id_cartera_credito)
      && f.ultimo_primer_aviso !== this.corte);
  }

  get cantidadBloque(): number {
    return this.seleccionadosBloque.reduce((n, f) => n + new Set(
      this.destinatarios(f).map(d => d.id_datos_personal)).size, 0);
  }

  abrirBloque(): void {
    if (this.ocupado || this.buscar.trim() || !this.seleccionadosBloque.length) return;
    this.seleccionado = null;
    this.gestionando = false;
    this.bloqueAbierto = true;
    this.error = '';
    this.observacionBloque = `SE GENERA PARA ENVIO CARTA DE PRIMER AVISO. FECHA DE GENERACIÓN ${this.corte.split('-').reverse().join('/')}`;
  }

  guardarBloque(): void {
    if (this.ocupado || this.agencia === null || this.buscar.trim()
        || !this.observacionBloque.trim() || !this.seleccionadosBloque.length) return;
    const filas = this.seleccionadosBloque;
    this.ocupado = true;
    this.error = '';
    this.api.generarBloque(this.agencia, this.corte, filas.map(f => f.id_cartera_credito),
      this.observacionBloque.trim()).pipe(
      takeUntilDestroyed(this.destroy),
      finalize(() => { this.ocupado = false; this.cdr.markForCheck(); })
    ).subscribe({
      next: resultado => {
        this.bloqueGenerado = resultado;
        filas.forEach(f => f.ultimo_primer_aviso = this.corte);
        this.seleccion.clear();
        this.bloqueAbierto = false;
        this.mensaje = 'Gestiones registradas. Los dos PDF están disponibles para descargar.';

        // Mostrar las opciones manuales antes de solicitar las descargas.
        this.cdr.markForCheck();
        this.descargarCarta(resultado.cartas);
        this.descargarCarta(resultado.control);
      },
      error: e => this.error = e.error?.message || e.error?.mensaje
        || 'No fue posible confirmar la generación. Consulte antes de reintentar.'
    });
  }

}
