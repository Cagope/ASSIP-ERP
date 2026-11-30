import { Validators } from '@angular/forms';

/** Reglas de longitud utilizadas en los formularios de contacto. */
export const CONTACTO_VALIDATORS = {
  telefonoFijo: Validators.pattern(/^[0-9]{7}$/),
  celular: Validators.pattern(/^[0-9]{10}$/)
} as const;
