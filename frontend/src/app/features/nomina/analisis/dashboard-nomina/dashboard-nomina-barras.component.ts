
import { ChangeDetectionStrategy, Component, Input } from '@angular/core';

export interface BarraNomina {
  etiqueta: string;
  valor: number;
}

/** Gráfico de barras CSS, siguiendo el patrón visual del dashboard de Cartera. */
@Component({
  selector: 'app-dashboard-nomina-barras',
  standalone: true,
  imports: [],
  templateUrl: './dashboard-nomina-barras.component.html',
  styleUrl: './dashboard-nomina-barras.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DashboardNominaBarrasComponent {
  @Input() titulo = '';
  @Input() subtitulo = '';
  @Input() data: BarraNomina[] = [];

  readonly moneda = new Intl.NumberFormat('es-CO', {
    maximumFractionDigits: 0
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
