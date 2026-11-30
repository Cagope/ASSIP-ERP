import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize, forkJoin } from 'rxjs';
import { LibroRegistroSocialApi } from './libro-registro-social.api';
import { Agencia, Periodo, Formato, Filtro, Resultado } from './libro-registro-social.models';

@Component({
  selector: 'app-libro-registro-social', standalone: true, imports: [FormsModule],
  templateUrl: './libro-registro-social.component.html',
  styleUrls: ['./libro-registro-social.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class LibroRegistroSocialComponent implements OnInit {
  private readonly api = inject(LibroRegistroSocialApi);
  private readonly moneda = new Intl.NumberFormat('es-CO', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  agencias: Agencia[] = [];
  periodos: Periodo[] = [];
  agencia: number | null = null;
  ano: number | null = null;
  formato: Formato = 'PRUEBA';
  ocupado = false;
  error = '';
  resultado: Resultado | null = null;
  pagina = 0;
  readonly tamano = 100;
  ngOnInit(): void {
    this.ocupado = true;
    forkJoin({ agencias: this.api.agencias(), periodos: this.api.periodos() })
      .pipe(finalize(() => this.ocupado = false)).subscribe({
        next: r => {
          this.agencias = r.agencias;
          this.periodos = r.periodos.sort((a,b) => b.ano - a.ano);
          this.agencia = this.agencias.length === 1 ? this.agencias[0].id : null;
          this.ano = this.periodos[0]?.ano ?? null;
        }, error: e => this.mensaje(e)
      });
  }
  get puedeConsultar(): boolean { return !this.ocupado && this.agencia !== null && this.ano !== null; }
  get filas() { return this.resultado?.detalle.slice(this.pagina * this.tamano, (this.pagina + 1) * this.tamano) ?? []; }
  get paginas(): number { return Math.max(1, Math.ceil((this.resultado?.detalle.length ?? 0) / this.tamano)); }
  private filtro(): Filtro { return { agencia: this.agencia!, ano: this.ano!, formato: this.formato }; }
  invalidar(): void { this.resultado = null; this.pagina = 0; this.error = ''; }
  limpiar(): void { this.invalidar(); this.agencia = null; this.ano = null; this.formato = 'PRUEBA'; }
  consultar(): void {
    if (!this.puedeConsultar) return;
    this.invalidar(); this.ocupado = true;
    this.api.consultar(this.filtro()).pipe(finalize(() => this.ocupado = false)).subscribe({
      next: r => this.resultado = r, error: e => this.mensaje(e)
    });
  }
  pdf(): void {
    if (!this.resultado || this.ocupado) return;
    const nombre = `libro_registro_social_${this.resultado.codigoAgencia}_${this.ano}_${this.formato.toLowerCase()}.pdf`;
    this.ocupado = true; this.error = '';
    this.api.pdf(this.filtro()).pipe(finalize(() => this.ocupado = false)).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url; a.download = nombre; a.click(); URL.revokeObjectURL(url);
      }, error: e => this.mensaje(e)
    });
  }
  numero(n: number): string { return this.moneda.format(n); }
  fecha(s: string | null): string { return s ? s.slice(0,10).split('-').reverse().join('/') : ''; }
  private async mensaje(e: any): Promise<void> {
    let cuerpo = e.error;
    if (cuerpo instanceof Blob) { try { cuerpo = JSON.parse(await cuerpo.text()); } catch { cuerpo = null; } }
    this.error = cuerpo?.message || cuerpo?.detail || 'No se pudo completar la operación.';
  }
}
