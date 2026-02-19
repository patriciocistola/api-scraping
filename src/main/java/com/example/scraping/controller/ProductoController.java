package com.example.scraping.controller;

import com.example.scraping.model.Producto;
import com.example.scraping.service.ScrapingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
public class ProductoController {

    private final ScrapingService scrapingService;

    public ProductoController(ScrapingService scrapingService) {
        this.scrapingService = scrapingService;
    }

    @GetMapping("/api/productos")
    public Map<String, Object> listar() throws IOException {

        List<Producto> productos = scrapingService.obtenerProductos();

        Map<String, Object> response = new HashMap<>();
        response.put("productos", productos);

        return response;
    }
}
