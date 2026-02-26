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

        Document doc = null;
        int retries = 3;
        while (retries > 0) {
            try {
                doc = Jsoup.connect(URL)
                        .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                        .timeout(30000) // Aumentado a 30 segundos
                        .get();
                break;
            } catch (IOException e) {
                retries--;
                if (retries == 0) throw e;
                try { Thread.sleep(2000); } catch (InterruptedException ignored) {}
            }
        }

        // Selector real según estructura del sitio
        Elements items = doc.select("div.js-item-container");

        for (Element item : items) {

            Element link = item.select("a[href]").first();
            String urlOrigen = "";
            if (link != null) {
                urlOrigen = link.attr("abs:href").trim();
            }

            // Volver a obtener la imagen de alta calidad desde el detalle
            String imagen = "";
            if (!urlOrigen.isEmpty()) {
                try {
                    // Pequeña pausa para no saturar el servidor y evitar timeouts
                    Thread.sleep(500);
                    
                    Document detalle = Jsoup.connect(urlOrigen)
                            .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                            .timeout(10000)
                            .get();

                    Element imgDetalle = detalle.select("meta[property=og:image]").first();
                    if (imgDetalle != null) {
                        imagen = imgDetalle.attr("abs:content");
                    }
                } catch (Exception e) {
                    System.err.println("⚠️ Error obteniendo imagen de detalle para: " + urlOrigen);
                }
            }

            // Fallback: si el detalle no tiene og:image, intentar con la del listado
            if (imagen.isEmpty()) {
                Element imgElement = item.select("img.js-item-image, img.product-image, img").first();
                if (imgElement != null) {
                    imagen = imgElement.hasAttr("data-src") ? imgElement.attr("abs:data-src") : imgElement.attr("abs:src");
                }
            }

            // Limpieza final de la URL de la imagen
            if (imagen.startsWith("//")) {
                imagen = "https:" + imagen;
            } else if (imagen.startsWith("/") && !imagen.isEmpty()) {
                imagen = "https://www.suplementacionlaplata.com" + imagen;
            } else if (imagen.startsWith("http://")) {
                imagen = imagen.replace("http://", "https://");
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
                // Regex más flexible: busca $ seguido de números, puntos y opcionalmente coma y centavos
                Matcher matcher = Pattern.compile("\\$\\s*([0-9\\.\\,]+)").matcher(textoItem);
                if (matcher.find()) {
                    precioTexto = matcher.group(1);
                }
            }

            // Normalizar precio a formato numérico simple (ej: 17600.00)
            String precio = "";
            if (!precioTexto.isEmpty()) {
                // Eliminar todo lo que no sea número o coma/punto decimal
                String limpio = precioTexto.replaceAll("[^0-9\\,\\.]", "");
                
                // Si hay puntos y comas, asumimos que el último es el decimal
                if (limpio.contains(",") && limpio.contains(".")) {
                    if (limpio.lastIndexOf(",") > limpio.lastIndexOf(".")) {
                        limpio = limpio.replace(".", "").replace(",", ".");
                    } else {
                        limpio = limpio.replace(",", "");
                    }
                } else if (limpio.contains(",")) {
                    // Si solo hay coma, podría ser decimal o separador de miles. 
                    // En AR suele ser decimal si tiene 2 dígitos después.
                    if (limpio.length() - limpio.lastIndexOf(",") == 3) {
                        limpio = limpio.replace(".", "").replace(",", ".");
                    } else {
                        limpio = limpio.replace(",", "");
                    }
                } else if (limpio.contains(".")) {
                    // Si solo hay punto, y tiene 3 dígitos después, es miles.
                    if (limpio.length() - limpio.lastIndexOf(".") == 4) {
                        limpio = limpio.replace(".", "");
                    }
                }
                precio = limpio;
            }

            if (nombre.isEmpty()) {
                System.out.println("⚠️ Saltando producto por nombre vacío. URL: " + urlOrigen);
                continue;
            }
            
            if (precio.isEmpty()) {
                System.out.println("⚠️ Saltando producto por precio vacío: " + nombre);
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
