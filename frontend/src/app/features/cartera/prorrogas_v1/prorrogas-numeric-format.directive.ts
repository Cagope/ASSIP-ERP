import { Directive, ElementRef, HostListener, Input, Optional, Renderer2 } from '@angular/core';
import { NgControl } from '@angular/forms';
import {
  interpretarNumeroColombiano,
  presentarNumeroColombiano
} from '../../../shared/utils/numero-colombiano';

/**
 * Selector compatible con formularios existentes de Prórrogas V1.
 * Utiliza la misma interpretación y presentación que numericFormat.
 */
@Directive({
  selector: '[prorrogasNumericFormat]',
  standalone: true
})
export class ProrrogasNumericFormatDirective {
  @Input() prorrogasNumericFormatDecimals = 2;

  constructor(
    private readonly element: ElementRef<HTMLInputElement>,
    private readonly renderer: Renderer2,
    @Optional() private readonly ngControl?: NgControl
  ) {}

  @HostListener('focus')
  onFocus(): void {
    setTimeout(() => this.element.nativeElement.select(), 0);
  }

  @HostListener('input', ['$event'])
  onInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    const limpio = input.value.replace(/[^0-9.,-]/g, '');
    if (limpio !== input.value) {
      this.renderer.setProperty(input, 'value', limpio);
    }
    const valor = interpretarNumeroColombiano(limpio);
    if (this.ngControl?.control) {
      this.ngControl.control.setValue(valor, { emitEvent: false });
    }
  }

  @HostListener('blur')
  onBlur(): void {
    const input = this.element.nativeElement;
    const valor = interpretarNumeroColombiano(input.value);
    if (valor === null) return;
    this.renderer.setProperty(
      input,
      'value',
      presentarNumeroColombiano(valor, this.prorrogasNumericFormatDecimals)
    );
  }
}
