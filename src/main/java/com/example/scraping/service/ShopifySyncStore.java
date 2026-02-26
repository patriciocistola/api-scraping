package com.example.scraping.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

public class ShopifySyncStore {

    public int version = 1;
    public Map<String, SyncRecord> byUrlOrigen = new HashMap<>();

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SyncRecord {
        public long shopifyProductId;
        public String lastHash;
        public Instant lastSyncedAt;
    }

    public static ShopifySyncStore load(Path path, ObjectMapper mapper) throws IOException {
        if (!Files.exists(path) || Files.size(path) == 0) {
            return new ShopifySyncStore();
        }
        try {
            return mapper.readValue(Files.readString(path), ShopifySyncStore.class);
        } catch (Exception e) {
            System.err.println("⚠️ Error leyendo shopify-sync.json, iniciando nuevo: " + e.getMessage());
            return new ShopifySyncStore();
        }
    }

    public void save(Path path, ObjectMapper mapper) throws IOException {
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
        String json = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(this);
        Files.writeString(path, json);
    }
}

