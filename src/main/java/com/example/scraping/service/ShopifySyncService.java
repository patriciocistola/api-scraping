package com.example.scraping.service;

import com.example.scraping.model.Producto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;

@Service
public class ShopifySyncService {

    private static final Path STORE_PATH = Path.of("shopify-sync.json");

    private final ScrapingService scrapingService;
    private final ShopifyService shopifyService;
    private final ObjectMapper objectMapper;

    public ShopifySyncService(ScrapingService scrapingService, ShopifyService shopifyService, ObjectMapper objectMapper) {
        this.scrapingService = scrapingService;
        this.shopifyService = shopifyService;
        this.objectMapper = objectMapper;
    }

    public SyncSummary syncIncremental() throws IOException {
        ShopifySyncStore store = ShopifySyncStore.load(STORE_PATH, objectMapper);
        List<Producto> productos = scrapingService.obtenerProductos();

        int created = 0;
        int updated = 0;
        int skipped = 0;

        for (Producto p : productos) {
            try {
                String urlOrigen = p.getUrlOrigen();
                if (urlOrigen == null || urlOrigen.isBlank()) {
                    skipped++;
                    continue;
                }

                // Shopify no acepta variants sin precio; si no hay precio, saltamos el producto
                String precio = p.getPrecio();
                if (precio == null || precio.isBlank()) {
                    System.out.println("⏩ Saltando (sin precio): " + p.getNombre());
                    skipped++;
                    continue;
                }

                String hash = hashProducto(p);
                ShopifySyncStore.SyncRecord record = store.byUrlOrigen.get(urlOrigen);

                if (record == null) {
                    System.out.println("🆕 Creando producto: " + p.getNombre());
                    long productId = shopifyService.crearProductoConImagenAdjunta(p.getNombre(), precio, p.getImagen());
                    if (productId > 0) {
                        ShopifySyncStore.SyncRecord nuevo = new ShopifySyncStore.SyncRecord();
                        nuevo.shopifyProductId = productId;
                        nuevo.lastHash = hash;
                        nuevo.lastSyncedAt = Instant.now();
                        store.byUrlOrigen.put(urlOrigen, nuevo);
                        created++;
                    } else {
                        System.err.println("❌ Falló la creación en Shopify: " + p.getNombre());
                        skipped++;
                    }
                    continue;
                }

                if (record.lastHash != null && record.lastHash.equals(hash)) {
                    skipped++;
                    continue;
                }

                System.out.println("🔄 Actualizando producto: " + p.getNombre());
                shopifyService.actualizarProductoYPrecio(record.shopifyProductId, p.getNombre(), precio);
                shopifyService.reemplazarImagenProducto(record.shopifyProductId, p.getImagen());

                record.lastHash = hash;
                record.lastSyncedAt = Instant.now();
                updated++;
            } catch (Exception e) {
                System.err.println("❌ Error procesando producto " + p.getNombre() + ": " + e.getMessage());
                skipped++;
            }
        }

        store.save(STORE_PATH, objectMapper);
        return new SyncSummary(created, updated, skipped, productos.size());
    }

    private static String hashProducto(Producto p) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String payload = (p.getNombre() == null ? "" : p.getNombre()) + "|" +
                    (p.getPrecio() == null ? "" : p.getPrecio()) + "|" +
                    (p.getImagen() == null ? "" : p.getImagen()) + "|" +
                    (p.getUrlOrigen() == null ? "" : p.getUrlOrigen());
            byte[] bytes = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            return toHex(bytes);
        } catch (Exception e) {
            throw new RuntimeException("No se pudo calcular el hash del producto", e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }

    public static class SyncSummary {
        public int created;
        public int updated;
        public int skipped;
        public int scraped;

        public SyncSummary(int created, int updated, int skipped, int scraped) {
            this.created = created;
            this.updated = updated;
            this.skipped = skipped;
            this.scraped = scraped;
        }
    }
}

