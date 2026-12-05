import { Component, inject, ChangeDetectorRef, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { SessionService } from '../../../core/auth/session.service';
import { ComposicionSaldosApi, Categoria, Filtros, Producto } from './composicion-saldos.api';

interface Grafica {
  codigo: string;
  nombreForma: string;
  total: number;
  filas: (Categoria & { porcentaje: number; color: string })[];
}
interface Bloque {
  producto: Producto;
  titulo: string;
  graficas: Grafica[];
  error: string;
}

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './composicion-saldos.component.html',
  styleUrl: './composicion-saldos.component.scss'
})
export class ComposicionSaldosComponent implements OnInit {
  private readonly api = inject(ComposicionSaldosApi);
  private readonly sesion = inject(SessionService);
  private readonly cd = inject(ChangeDetectorRef);
  readonly agencias = this.sesion.getAgencias().filter(a => a.idAgencia !== null);
  readonly hoy = new Intl.DateTimeFormat('sv-SE', { timeZone: 'America/Bogota' }).format(new Date());
  modalidad = 'ACTUAL';
  filtros: Filtros = { corte: this.hoy, idAgencia: 0, tipo: 'GENERO' };
  aplicado: Filtros | null = null;
  tipos: string[] = [];
  bloques: Bloque[] = [];
  ocupado = false;
  cargando = true;
  exportando = false;
  error = '';
  readonly etiquetas: Record<string, string> = {
    GENERO: 'Género', ESTRATO: 'Estrato social', ESCOLARIDAD: 'Escolaridad',
    ESTADO_CIVIL: 'Estado civil', OCUPACION: 'Ocupación', SECTOR_ECONOMICO: 'Sector económico',
    MUNICIPIO: 'Municipio', ZONA: 'Zona', SUBZONA: 'Subzona', VIVIENDA: 'Tipo de vivienda',
    CABEZA_FAMILIA: 'Cabeza de familia', HIJOS: 'Número de hijos'
  };

  async ngOnInit(): Promise<void> {
    try {
      this.tipos = await firstValueFrom(this.api.tipos());
      if (!this.tipos.includes(this.filtros.tipo)) this.filtros.tipo = this.tipos[0] ?? '';
    } catch (e) {
      this.error = await this.mensaje(e);
    } finally {
      this.cargando = false;
      this.cd.markForCheck();
    }
  }

  invalidar(): void {
    this.aplicado = null;
    this.bloques = [];
    this.error = '';
    if (this.modalidad === 'ACTUAL') this.filtros.corte = this.hoy;
  }

  async consultar(): Promise<void> {
    if (this.ocupado || !this.filtros.tipo || !this.filtros.corte || this.filtros.corte > this.hoy) return;
    this.invalidar();
    this.ocupado = true;
    const filtros = { ...this.filtros };
    const productos: Producto[] = ['DEPOSITOS', 'CARTERA', 'CDAT'];
    try {
      this.bloques = await Promise.all(productos.map(async producto => {
        const bloque: Bloque = { producto, titulo: producto === 'DEPOSITOS' ? 'Depósitos' : producto === 'CARTERA' ? 'Cartera' : 'CDAT', graficas: [], error: '' };
        try {
          const filas = await firstValueFrom(this.api.consultar(producto, filtros));
          bloque.graficas = this.agrupar(filas);
        } catch (e) {
          bloque.error = await this.mensaje(e);
        }
        return bloque;
      }));
      this.aplicado = filtros;
    } finally {
      this.ocupado = false;
      this.cd.markForCheck();
    }
  }

  private agrupar(filas: Categoria[]): Grafica[] {
    const grupos = new Map<string, Categoria[]>();
    for (const fila of filas) {
      const codigo = fila.codigo;
      if (!grupos.has(codigo)) grupos.set(codigo, []);
      grupos.get(codigo)!.push(fila);
    }
    return [...grupos.entries()].sort(([a], [b]) => a.localeCompare(b)).map(([codigo, datos]) => {
      const total = datos.reduce((s, f) => s + Number(f.saldo), 0);
      return {
        codigo, nombreForma: datos[0]?.nombreForma || "", total,
        filas: datos.sort((a, b) => Number(b.saldo) - Number(a.saldo)).map(f => ({
          ...f, porcentaje: total > 0 ? Number(f.saldo) / total * 100 : 0,
          color: this.color(f.categoria)
        }))
      };
    });
  }

  private color(categoria: string): string {
    if (/inconsistente|sin hoja/i.test(categoria)) return '#b91c1c';
    if (/sin informaci/i.test(categoria)) return '#d97706';
    const colores = ['#2563eb', '#047857', '#0891b2', '#7c3aed', '#475569', '#be185d'];
    let hash = 0;
    for (const letra of categoria) hash = (hash * 31 + letra.charCodeAt(0)) >>> 0;
    return colores[hash % colores.length];
  }

  async excel(bloque: Bloque): Promise<void> {
    if (!this.aplicado || this.exportando || bloque.error) return;
    this.exportando = true;
    this.error = '';
    try {
      const filtros = { ...this.aplicado };
      const archivo = await firstValueFrom(this.api.excel(bloque.producto, filtros));
      const url = URL.createObjectURL(archivo);
      const enlace = document.createElement('a');
      enlace.href = url;
      enlace.download = `composicion_${bloque.producto}_${filtros.tipo}_${filtros.corte}.xlsx`;
      enlace.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (e) {
      this.error = await this.mensaje(e);
    } finally {
      this.exportando = false;
      this.cd.markForCheck();
    }
  }

  private async mensaje(e: unknown): Promise<string> {
    const fallo = e as { error?: any; status?: number; message?: string };
    let detalle = fallo.error;
    if (detalle instanceof Blob) {
      try { detalle = JSON.parse(await detalle.text()); } catch { detalle = null; }
    }
    return detalle?.message || detalle?.detail || detalle?.mensaje || fallo.message || 'No fue posible completar la operación.';
  }
}
