package com.shoppingcart.notification.util;

import com.shoppingcart.notification.campaign.dto.CampaignRequestDto;
import com.shoppingcart.notification.invoice.dto.InvoiceShoppingCartDto;
import com.shoppingcart.notification.product.dto.ProductDto;
import com.shoppingcart.notification.user.dto.UserDto;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import org.springframework.web.util.HtmlUtils;

public final class EmailUtil {
    private EmailUtil() {}

    public record Offer(String name, BigDecimal base, BigDecimal price) {}

    private static String text(Object value) {
        return HtmlUtils.htmlEscape(Objects.toString(value, ""), "UTF-8");
    }

    private static String amount(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String page(String heading, String body) {
        return """
                <!doctype html><html lang="es"><body style="font:16px/1.5 Arial,sans-serif;color:#142c42">
                <main style="max-width:640px;margin:auto;padding:24px">
                <h1 style="font-size:24px">%s</h1>%s</main></body></html>
                """.formatted(text(heading), body);
    }

    public static String buildCampaignEmail(CampaignRequestDto campaign, List<Offer> products) {
        var html = new StringBuilder("<p>").append(text(campaign.getDescription())).append("</p>");
        if (!products.isEmpty()) {
            html.append("<table cellpadding=\"6\"><tr><th>Producto</th><th>Antes</th><th>Tu precio</th></tr>");
            for (Offer p : products) {
                html.append("<tr><td>").append(text(p.name())).append("</td><td>").append(amount(p.base()))
                        .append("</td><td>").append(amount(p.price())).append("</td></tr>");
            }
            html.append("</table>");
        }
        html.append("<p>Duración en días: ").append(campaign.getDaysDuration()).append("</p>");
        return page(campaign.getName(), html.toString());
    }

    public static String buildLowStockNotificationEmail(ProductDto product) {
        return page("Quedan pocas unidades", "<p>" + text(product.getName()) + "</p><p>Unidades disponibles: "
                + text(product.getQuantity()) + "</p>");
    }

    public static String buildPasswordChangeEmail(UserDto user) {
        return page("Tu contraseña ha cambiado", "<p>Hola, " + text(user.getName())
                + ".</p><p>Si no has realizado el cambio, contacta con soporte.</p>");
    }

    public static String buildPasswordResetEmail(UserDto user, String url) {
        return page("Recupera el acceso", "<p>Hola, " + text(user.getName())
                + ".</p><p><a href=\"" + text(url) + "\">Restablecer mi contraseña</a></p>"
                + "<p>Si no has pedido este cambio, puedes ignorar el mensaje.</p>");
    }

    public static String buildHtmlInvoice(InvoiceShoppingCartDto invoice) {
        StringBuilder html = new StringBuilder("<p>").append(text(invoice.getBusinessName())).append(" · ")
                .append(invoice.getDatetime().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm XXX")))
                .append("</p><table cellpadding=\"6\"><tr><th>Producto</th><th>Cantidad</th><th>Precio</th><th>Subtotal</th></tr>");
        for (var item : invoice.getProducts()) {
            html.append("<tr><td>").append(text(item.getName())).append("</td><td>").append(item.getQuantity())
                    .append("</td><td>").append(amount(item.getPrice())).append("</td><td>")
                    .append(amount(item.getSubtotal())).append("</td></tr>");
        }
        html.append("</table><p>Subtotal: ").append(amount(invoice.getSubtotal())).append("<br>")
                .append(text(invoice.getTaxDescription())).append(": ").append(amount(invoice.getTotalTax()))
                .append("</p><p><strong>Total: ").append(amount(invoice.getTotal())).append("</strong></p>");
        return page("Factura " + invoice.getId(), html.toString());
    }
}
