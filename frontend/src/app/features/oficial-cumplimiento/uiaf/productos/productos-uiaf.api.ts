import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../../environments/environment';
import { ProductoUiaf, ProductosUiafFiltros } from './productos-uiaf.models';

@Injectable({ providedIn: 'root' })
export class ProductosUiafApi {
  private readonly url = `${environment.apiUrl}/oficial-cumplimiento/uiaf/productos`;

  constructor(private readonly http: HttpClient) {}

  consultar(filtros: ProductosUiafFiltros): Observable<ProductoUiaf[]> {
    return this.http.post<ProductoUiaf[]>(`${this.url}/consultar`, filtros);
  }

  exportarProductos(filtros: ProductosUiafFiltros): Observable<Blob> {
    return this.http.post(`${this.url}/excel`, filtros, { responseType: 'blob' });
  }

  exportarTitulares(filtros: ProductosUiafFiltros): Observable<Blob> {
    return this.http.post(`${this.url}/titulares/excel`, filtros, { responseType: 'blob' });
  }
}
