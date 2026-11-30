import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, Input } from '@angular/core';

export interface SegmentoContable {
  etiqueta: string;
  valor: number;
}

/** Dona CSS con conic-gradient, según el patrón del dashboard de Cartera. */
@Component({
  selector: 'app-dashboard-contable-donut',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './dashboard-contable-donut.component.html',
  styleUrl: './dashboard-contable-donut.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DashboardContableDonutComponent {
  @Input() titulo = '';
  @Input() subtitulo = '';
  @Input() data: SegmentoContable[] = [];

  readonly colores = ['#2563eb', '#f59e0b', '#047857', '#7c3aed'];
  readonly moneda = new Intl.NumberFormat('es-CO', {
    style: 'currency', currency: 'COP', maximumFractionDigits: 2
  });

  get total(): number {
    return this.data.reduce((total, item) => total + Math.max(0, item.valor), 0);
  }

  get segmentos(): Array<SegmentoContable & { porcentaje: number; color: string }> {
    return this.data.map((item, indice) => ({
      ...item,
      porcentaje: this.total > 0 ? Math.max(0, item.valor) / this.total * 100 : 0,
      color: this.colores[indice % this.colores.length]
    }));
  }

  get fondo(): string {
    if (this.total <= 0) { return '#e2e8f0'; }
    let acumulado = 0;
    const segmentos = this.segmentos.map(item => {
      const inicio = acumulado;
      acumulado += item.porcentaje;
      return `${item.color} ${inicio}% ${acumulado}%`;
    });
    return `conic-gradient(${segmentos.join(', ')})`;
  }

  dinero(valor: number): string {
    return this.moneda.format(valor);
  }
}
