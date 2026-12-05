import { Component, OnInit, OnDestroy, ChangeDetectorRef, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom, timeout } from 'rxjs';
import { AbogadosApi } from './abogados.api';
import { Abogado, AbogadoPersona, AbogadoRequest } from './abogados.models';

@Component({
  selector: 'app-abogados',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './abogados.component.html',
  styleUrl: './abogados.component.scss'
})
export class AbogadosComponent implements OnInit, OnDestroy {
  private readonly api = inject(AbogadosApi);
  private readonly cdr = inject(ChangeDetectorRef);
  abogados: Abogado[] = [];
  personas: AbogadoPersona[] = [];
  filtro = '';
  buscar = '';
  ocupado = false;
  error = '';
  mensaje = '';
  abierto = false;
  seleccionado: AbogadoPersona | null = null;
  id: number | null = null;
  firmaUrl = '';
  formulario: AbogadoRequest = this.vacio();

  ngOnInit() { void this.recargar(); }
  ngOnDestroy() { this.limpiarVista(); }

  private vacio(): AbogadoRequest {
    return { idDatosPersonal: null, tarjetaProfesional: '', observaciones: '', activo: true };
  }

  get filtrados() {
    const texto = this.filtro.trim().toLowerCase();
    return this.abogados.filter(a => `${a.nombre} ${a.documento} ${a.tarjetaProfesional ?? ''}`.toLowerCase().includes(texto));
  }

  private async ejecutar(accion: () => Promise<void>) {
    this.ocupado = true;
    this.error = '';
    this.mensaje = '';
    try {
      await accion();
    } catch (e: any) {
      this.error = e?.error?.message || e?.error?.detail || e?.error?.mensaje ||
        (e?.name === 'TimeoutError' ? 'La consulta superó el tiempo de espera.' :
          `No se pudo completar la operación${e?.status ? ' (HTTP ' + e.status + ')' : ''}.`);
    } finally {
      this.ocupado = false;
      this.cdr.markForCheck();
    }
  }

  async recargar() {
    await this.ejecutar(async () => { this.abogados = await firstValueFrom(this.api.listar().pipe(timeout(30000))); });
  }

  nuevo() {
    this.cancelar();
    this.abierto = true;
  }

  editar(a: Abogado) {
    this.cancelar();
    this.abierto = true;
    this.id = a.idAbogado;
    this.seleccionado = a;
    this.formulario = { idDatosPersonal: a.idDatosPersonal, tarjetaProfesional: a.tarjetaProfesional ?? '',
      observaciones: a.observaciones ?? '', activo: a.activo };
  }

  cancelar() {
    this.abierto = false;
    this.id = null;
    this.seleccionado = null;
    this.personas = [];
    this.buscar = '';
    this.formulario = this.vacio();
    this.limpiarVista();
  }

  async buscarPersonas() {
    await this.ejecutar(async () => { this.personas = await firstValueFrom(this.api.personas(this.buscar)); });
  }

  elegir(p: AbogadoPersona) {
    this.seleccionado = p;
    this.formulario.idDatosPersonal = p.idDatosPersonal;
    this.personas = [];
  }

  async guardar() {
    await this.ejecutar(async () => {
      const a = await firstValueFrom(this.api.guardar(this.id, this.formulario));
      this.abogados = await firstValueFrom(this.api.listar().pipe(timeout(30000)));
      this.editar(a);
      this.mensaje = 'Abogado guardado correctamente.';
    });
  }

  async cargar(evento: Event) {
    const input = evento.target as HTMLInputElement;
    const archivo = input.files?.[0];
    if (!archivo || this.id === null) return;
    const id = this.id;
    await this.ejecutar(async () => {
      await firstValueFrom(this.api.cargarFirma(id, archivo));
      this.abogados = await firstValueFrom(this.api.listar().pipe(timeout(30000)));
      this.limpiarVista();
      this.mensaje = 'Firma guardada correctamente.';
    });
    input.value = '';
  }

  async verFirma(id: number) {
    await this.ejecutar(async () => {
      this.limpiarVista();
      this.firmaUrl = URL.createObjectURL(await firstValueFrom(this.api.firma(id)));
    });
  }

  limpiarVista() {
    if (this.firmaUrl) URL.revokeObjectURL(this.firmaUrl);
    this.firmaUrl = '';
  }
}
