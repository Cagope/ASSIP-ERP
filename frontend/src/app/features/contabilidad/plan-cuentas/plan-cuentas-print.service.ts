import { Injectable } from '@angular/core';
import { PlanCuenta } from './plan-cuentas.api';

@Injectable({ providedIn: 'root' })
export class PlanCuentasPrintService {

  imprimir(cuentas: PlanCuenta[]): boolean {

    if (!cuentas || cuentas.length === 0) {
      alert('No hay información para imprimir.');
      return false;
    }

    const win = window.open('', '_blank', 'width=1200,height=800');
    if (!win) return false;

    win.document.open();
    win.document.write(this.buildHTML(cuentas));
    win.document.close();

    win.onload = () => win.print();
    return true;
  }

  // ============================================================
  // 🖨 Construcción del HTML del informe
  // ============================================================
  private buildHTML(cuentas: PlanCuenta[]): string {

    const filasHTML = cuentas
      .map(c => `
        <tr>
          <td>${c.idAgencia ?? ''}</td>
          <td>${c.codigoCuenta ?? ''}</td>
          <td>${c.nombre ?? ''}</td>
          <td>${c.naturaleza ?? ''}</td>
          <td class="right">${c.nivel ?? ''}</td>
          <td>${c.operable ? 'SI' : 'NO'}</td>
        </tr>
      `).join('');

    return `
      <html>
      <head>
        <meta charset="utf-8">
        <title>Plan de Cuentas</title>

        <style>

          @page { size: letter portrait; margin: 10mm 12mm; }

          body {
            font-family: Arial, sans-serif;
            font-size: 11px;
            margin: 0;
            color: #222;
          }

          /* Encabezado */
          .enc {
            display: flex;
            align-items: center;
            margin-bottom: 10px;
          }

          .enc img {
            height: 45px;
            margin-right: 12px;
          }

          .titulo {
            font-size: 18px;
            font-weight: bold;
            margin: 0;
            line-height: 1.2;
          }

          h2 {
            font-size: 14px;
            margin: 10px 0 5px;
            padding-bottom: 3px;
            border-bottom: 1px solid #777;
          }

          table {
            width: 100%;
            border-collapse: collapse;
            margin-top: 6px;
          }

          th {
            background: #f0f0f0;
            border-bottom: 1px solid #555;
            padding: 5px;
            text-align: left;
            font-size: 11px;
            text-transform: lowercase;
          }

          td {
            padding: 4px 5px;
            border-bottom: 0.5px solid #ddd;
            text-transform: uppercase;
            font-size: 11px;
          }

          .right {
            text-align: right;
          }

        </style>

      </head>
      <body>

        <div class="enc">
          <img src="${window.location.origin}/assets/LOGO_EMPRESA.png">
          <div class="titulo">Plan de Cuentas – Listado General</div>
        </div>

        <h2>Cuentas Contables</h2>

        <table>
          <thead>
            <tr>
              <th>agencia</th>
              <th>código</th>
              <th>nombre</th>
              <th>naturaleza</th>
              <th style="text-align:right;">nivel</th>
              <th>operable</th>
            </tr>
          </thead>

          <tbody>
            ${filasHTML}
          </tbody>
        </table>

      </body>
      </html>
    `;
  }

}
