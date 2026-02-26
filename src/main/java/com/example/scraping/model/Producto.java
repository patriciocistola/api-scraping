package com.example.scraping.model;

public class Producto {

    private String id;
    private String nombre;
    private String precio;
    private String imagen;
    private String urlOrigen;

    public Producto(String id, String nombre, String precio, String imagen, String urlOrigen) {
        this.id = id;
        this.nombre = nombre;
        this.precio = precio;
        this.imagen = imagen;
        this.urlOrigen = urlOrigen;
    }

    public String getId() { return id; }
    public String getNombre() { return nombre; }
    public String getPrecio() { return precio; }
    public String getImagen() { return imagen; }
    public String getUrlOrigen() { return urlOrigen; }
}
