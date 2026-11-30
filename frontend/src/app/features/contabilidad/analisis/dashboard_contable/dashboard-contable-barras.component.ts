
import { ChangeDetectionStrategy, Component, Input } from '@angular/core';

export interface BarraContable {
  etiqueta: string;
  valor: number;
}

/** Gráfico de barras CSS, siguiendo el patrón visual del dashboard de Cartera. */
@Component({
  selector: 'app-dashboard-contable-barras',
  standalone: true,
  imports: [],
  templateUrl: './dashboard-contable-barras.component.html',
  styleUrl: './dashboard-contable-barras.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DashboardContableBarrasComponent {
  @Input() titulo = '';
  @Input() subtitulo = '';
  @Input() data: BarraContable[] = [];

  readonly moneda = new Intl.NumberFormat('es-CO', {
    style: 'currency', currency: 'COP', maximumFractionDigits: 2
  });

  get maximo(): number {
    return Math.max(0, ...this.data.map(item => Math.abs(item.valor)));
  }

  ancho(valor: number): number {
    return this.maximo > 0 ? Math.abs(valor) / this.maximo * 100 : 0;
  }

  dinero(valor: number): string {
    return this.moneda.format(valor);
  }
}
