package co.assip.erp.depositos.analisis.dashboard_depositos.general.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class DashboardDepositosRequestDTO {

    private LocalDate fechaCorte;

}