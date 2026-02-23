package com.example.scraping.controller;

import com.example.scraping.model.Producto;
import com.example.scraping.service.ScrapingService;
import com.example.scraping.service.ShopifyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@CrossOrigin(origins = {
        "https://vibra-9191.myshopify.com"
})
public class ProductoController {

    @Autowired
    ShopifyService shopifyService;

    private final ScrapingService scrapingService;

    public ProductoController(ScrapingService scrapingService) {
        this.scrapingService = scrapingService;
    }

    @PostMapping("/sync-shopify")
    public String sincronizar() throws IOException {

        List<Producto> productos = scrapingService.obtenerProductos();

        for (Producto p : productos) {
            shopifyService.crearProducto(p.getNombre(), p.getPrecio(), p.getImagen());
        }

        return "Productos sincronizados";
    }


    @GetMapping("/api/productos")
    public Map<String, Object> listar() throws IOException {

        List<Producto> productos = scrapingService.obtenerProductos();

        Map<String, Object> response = new HashMap<>();
        response.put("productos", productos);

        return response;
    }
}
