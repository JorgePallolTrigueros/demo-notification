package com.shoppingcart.notification.invoice.generator;

import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.UnitValue;
import com.shoppingcart.notification.invoice.dto.GeneratedFileDto;
import com.shoppingcart.notification.invoice.dto.InvoiceShoppingCartDto;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class InvoicePdfGenerator implements InvoiceGenerator {

    @Override
    public GeneratedFileDto generate(InvoiceShoppingCartDto invoice) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (Document document = new Document(new PdfDocument(new PdfWriter(bytes)))) {
            var bold = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            document.add(new Paragraph("Factura " + invoice.getId()).setFont(bold).setFontSize(20));
            document.add(new Paragraph(Objects.toString(invoice.getBusinessName(), "") + " "
                    + Objects.toString(invoice.getBusinessId(), "")));
            document.add(new Paragraph(invoice.getDatetime().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm XXX"))));
            Table table = new Table(UnitValue.createPercentArray(new float[]{1, 4, 2, 2, 2, 2}))
                    .useAllAvailableWidth().setFontSize(10);
            for (String column : new String[]{"ID", "Nombre", "Cantidad", "Precio", "Subtotal", "Categoría"}) {
                table.addHeaderCell(column);
            }
            for (var item : invoice.getProducts()) {
                table.addCell(Objects.toString(item.getId(), ""));
                table.addCell(item.getName());
                table.addCell(item.getQuantity().toPlainString());
                table.addCell(item.getPrice().toPlainString());
                table.addCell(item.getSubtotal().toPlainString());
                table.addCell(Objects.toString(item.getCategory(), ""));
            }
            document.add(table);
            document.add(new Paragraph("Subtotal: " + invoice.getSubtotal()));
            document.add(new Paragraph(Objects.toString(invoice.getTaxDescription(), "Impuestos") + ": " + invoice.getTotalTax()));
            document.add(new Paragraph("Total: " + invoice.getTotal()).setFont(bold));
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo preparar el PDF.");
        }
        String id = invoice.getId().replaceAll("[^A-Za-z0-9_-]", "_");
        return GeneratedFileDto.builder().name("FACTURA_" + id + ".pdf")
                .type("PDF").createdAt(new Date()).file(new ByteArrayInputStream(bytes.toByteArray())).build();
    }
}
