// Reportes: Excel con Apache POI y CSV con Apache Commons CSV.
package pe.lachacrita.service.impl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.lachacrita.dao.OrderDao;
import pe.lachacrita.dao.ProductDao;
import pe.lachacrita.dao.ReviewDao;
import pe.lachacrita.model.Farm;
import pe.lachacrita.model.Order;
import pe.lachacrita.model.OrderStatus;
import pe.lachacrita.model.Product;
import pe.lachacrita.service.ReportService;
import pe.lachacrita.support.Phones;

/**
 * Reportes en Excel con Apache POI (el libro se arma en memoria y se devuelve como bytes)
 * y exportación CSV con Apache Commons CSV.
 */
@Service
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportServiceImpl.class);
    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(LIMA);
    private static final Map<OrderStatus, String> STATUS = Map.of(
            OrderStatus.PENDING, "Esperando confirmación", OrderStatus.CONFIRMED, "Confirmado",
            OrderStatus.READY, "Listo", OrderStatus.DELIVERED, "Entregado", OrderStatus.CANCELLED, "Cancelado");

    private final OrderDao orders;
    private final ReviewDao reviews;
    private final ProductDao products;

    public ReportServiceImpl(OrderDao orders, ReviewDao reviews, ProductDao products) {
        this.orders = orders;
        this.reviews = reviews;
        this.products = products;
    }

    @Override
    public byte[] generalReport() {
        try (XSSFWorkbook book = new XSSFWorkbook()) {
            Styles st = new Styles(book);
            table(book, st, "Ventas por agricultor", List.of("Chacra", "Distrito", "Pedidos entregados", "Ventas (S/)"),
                    orders.salesByFarm(), new boolean[] {false, false, false, true});
            table(book, st, "Productos más pedidos", List.of("Producto", "Pedidos", "Cantidad", "Ventas (S/)"),
                    orders.topProducts(null), new boolean[] {false, false, false, true});
            table(book, st, "Calificación promedio", List.of("Chacra", "Promedio (1 a 5)", "Reseñas"),
                    reviews.ratingsByFarm(Instant.now()), new boolean[] {false, false, false});
            List<Object[]> byStatus = orders.totalsByStatus().stream()
                    .map(r -> new Object[] {STATUS.get((OrderStatus) r[0]), r[1], r[2]}).toList();
            table(book, st, "Pedidos por estado", List.of("Estado", "Pedidos", "Monto (S/)"), byStatus,
                    new boolean[] {false, false, true});
            log.info("Reporte general generado");
            return bytes(book);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el reporte", e);
        }
    }

    @Override
    public byte[] farmReport(Farm farm) {
        try (XSSFWorkbook book = new XSSFWorkbook()) {
            Styles st = new Styles(book);
            List<Object[]> rows = orders.findByFarmIdOrderByIdDesc(farm.getId()).stream()
                    .map(o -> new Object[] {o.getId(), DATE.format(o.getCreatedAt()),
                            Phones.shortName(o.getBuyer().getFullName()), STATUS.get(o.getStatus()),
                            o.getDeliveryType().json(), o.getTotal()})
                    .toList();
            table(book, st, "Pedidos", List.of("Pedido", "Fecha", "Comprador", "Estado", "Entrega", "Total (S/)"),
                    rows, new boolean[] {false, false, false, false, false, true});
            table(book, st, "Productos más pedidos", List.of("Producto", "Pedidos", "Cantidad", "Ventas (S/)"),
                    orders.topProducts(farm.getId()), new boolean[] {false, false, false, true});
            List<Object[]> stock = products.findByFarmIdOrderByActiveDescIdDesc(farm.getId()).stream()
                    .map(p -> new Object[] {p.getName(), p.getPrice(), p.getUnit().json(), p.getStock(), state(p)})
                    .toList();
            table(book, st, "Inventario", List.of("Producto", "Precio (S/)", "Unidad", "Stock", "Estado"), stock,
                    new boolean[] {false, true, false, false, false});
            log.info("Reporte de la chacra {} generado", farm.getSlug());
            return bytes(book);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el reporte", e);
        }
    }

    @Override
    public byte[] farmOrdersCsv(Farm farm) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("pedido", "fecha", "comprador", "estado", "entrega", "subtotal", "envio", "total")
                .get();
        try (CSVPrinter csv = new CSVPrinter(new OutputStreamWriter(out, StandardCharsets.UTF_8), format)) {
            for (Order o : orders.findByFarmIdOrderByIdDesc(farm.getId())) {
                csv.printRecord(o.getId(), DATE.format(o.getCreatedAt()), Phones.shortName(o.getBuyer().getFullName()),
                        STATUS.get(o.getStatus()), o.getDeliveryType().json(), o.getSubtotal(), o.getDeliveryFee(),
                        o.getTotal());
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el CSV", e);
        }
        return out.toByteArray();
    }

    private static String state(Product p) {
        if (p.isHidden()) {
            return "Oculto por moderación";
        }
        return p.isActive() ? "A la venta" : "Pausado";
    }

    /** Una hoja con encabezado verde, montos con formato de soles y columnas ajustadas al contenido. */
    private static void table(XSSFWorkbook book, Styles st, String name, List<String> header, List<Object[]> rows,
                              boolean[] money) {
        Sheet sheet = book.createSheet(name);
        Row head = sheet.createRow(0);
        for (int c = 0; c < header.size(); c++) {
            Cell cell = head.createCell(c);
            cell.setCellValue(header.get(c));
            cell.setCellStyle(st.header);
        }
        int r = 1;
        for (Object[] values : rows) {
            Row row = sheet.createRow(r++);
            for (int c = 0; c < header.size(); c++) {
                Cell cell = row.createCell(c);
                Object v = values[c];
                if (v instanceof Number n) {
                    cell.setCellValue(n instanceof BigDecimal b ? b.doubleValue() : n.doubleValue());
                    cell.setCellStyle(money[c] ? st.money : st.number);
                } else {
                    cell.setCellValue(v == null ? "" : v.toString());
                }
            }
        }
        if (rows.isEmpty()) {
            sheet.createRow(1).createCell(0).setCellValue("Todavía no hay datos");
        }
        sheet.createFreezePane(0, 1);
        for (int c = 0; c < header.size(); c++) {
            sheet.autoSizeColumn(c);
            sheet.setColumnWidth(c, Math.min(sheet.getColumnWidth(c) + 768, 60 * 256));
        }
    }

    private static byte[] bytes(XSSFWorkbook book) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        book.write(out);
        return out.toByteArray();
    }

    /** Estilos del libro (se crean una sola vez por libro). */
    private static final class Styles {
        final CellStyle header;
        final CellStyle money;
        final CellStyle number;

        Styles(XSSFWorkbook book) {
            Font bold = book.createFont();
            bold.setBold(true);
            bold.setColor(IndexedColors.WHITE.getIndex());
            header = book.createCellStyle();
            header.setFont(bold);
            header.setFillForegroundColor(IndexedColors.GREEN.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            header.setBorderBottom(BorderStyle.THIN);
            money = book.createCellStyle();
            money.setDataFormat(book.createDataFormat().getFormat("\"S/\" #,##0.00"));
            number = book.createCellStyle();
            number.setDataFormat(book.createDataFormat().getFormat("#,##0.##"));
        }
    }
}
