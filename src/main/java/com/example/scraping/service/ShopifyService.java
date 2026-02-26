package com.example.scraping.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ShopifyService {

    private final RestTemplate restTemplate = new RestTemplate();
    private final RestTemplate imageClient = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private final String shopUrl = "https://vibra-9191.myshopify.com";
    private final String accessToken = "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";

    public long crearProductoConImagenAdjunta(String nombre, String precio, String imagenUrl) {

        String url = shopUrl + "/admin/api/2024-01/products.json";

        HttpHeaders headers = shopifyHeaders();

        Map<String, Object> variant = new HashMap<>();
        variant.put("price", precio);

        Map<String, Object> product = new HashMap<>();
        product.put("title", nombre);
        product.put("status", "active"); // 👈 Asegura que el producto esté activo y visible
        product.put("variants", List.of(variant));

        // Subimos la imagen a Shopify (attachment) para evitar links rotos/hotlinking
        if (imagenUrl != null && !imagenUrl.isBlank()) {
            String attachment = downloadAsBase64(imagenUrl.trim());
            if (attachment != null && !attachment.isBlank()) {
                Map<String, Object> image = new HashMap<>();
                image.put("attachment", attachment);
                product.put("images", List.of(image));
            }
        }

        Map<String, Object> body = new HashMap<>();
        body.put("product", product);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
            long newId = extractProductId(response.getBody());
            System.out.println("✅ Producto creado en Shopify con ID: " + newId);
            return newId;
        } catch (Exception e) {
            System.err.println("❌ Error al crear producto en Shopify: " + e.getMessage());
            return 0;
        }
    }

    public void actualizarProductoYPrecio(long productId, String nombre, String precio) {
        // 1) actualizar título y estado
        String urlProduct = shopUrl + "/admin/api/2024-01/products/" + productId + ".json";
        HttpHeaders headers = shopifyHeaders();

        Map<String, Object> product = new HashMap<>();
        product.put("id", productId);
        product.put("title", nombre);
        product.put("status", "active"); // 👈 Aseguramos que se active si estaba en draft

        Map<String, Object> body = new HashMap<>();
        body.put("product", product);

        restTemplate.exchange(urlProduct, HttpMethod.PUT, new HttpEntity<>(body, headers), String.class);

        // 2) actualizar precio del primer variant
        long variantId = fetchFirstVariantId(productId);
        if (variantId > 0) {
            String urlVariant = shopUrl + "/admin/api/2024-01/variants/" + variantId + ".json";
            Map<String, Object> variant = new HashMap<>();
            variant.put("id", variantId);
            variant.put("price", precio);
            Map<String, Object> bodyVariant = new HashMap<>();
            bodyVariant.put("variant", variant);
            restTemplate.exchange(urlVariant, HttpMethod.PUT, new HttpEntity<>(bodyVariant, headers), String.class);
        }
    }

    public void reemplazarImagenProducto(long productId, String imagenUrl) {
        // Si no hay imagen nueva, no tocamos las imágenes existentes
        if (imagenUrl == null || imagenUrl.isBlank()) {
            return;
        }

        // 1) descargar la nueva imagen; si falla, no tocar imágenes actuales
        String attachment = downloadAsBase64(imagenUrl.trim());
        if (attachment == null || attachment.isBlank()) {
            return;
        }

        HttpHeaders headers = shopifyHeaders();

        // 2) borrar imágenes actuales solo después de tener la nueva lista para subir
        String urlList = shopUrl + "/admin/api/2024-01/products/" + productId + "/images.json";
        try {
            ResponseEntity<String> listResp = restTemplate.exchange(urlList, HttpMethod.GET, new HttpEntity<>(headers), String.class);
            JsonNode root = objectMapper.readTree(listResp.getBody());
            JsonNode images = root.get("images");
            if (images != null && images.isArray()) {
                for (JsonNode img : images) {
                    long imageId = img.get("id").asLong();
                    String delUrl = shopUrl + "/admin/api/2024-01/products/" + productId + "/images/" + imageId + ".json";
                    restTemplate.exchange(delUrl, HttpMethod.DELETE, new HttpEntity<>(headers), String.class);
                }
            }
        } catch (Exception ignored) {
            // Si falla el borrado, igual intentamos subir la nueva imagen adicionalmente
        }

        // 3) subir imagen como attachment
        String urlCreate = shopUrl + "/admin/api/2024-01/products/" + productId + "/images.json";
        Map<String, Object> image = new HashMap<>();
        image.put("attachment", attachment);
        Map<String, Object> body = new HashMap<>();
        body.put("image", image);
        restTemplate.exchange(urlCreate, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
    }

    private long fetchFirstVariantId(long productId) {
        String url = shopUrl + "/admin/api/2024-01/products/" + productId + ".json";
        HttpHeaders headers = shopifyHeaders();
        ResponseEntity<String> resp = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), String.class);
        try {
            JsonNode root = objectMapper.readTree(resp.getBody());
            JsonNode variants = root.path("product").path("variants");
            if (variants.isArray() && variants.size() > 0) {
                return variants.get(0).path("id").asLong();
            }
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private HttpHeaders shopifyHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Shopify-Access-Token", accessToken);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private String downloadAsBase64(String imageUrl) {
        try {
            if (imageUrl == null || imageUrl.isBlank()) return null;
            
            // Forzar HTTPS para evitar el 301 de TiendaNube
            if (imageUrl.startsWith("http://")) {
                imageUrl = imageUrl.replace("http://", "https://");
            }

            HttpHeaders headers = new HttpHeaders();
            headers.set("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
            headers.set("Accept", "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8");
            
            RequestEntity<Void> req = new RequestEntity<>(headers, HttpMethod.GET, URI.create(imageUrl));
            ResponseEntity<byte[]> resp = imageClient.exchange(req, byte[].class);
            
            // Si aún así hay una redirección, intentamos una vez más con la nueva URL
            if (resp.getStatusCode() == HttpStatus.MOVED_PERMANENTLY || resp.getStatusCode() == HttpStatus.FOUND) {
                String newUrl = resp.getHeaders().getLocation().toString();
                System.out.println("↪️ Siguiendo redirección a: " + newUrl);
                req = new RequestEntity<>(headers, HttpMethod.GET, URI.create(newUrl));
                resp = imageClient.exchange(req, byte[].class);
            }

            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null || resp.getBody().length == 0) {
                System.err.println("❌ Error al descargar imagen (Status: " + resp.getStatusCode() + "): " + imageUrl);
                return null;
            }
            
            System.out.println("🖼️ Imagen descargada correctamente: " + imageUrl + " (" + resp.getBody().length + " bytes)");
            return Base64.getEncoder().encodeToString(resp.getBody());
        } catch (Exception e) {
            System.err.println("❌ Excepción descargando imagen [" + imageUrl + "]: " + e.getMessage());
            return null;
        }
    }

    private long extractProductId(String body) {
        if (body == null || body.isBlank()) return 0;
        try {
            JsonNode root = objectMapper.readTree(body);
            return root.path("product").path("id").asLong();
        } catch (Exception e) {
            return 0;
        }
    }


//    public void syncProductos() {
//
//        // 1️⃣ Traer productos desde tu propia API
//        String response = localClient.get()
//                .uri("/api/productos")
//                .retrieve()
//                .bodyToMono(String.class)
//                .block();
//
//        // 2️⃣ Convertir JSON manualmente (simple)
//        ObjectMapper mapper = new ObjectMapper();
//        JsonNode root;
//
//        try {
//            root = mapper.readTree(response);
//        } catch (Exception e) {
//            throw new RuntimeException("Error parseando productos", e);
//        }
//
//        JsonNode productos = root.get("productos");
//
//        for (JsonNode p : productos) {
//
//            String nombre = p.get("nombre").asText();
//            String precio = p.get("precio").asText();
//            String imagen = p.get("imagen").asText();
//
//            if (nombre == null || nombre.isEmpty()) continue;
//
//            Map<String, Object> productPayload = Map.of(
//                    "product", Map.of(
//                            "title", nombre,
//                            "vendor", "Importado",
//                            "product_type", "Suplementos",
//                            "variants", List.of(
//                                    Map.of("price", precio)
//                            ),
//                            "images", List.of(
//                                    Map.of("src", imagen)
//                            )
//                    )
//            );
//
//            String shopifyResponse = shopifyClient.post()
//                    .uri("/products.json")
//                    .bodyValue(productPayload)
//                    .retrieve()
//                    .bodyToMono(String.class)
//                    .block();
//
//            System.out.println("Producto enviado: " + nombre);
//            System.out.println("Respuesta Shopify: " + shopifyResponse);
//
//        }
//    }


}
