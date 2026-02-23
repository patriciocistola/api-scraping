package com.example.scraping.service;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ShopifyService {

    private final RestTemplate restTemplate = new RestTemplate();

    private final String shopUrl = "https://vibra-9191.myshopify.com";
    private final String accessToken = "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";

    public void crearProducto(String nombre, String precio, String imagenUrl) {

        String url = shopUrl + "/admin/api/2024-01/products.json";

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Shopify-Access-Token", accessToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> variant = new HashMap<>();
        variant.put("price", precio);

        Map<String, Object> image = new HashMap<>();
        image.put("src", imagenUrl);

        Map<String, Object> product = new HashMap<>();
        product.put("title", nombre);
        product.put("variants", List.of(variant));
        product.put("images", List.of(image));

        Map<String, Object> body = new HashMap<>();
        body.put("product", product);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        restTemplate.postForEntity(url, request, String.class);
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
