package com.example.scraping.model;

import java.util.List;

public class ShopifyProduct {
    private Product product;

    public ShopifyProduct(Product product) {
        this.product = product;
    }

    public static class Product {
        private String title;
        private String body_html;
        private String vendor;
        private String product_type;
        private List<Variant> variants;
        private List<Image> images;

        public Product(String title, String body_html, List<Variant> variants, List<Image> images) {
            this.title = title;
            this.body_html = body_html;
            this.vendor = "Importado";
            this.product_type = "Suplementos";
            this.variants = variants;
            this.images = images;
        }
    }

    public static class Variant {
        private String price;

        public Variant(String price) {
            this.price = price;
        }
    }

    public static class Image {
        private String src;

        public Image(String src) {
            this.src = src;
        }
    }
}
