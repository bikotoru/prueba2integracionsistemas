package com.technova.tienda;

import jakarta.xml.bind.annotation.*;
import java.util.List;

@XmlRootElement(name = "pedido")
@XmlAccessorType(XmlAccessType.FIELD)
public class PedidoXML {

    @XmlElement
    private String id;

    @XmlElement
    private String fecha;

    @XmlElement
    private Cliente cliente;

    @XmlElement
    private Direccion direccion;

    @XmlElementWrapper(name = "items")
    @XmlElement(name = "item")
    private List<Item> items;

    public PedidoXML() {
    }

    public PedidoXML(String id, String fecha) {
        this.id = id;
        this.fecha = fecha;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFecha() {
        return fecha;
    }

    public void setFecha(String fecha) {
        this.fecha = fecha;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public Direccion getDireccion() {
        return direccion;
    }

    public void setDireccion(Direccion direccion) {
        this.direccion = direccion;
    }

    public List<Item> getItems() {
        return items;
    }

    public void setItems(List<Item> items) {
        this.items = items;
    }

    @XmlAccessorType(XmlAccessType.FIELD)
    public static class Cliente {
        @XmlElement
        private String nombre;

        @XmlElement
        private String apellido;

        @XmlElement
        private String rut;

        public Cliente() {
        }

        public Cliente(String nombre, String apellido, String rut) {
            this.nombre = nombre;
            this.apellido = apellido;
            this.rut = rut;
        }

        public String getNombre() {
            return nombre;
        }

        public void setNombre(String nombre) {
            this.nombre = nombre;
        }

        public String getApellido() {
            return apellido;
        }

        public void setApellido(String apellido) {
            this.apellido = apellido;
        }

        public String getRut() {
            return rut;
        }

        public void setRut(String rut) {
            this.rut = rut;
        }
    }

    @XmlAccessorType(XmlAccessType.FIELD)
    public static class Direccion {
        @XmlElement
        private String calle;

        @XmlElement
        private String numero;

        @XmlElement
        private String comuna;

        @XmlElement
        private String ciudad;

        public Direccion() {
        }

        public Direccion(String calle, String numero, String comuna, String ciudad) {
            this.calle = calle;
            this.numero = numero;
            this.comuna = comuna;
            this.ciudad = ciudad;
        }

        public String getCalle() {
            return calle;
        }

        public void setCalle(String calle) {
            this.calle = calle;
        }

        public String getNumero() {
            return numero;
        }

        public void setNumero(String numero) {
            this.numero = numero;
        }

        public String getComuna() {
            return comuna;
        }

        public void setComuna(String comuna) {
            this.comuna = comuna;
        }

        public String getCiudad() {
            return ciudad;
        }

        public void setCiudad(String ciudad) {
            this.ciudad = ciudad;
        }
    }

    @XmlAccessorType(XmlAccessType.FIELD)
    public static class Item {
        @XmlElement
        private String producto;

        @XmlElement
        private int cantidad;

        @XmlElement
        private double precioUnitario;

        public Item() {
        }

        public Item(String producto, int cantidad, double precioUnitario) {
            this.producto = producto;
            this.cantidad = cantidad;
            this.precioUnitario = precioUnitario;
        }

        public String getProducto() {
            return producto;
        }

        public void setProducto(String producto) {
            this.producto = producto;
        }

        public int getCantidad() {
            return cantidad;
        }

        public void setCantidad(int cantidad) {
            this.cantidad = cantidad;
        }

        public double getPrecioUnitario() {
            return precioUnitario;
        }

        public void setPrecioUnitario(double precioUnitario) {
            this.precioUnitario = precioUnitario;
        }
    }
}
