package com.uade.tpo.demo.service;

import org.springframework.web.client.RestTemplate;

import org.springframework.http.client.SimpleClientHttpRequestFactory;

import org.springframework.http.MediaType;

import org.springframework.http.HttpHeaders;

import org.springframework.http.HttpEntity;

import java.util.Base64;

import java.time.LocalDate;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.uade.tpo.demo.entity.Entrada;
import com.uade.tpo.demo.entity.Funcion;
import com.uade.tpo.demo.entity.ItemOrden;
import com.uade.tpo.demo.entity.Orden;
import com.uade.tpo.demo.entity.dto.NuevaFuncionMail;
import com.uade.tpo.demo.repository.EntradaRepository;
import com.uade.tpo.demo.repository.ItemOrdenRepository;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class MailServiceImpl implements MailService {

    private static final Logger log = LoggerFactory.getLogger(MailServiceImpl.class);

    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final Pattern MARCADOR = Pattern.compile("\\{\\{(\\w+)\\}\\}");

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private EntradaRepository entradaRepository;

    @Autowired
    private ItemOrdenRepository itemOrdenRepository;

    @Value("${spring.mail.username:}")
    private String remitente;

    @Value("${spring.mail.password:}")
    private String claveMail;

    @Value("${app.front.url:http://localhost:5173}")
    private String urlFront;

    @Value("${app.mailjet.url:https://api.mailjet.com/v3.1/send}")
    private String urlMailjet;

    @Value("${app.mailjet.key:}")
    private String mailjetKey;

    @Value("${app.mailjet.secret:}")
    private String mailjetSecret;

    @Value("${app.mail.maximo-diario:150}")
    private int maximoDiario;

    private LocalDate diaContado = LocalDate.now();
    private int enviadosHoy = 0;

    @Override
    public void enviarConfirmacionCompra(Orden orden, String destinatario) {
        if (!hayMailConfigurado() || !hayCupo()) {
            throw new IllegalStateException("El envío de mails no está disponible en este momento. Tus entradas quedaron guardadas en Mis entradas.");
        }

        try {
            List<Entrada> entradas = new ArrayList<>(entradaRepository.findByOrden(orden));
            entradas.sort(Comparator.comparing((Entrada e) -> e.getAsiento().getFila())
                    .thenComparing(e -> e.getAsiento().getNumero()));
            List<ItemOrden> items = itemOrdenRepository.findByOrdenId(orden.getId());

            // Un solo QR por compra: en las terminales del cine se retiran las entradas y los productos de la orden.
            byte[] qr = generarQr("LUMIERE-ORDEN-" + orden.getId());

            despachar(destinatario, "Tus entradas de la compra #" + orden.getId() + " - Lumière Cine",
                    armarHtml(orden, entradas, items), qr);
            log.info("Mail de la orden {} enviado.", orden.getId());
        } catch (Exception e) {
            log.error("No se pudo enviar el mail de la orden {}.", orden.getId(), e);
            throw new IllegalStateException("No pudimos mandar el mail. Revisá la dirección y probá de nuevo.");
        }
    }

    @Override
    @Async
    public void enviarNuevaFuncionFavorita(NuevaFuncionMail datos) {
        if (!hayMailConfigurado() || !hayCupo()) {
            log.info("No se envía el aviso de nueva función: mail sin configurar o sin cupo.");
            return;
        }

        try {
            despachar(datos.email(), "Hay una nueva función de " + datos.pelicula() + " - Lumière Cine",
                    armarHtmlNuevaFuncion(datos), null);
        } catch (Exception e) {
            log.error("No se pudo enviar el aviso de nueva función de {}.", datos.pelicula(), e);
        }
    }

    private boolean usaMailjet() {
        return !mailjetKey.isBlank() && !mailjetSecret.isBlank();
    }

    private boolean hayMailConfigurado() {
        return !remitente.isBlank() && (usaMailjet() || !claveMail.isBlank());
    }

    private synchronized boolean hayCupo() {
        LocalDate hoy = LocalDate.now();
        if (!hoy.equals(diaContado)) {
            diaContado = hoy;
            enviadosHoy = 0;
        }
        if (enviadosHoy >= maximoDiario) {
            return false;
        }
        enviadosHoy++;
        return true;
    }

    private void despachar(String destinatario, String asunto, String html, byte[] qr) throws Exception {
        if (usaMailjet()) {
            despacharPorMailjet(destinatario, asunto, html, qr);
        } else {
            despacharPorSpringMail(destinatario, asunto, html, qr);
        }
    }

    private void despacharPorSpringMail(String destinatario, String asunto, String html, byte[] qr) throws Exception {
        MimeMessage mensaje = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
        helper.setFrom(remitente, "Lumière Cine");
        helper.setTo(destinatario);
        helper.setSubject(asunto);
        helper.setText(html, true);
        helper.addInline("logo", new ClassPathResource("mail/lumiere-logotipo.png"), "image/png");
        if (qr != null) {
            helper.addInline("qr", new ByteArrayResource(qr), "image/png");
        }
        mailSender.send(mensaje);
    }

    // Mismo mail pero por HTTP. Las imagenes van con el mismo cid que usa la plantilla.
    private void despacharPorMailjet(String destinatario, String asunto, String html, byte[] qr) throws IOException {
        List<Map<String, String>> imagenes = new ArrayList<>();
        try (InputStream logo = new ClassPathResource("mail/lumiere-logotipo.png").getInputStream()) {
            imagenes.add(imagenMailjet("logo", logo.readAllBytes()));
        }
        if (qr != null) {
            imagenes.add(imagenMailjet("qr", qr));
        }

        Map<String, Object> mensaje = Map.of(
                "From", Map.of("Email", remitente, "Name", "Lumière Cine"),
                "To", List.of(Map.of("Email", destinatario)),
                "Subject", asunto,
                "HTMLPart", html,
                "InlinedAttachments", imagenes);

        HttpHeaders headers = new HttpHeaders();
        headers.setBasicAuth(mailjetKey, mailjetSecret);
        headers.setContentType(MediaType.APPLICATION_JSON);

        SimpleClientHttpRequestFactory conexion = new SimpleClientHttpRequestFactory();
        conexion.setConnectTimeout(8000);
        conexion.setReadTimeout(12000);
        // Si Mailjet responde un error, RestTemplate tira excepcion.
        new RestTemplate(conexion).postForEntity(urlMailjet,
                new HttpEntity<>(Map.of("Messages", List.of(mensaje)), headers), String.class);
    }

    private Map<String, String> imagenMailjet(String cid, byte[] contenido) {
        return Map.of("ContentType", "image/png", "Filename", cid + ".png", "ContentID", cid,
                "Base64Content", Base64.getEncoder().encodeToString(contenido));
    }

    private String armarHtmlNuevaFuncion(NuevaFuncionMail datos) throws IOException {
        return completar(leerPlantilla("nueva-funcion.html"), Map.of(
                "pelicula", HtmlUtils.htmlEscape(datos.pelicula()),
                "urlFront", urlFront,
                "peliculaId", datos.peliculaId()));
    }

    private byte[] generarQr(String texto) throws WriterException, IOException {
        BitMatrix matriz = new QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, 240, 240);
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(matriz, "PNG", salida);
        return salida.toByteArray();
    }

    private String armarHtml(Orden orden, List<Entrada> entradas, List<ItemOrden> items) throws IOException {
        // subtotal y montoDescuento solo se guardan cuando hubo codigo de descuento
        BigDecimal subtotal = orden.getSubtotal() != null ? orden.getSubtotal() : orden.getTotal();

        return completar(leerPlantilla("confirmacion.html"), Map.of(
                "numeroOrden", orden.getId(),
                "fecha", orden.getFecha().format(FORMATO_FECHA_HORA),
                "entradas", armarSeccionEntradas(entradas),
                "kiosco", armarSeccionKiosco(items),
                "subtotal", moneda(subtotal),
                "descuento", armarDescuento(orden),
                "total", moneda(orden.getTotal())));
    }

    private String armarSeccionEntradas(List<Entrada> entradas) throws IOException {
        if (entradas.isEmpty()) {
            return "";
        }
        String plantilla = leerPlantilla("entrada.html");
        StringBuilder lista = new StringBuilder();
        for (Entrada entrada : entradas) {
            String butaca = String.valueOf((char) (64 + entrada.getAsiento().getFila())) + entrada.getAsiento().getNumero();
            lista.append(completar(plantilla, Map.of(
                    "butaca", butaca,
                    "precio", moneda(entrada.getPrecio()))));
        }

        Funcion funcion = entradas.get(0).getFuncion();
        return completar(leerPlantilla("seccion-entradas.html"), Map.of(
                "pelicula", HtmlUtils.htmlEscape(funcion.getPelicula().getTitulo()),
                "dia", funcion.getHorario().format(FORMATO_FECHA),
                "hora", funcion.getHorario().format(FORMATO_HORA),
                "sala", HtmlUtils.htmlEscape(funcion.getSala().getNombre()),
                "listaEntradas", lista));
    }

    private String armarSeccionKiosco(List<ItemOrden> items) throws IOException {
        if (items.isEmpty()) {
            return "";
        }
        String plantilla = leerPlantilla("producto.html");
        StringBuilder productos = new StringBuilder();
        for (ItemOrden item : items) {
            BigDecimal importe = item.getPrecio_unitario().multiply(BigDecimal.valueOf(item.getCantidad()));
            productos.append(completar(plantilla, Map.of(
                    "cantidad", item.getCantidad(),
                    "nombre", HtmlUtils.htmlEscape(item.getProducto().getNombre()),
                    "importe", moneda(importe))));
        }
        return completar(leerPlantilla("seccion-kiosco.html"), Map.of("productos", productos));
    }

    private String armarDescuento(Orden orden) throws IOException {
        if (orden.getMontoDescuento() == null) {
            return "";
        }
        return completar(leerPlantilla("descuento.html"), Map.of(
                "codigo", HtmlUtils.htmlEscape(orden.getCodigoDescuento()),
                "porcentaje", orden.getPorcentajeDescuento(),
                "monto", moneda(orden.getMontoDescuento())));
    }

    private String leerPlantilla(String nombre) throws IOException {
        try (InputStream entrada = new ClassPathResource("mail/" + nombre).getInputStream()) {
            return new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private String completar(String plantilla, Map<String, ?> datos) {
        return MARCADOR.matcher(plantilla).replaceAll(marcador -> {
            Object valor = Objects.requireNonNull(datos.get(marcador.group(1)), "Marcador sin dato: " + marcador.group());
            return Matcher.quoteReplacement(valor.toString());
        });
    }

    private String moneda(BigDecimal monto) {
        NumberFormat formato = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-AR"));
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);
        return "$ " + formato.format(monto);
    }
}
