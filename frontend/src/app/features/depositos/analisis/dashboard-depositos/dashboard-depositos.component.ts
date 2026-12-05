import { Component, ChangeDetectionStrategy } from '@angular/core';

import { GeneralComponent } from './general/general.component';
import { BaseSocialComponent } from './base-social/base-social.component';

import { EstabilidadComponent } from './estabilidad/estabilidad.component';

import { CostoFinancieroComponent } from './costo-financiero/costo-financiero.component';

@Component({
  selector: 'app-dashboard-depositos',
  standalone: true,
  imports: [
    GeneralComponent,
    BaseSocialComponent,
    EstabilidadComponent,
    CostoFinancieroComponent
  ],
  templateUrl: './dashboard-depositos.component.html',
  styleUrls: ['./dashboard-depositos.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class DashboardDepositosComponent {

  // Mantiene General montado al cambiar de pestaña.
  pestana: 'general' | 'base-social' | 'estabilidad' | 'costo-financiero' = 'general';

}
