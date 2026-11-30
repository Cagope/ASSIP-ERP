import { Routes } from '@angular/router';
import { permisoGuard } from '../../../../core/auth/permiso.guard';
export const CARTERA_INTERESES_CAUSADOS_INFORME_ROUTES: Routes = [{path:'',canActivate:[permisoGuard],data:{permiso:'CARTERA_INFORMES_GENERALES_VIEW'},loadComponent:()=>import('./cartera-intereses-causados-informe.component').then(m=>m.CarteraInteresesCausadosInformeComponent)}];
