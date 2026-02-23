package com.example.scraping.controller;

import com.example.scraping.service.ShopifyService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/shopify")
public class ShopifyController {

    private final ShopifyService shopifyService;

    public ShopifyController(ShopifyService shopifyService) {
        this.shopifyService = shopifyService;
    }

//    @GetMapping("/sync")
//    public String sync() {
//        shopifyService.syncProductos();
//        return "Productos enviados a Shopify!";
//    }
}
