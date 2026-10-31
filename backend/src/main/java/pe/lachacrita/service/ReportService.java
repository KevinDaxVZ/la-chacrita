package pe.lachacrita.service;

import pe.lachacrita.model.Farm;

/** Reportes descargables (Apache POI para Excel, Apache Commons CSV para CSV). */
public interface ReportService {

    /** Los 4 reportes clave del APF2: ventas por agricultor, productos más pedidos, calificación y estados. */
    byte[] generalReport();

    byte[] farmReport(Farm farm);

    byte[] farmOrdersCsv(Farm farm);
}
