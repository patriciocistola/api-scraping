package com.example.scraping.service;

import com.example.scraping.model.Producto;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;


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
        Elements items = doc.select("div.item");  // 👈 este es el cambio clave

        for (Element item : items) {

            Element img = item.select("img").first();

            String imagen = "";

            if (img != null) {

                imagen = img.attr("abs:src");

                if (imagen == null || imagen.isEmpty()) {
                    imagen = img.attr("abs:data-src");
                }

                if (imagen == null || imagen.isEmpty()) {
                    imagen = img.attr("src");
                }

                imagen = imagen.trim();
            }


            String nombre = item.select("h3").text();
            String precio = item.select(".precio").text()
                    .replace("$", "")
                    .replace(".", "")
                    .replace(",", ".")
                    .trim();

            String baseUrl = "https://www.suplementacionlaplata.com";

            if (!imagen.startsWith("http")) {
                imagen = baseUrl + imagen;
            }


            shopifyService.crearProducto(nombre, precio, imagen);


            productos.add(new Producto(
                    UUID.randomUUID().toString(),
                    nombre,
                    precio,
                    imagen
            ));
        }

        return productos;
    }
}
