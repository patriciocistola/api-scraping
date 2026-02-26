package com.example.scraping.service;

import com.example.scraping.model.Producto;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


@Service
public class ScrapingService {

@Autowired
ShopifyService shopifyService;

    private static final String URL =
            "https://www.suplementacionlaplata.com/productos1/";

    public List<Producto> obtenerProductos() throws IOException {

        List<Producto> productos = new ArrayList<>();

        Document doc = Jsoup.connect(URL)
                .userAgent("Mozilla/5.0")
                .timeout(10000)
                .get();

        // Selector real según estructura del sitio
        Elements items = doc.select("div.js-item-container");  // 👈 este es el cambio clave

        for (Element item : items) {

            Element link = item.select("a[href]").first();
            String urlOrigen = "";
            if (link != null) {
                urlOrigen = link.attr("abs:href").trim();
            }

            //Element img = item.select("img").first();

            String imagen = "";

            if (!urlOrigen.isEmpty()) {

                try {

                    Document detalle = Jsoup.connect(urlOrigen)
                            .userAgent("Mozilla/5.0")
                            .timeout(10000)
                            .get();

                    Element imgDetalle = detalle.select("meta[property=og:image]").first();

                    if (imgDetalle != null) {
                        imagen = imgDetalle.attr("content");
                    }

                } catch (Exception e) {
                    System.out.println("Error cargando imagen detalle: " + urlOrigen);
                }
            }

            // Texto completo del item, usado como fallback para nombre y precio
            String textoItem = item.text();

            // Nombre: probar varios selectores típicos del card de producto
            String nombre = item.select("h3, .titulo, .product-name, .item-title").text().trim();

            // Fallback: si sigue vacío, buscar enlaces que suelen contener el título
            if (nombre.isEmpty()) {
                Element linkTitulo = item.select("a[title], a.js-item-name, a.product-item__name").first();
                if (linkTitulo != null) {
                    String candidato = linkTitulo.text().trim();
                    if (candidato.isEmpty()) {
                        candidato = linkTitulo.attr("title").trim();
                    }
                    if (candidato.isEmpty()) {
                        candidato = linkTitulo.attr("aria-label").trim();
                    }
                    nombre = candidato;
                }
            }

            // Fallback adicional: derivar el nombre desde el texto completo del item.
            // En el sitio el nombre aparece luego de la palabra "¡Listo!",
            // y antes del descuento / precio.
            if (nombre.isEmpty() && textoItem != null && !textoItem.isBlank()) {

                String limpio = textoItem;

                // Quedarnos solo con lo que está después de "¡Listo!"
                int idxListo = limpio.indexOf("¡Listo!");
                if (idxListo >= 0) {
                    limpio = limpio.substring(idxListo + "¡Listo!".length()).trim();
                }

                // Eliminar textos que no forman parte del nombre
                limpio = limpio
                        .replaceAll("(?i)sin stock", "")
                        .replaceAll("(?i)gratis", "")
                        .replaceAll("(?i)comprar", "")
                        .trim();

                int idxDolar = limpio.indexOf("$");
                if (idxDolar > 0) {
                    limpio = limpio.substring(0, idxDolar).trim();
                }

                // Caso típico: "<NOMBRE> -20% OFF"
                Matcher mNombre = Pattern.compile("^(.+?)\\s*-\\d+%\\s*OFF").matcher(limpio);
                if (mNombre.find()) {
                    nombre = mNombre.group(1).trim();
                } else {
                    nombre = limpio;
                }
            }

            // Último fallback: muchas veces el título está en el alt de la imagen
            //if (nombre.isEmpty() && img != null) {
            //    nombre = img.attr("alt").trim();
            //}

            // Precio en texto bruto
            String precioTexto = item.select(".precio, .price, .js-price-display, [itemprop=price]").text().trim();

            // Fallback: si no se encontró con los selectores anteriores, buscar un monto con $
            if (precioTexto.isEmpty()) {
                Matcher matcher = Pattern.compile("\\$\\s*[0-9\\.]+,[0-9]{2}").matcher(textoItem);
                if (matcher.find()) {
                    precioTexto = matcher.group();
                }
            }

            // Normalizar precio a formato numérico simple (ej: 17600.00)
            String precio = "";
            if (!precioTexto.isEmpty()) {
                precio = precioTexto
                        .replace("$", "")
                        .replace(".", "")
                        .replace(",", ".")
                        .trim();
            }

            String baseUrl = "https://www.suplementacionlaplata.com";

            // Solo completar la URL si realmente hay una ruta relativa
            if (!imagen.isEmpty() && imagen.startsWith("/")) {
                imagen = baseUrl + imagen;
            }


            //shopifyService.crearProducto(nombre, precio, imagen);


            String id;
            if (urlOrigen != null && !urlOrigen.isBlank()) {
                id = UUID.nameUUIDFromBytes(urlOrigen.getBytes(StandardCharsets.UTF_8)).toString();
            } else {
                id = UUID.randomUUID().toString();
            }

            productos.add(new Producto(
                    id,
                    nombre,
                    precio,
                    imagen,
                    urlOrigen
            ));
        }

        return productos;
    }
}
