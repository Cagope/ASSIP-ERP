import { CommonModule } from '@angular/common';
import { Component, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  AgenciaCruce, CdatCruceContabilidadApi, FilaCruce,
  RespuestaCruce, SaldosCruce, SolicitudCruce
} from './cdat-cruce-contabilidad.api';

interface GrupoCruce extends AgenciaCruce {
  filas: FilaCruce[];
  total: SaldosCruce;
}

@Component({
  selector: 'app-cdat-cruce-contabilidad',
  standalone: true,
  imports: [CommonModule, FormsModule],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './cdat-cruce-contabilidad.component.html',
  styleUrls: ['./cdat-cruce-contabilidad.component.scss']
})
export class CdatCruceContabilidadComponent {
  readonly hoy = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'America/Bogota', year: 'numeric', month: '2-digit', day: '2-digit'
  }).format(new Date());
  model: SolicitudCruce = { idAgencia: null, fechaCorte: this.hoy };
  agencias: AgenciaCruce[] = [];
  resultado: RespuestaCruce | null = null;
  grupos: GrupoCruce[] = [];
  cargando = true;
  procesando = false;
  imprimiendo = false;
  error = '';
  private readonly formato = new Intl.NumberFormat('es-CO', {
    minimumFractionDigits: 2, maximumFractionDigits: 2
  });

  constructor(private api: CdatCruceContabilidadApi) {
    void this.cargarAgencias();
  }

  async cargarAgencias(): Promise<void> {
    try {
      this.agencias = await this.api.agencias();
      if (this.agencias.length === 1) this.model.idAgencia = this.agencias[0].id_agencia;
      if (!this.agencias.length) this.error = 'No tiene agencias autorizadas.';
    } catch {
      this.error = 'No se pudieron cargar las agencias.';
    } finally {
      this.cargando = false;
    }
  }

  limpiarResultado(): void {
    this.resultado = null;
    this.grupos = [];
    this.error = '';
  }

  async verificar(): Promise<void> {
    if (this.procesando || this.cargando || !this.agencias.length) return;
    this.limpiarResultado();
    if (!this.model.fechaCorte || this.model.fechaCorte > this.hoy) {
      this.error = 'Seleccione una fecha de corte válida.';
      return;
    }
    this.procesando = true;
    try {
      const respuesta = await this.api.consultar({ ...this.model });
      const grupos = new Map<number, GrupoCruce>();
      for (const fila of respuesta.detalle) {
        let grupo = grupos.get(fila.id_agencia);
        if (!grupo) {
          grupo = { ...fila, filas: [], total: { saldo_contabilidad: null, saldo_cdat: null, diferencia: null } };
          grupos.set(fila.id_agencia, grupo);
        }
        grupo.filas.push(fila);
      }
      this.grupos = Array.from(grupos.values());
      for (const grupo of this.grupos) {
        for (const campo of ['saldo_contabilidad', 'saldo_cdat', 'diferencia'] as const) {
          grupo.total[campo] = grupo.filas.some(f => f[campo] == null)
            ? null : Math.round(grupo.filas.reduce((s, f) => s + Number(f[campo]), 0) * 100) / 100;
        }
      }
      this.resultado = respuesta;
    } catch (err: any) {
      this.error = err?.error?.message || 'No se pudo verificar el cruce con Contabilidad.';
    } finally {
      this.procesando = false;
    }
  }

  async imprimir(): Promise<void> {
    if (!this.resultado || this.imprimiendo || this.procesando) return;
    const ventana = window.open('', '_blank');
    if (!ventana) { this.error = 'Permita ventanas emergentes para imprimir.'; return; }
    this.imprimiendo = true;
    this.error = '';
    try {
      const pdf = await this.api.imprimir(this.resultado);
      const url = URL.createObjectURL(pdf);
      ventana.location.href = url;
      setTimeout(() => URL.revokeObjectURL(url), 120000);
    } catch (err: any) {
      ventana.close();
      this.error = err?.status === 409 ? 'El resultado cambió. Verifique nuevamente.' : 'No se pudo generar el PDF.';
    } finally {
      this.imprimiendo = false;
    }
  }

  moneda(valor: number | null): string {
    return valor == null ? 'SIN SALDO' : this.formato.format(valor);
  }

  get estado(): string {
    if (!this.resultado?.resumen.completo) return 'VERIFICACIÓN INCOMPLETA';
    return this.resultado.detalle.every(f => f.diferencia === 0) ? 'CUADRADO' : 'CON DIFERENCIAS';
  }
}
