package com.example.scraping.service;

import com.example.scraping.model.Producto;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ScrapingService {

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

            String nombre = item.select("h3").text();
            String precio = item.select(".precio").text();
            String imagen = item.select("img").attr("abs:src");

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
