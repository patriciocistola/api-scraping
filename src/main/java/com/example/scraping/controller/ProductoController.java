package com.example.scraping.controller;

import com.example.scraping.model.Producto;
import com.example.scraping.service.ScrapingService;
import com.example.scraping.service.ShopifyService;
import com.example.scraping.service.ShopifySyncService;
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

    private final ShopifySyncService shopifySyncService;
    private final ScrapingService scrapingService;

    public ProductoController(ScrapingService scrapingService, ShopifySyncService shopifySyncService) {
        this.scrapingService = scrapingService;
        this.shopifySyncService = shopifySyncService;
    }

    @PostMapping("/sync-shopify")
    public ShopifySyncService.SyncSummary sincronizar() throws IOException {
        return shopifySyncService.syncIncremental();
    }


    @GetMapping("/api/productos")
    public Map<String, Object> listar() throws IOException {

        List<Producto> productos = scrapingService.obtenerProductos();

        Map<String, Object> response = new HashMap<>();
        response.put("productos", productos);

        return response;
    }
}
