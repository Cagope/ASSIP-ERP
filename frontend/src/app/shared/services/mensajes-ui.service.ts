import { Injectable } from '@angular/core';

/**
 * Punto central para mensajes y confirmaciones del frontend.
 * Conserva el comportamiento síncrono actual de alert/confirm.
 * No modifica los textos ni las decisiones de cada proceso.
 */
@Injectable({ providedIn: 'root' })
export class MensajesUiService {
  informar(mensaje: string): void {
    window.alert(mensaje);
  }

  confirmar(mensaje: string): boolean {
    return window.confirm(mensaje);
  }
}
