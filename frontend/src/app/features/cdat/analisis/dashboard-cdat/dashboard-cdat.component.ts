import { Component, ChangeDetectionStrategy } from '@angular/core';
import { CdatGeneralComponent } from './general/general.component';

import { CdatCostoComponent } from './costo-financiero/costo-financiero.component';
import { CdatVencimientosComponent } from './vencimientos/vencimientos.component';

@Component({
  selector: 'app-dashboard-cdat',
  standalone: true,
  imports: [CdatGeneralComponent, CdatVencimientosComponent, CdatCostoComponent],
  templateUrl: './dashboard-cdat.component.html',
  styleUrls: ['./dashboard-cdat.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class DashboardCdatComponent {
  pestana: 'general' | 'vencimientos' | 'costo' = 'general';

}
