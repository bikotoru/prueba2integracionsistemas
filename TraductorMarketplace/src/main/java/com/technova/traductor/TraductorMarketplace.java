package com.technova.traductor;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.jms.*;
import org.apache.activemq.artemis.jms.client.ActiveMQConnectionFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class TraductorMarketplace {

    public static void main(String[] args) throws Exception {
        System.out.println("=== Traductor Marketplace Iniciando ===");

        String artemisUrl = System.getenv("ARTEMIS_URL");
        if (artemisUrl == null) {
            artemisUrl = "tcp://localhost:61616";
        }

        System.out.println("Artemis URL: " + artemisUrl);

        ConnectionFactory cf = new ActiveMQConnectionFactory(artemisUrl);
        Connection conn = cf.createConnection("admin", "admin");
        conn.start();
        Session session = conn.createSession(false, Session.AUTO_ACKNOWLEDGE);

        Queue queueOrigen = session.createQueue("mkp_mkp_pedidos");
        Queue queueDestino = session.createQueue("mkp_pedidos");

        MessageConsumer consumer = session.createConsumer(queueOrigen);
        MessageProducer producer = session.createProducer(queueDestino);

        ObjectMapper mapper = new ObjectMapper();

        System.out.println("Esperando mensajes de mkp_mkp_pedidos...");

        while (true) {
            try {
                Message mensaje = consumer.receive();
                if (mensaje instanceof TextMessage) {
                    TextMessage txtMsg = (TextMessage) mensaje;
                    String jsonEnriquecido = txtMsg.getText();

                    System.out.println("Mensaje JSON recibido del Marketplace");

                    Map<String, Object> pedidoMKP = mapper.readValue(jsonEnriquecido, Map.class);

                    PedidoCanónico canonico = new PedidoCanónico();
                    canonico.setId_pedido((String) pedidoMKP.get("id"));
                    canonico.setFecha((String) pedidoMKP.get("fecha"));
                    canonico.setOrigen("MARKETPLACE");

                    Map<String, Object> cliente = (Map<String, Object>) pedidoMKP.get("cliente");
                    if (cliente != null) {
                        canonico.setCliente_nombre((String) cliente.get("nombre"));
                        canonico.setCliente_apellido((String) cliente.get("apellido"));
                        canonico.setCliente_rut((String) cliente.get("rut"));
                    }

                    Map<String, Object> direccion = (Map<String, Object>) pedidoMKP.get("direccion");
                    if (direccion != null) {
                        canonico.setCalle((String) direccion.get("calle"));
                        canonico.setNumero((String) direccion.get("numero"));
                        canonico.setComuna((String) direccion.get("comuna"));
                        canonico.setCiudad((String) direccion.get("ciudad"));
                    }

                    List<Map<String, Object>> items = (List<Map<String, Object>>) pedidoMKP.get("items");
                    if (items != null) {
                        List<PedidoCanónico.Producto> productos = new ArrayList<>();
                        double subtotal = 0;

                        for (Map<String, Object> item : items) {
                            PedidoCanónico.Producto prod = new PedidoCanónico.Producto();
                            prod.setNombre((String) item.get("producto"));

                            Object cantidadObj = item.get("cantidad");
                            int cantidad = 0;
                            if (cantidadObj instanceof Integer) {
                                cantidad = (Integer) cantidadObj;
                            }
                            prod.setCantidad(cantidad);

                            Object precioObj = item.get("precioUnitario");
                            double precio = 0;
                            if (precioObj instanceof Integer) {
                                precio = ((Integer) precioObj).doubleValue();
                            } else if (precioObj instanceof Double) {
                                precio = (Double) precioObj;
                            }
                            prod.setPrecio_unitario(precio);

                            productos.add(prod);

                            subtotal += cantidad * precio;
                        }

                        canonico.setProductos(productos);
                        canonico.setSubtotal(subtotal);
                    }

                    Object costoEnvioObj = pedidoMKP.get("costoEnvio");
                    double costoEnvio = 0;
                    if (costoEnvioObj instanceof Integer) {
                        costoEnvio = ((Integer) costoEnvioObj).doubleValue();
                    } else if (costoEnvioObj instanceof Double) {
                        costoEnvio = (Double) costoEnvioObj;
                    }
                    canonico.setCosto_envio(costoEnvio);

                    canonico.setTotal(canonico.getSubtotal() + canonico.getCosto_envio());
                    canonico.setMoneda("CLP");

                    String jsonCanónico = mapper.writeValueAsString(canonico);

                    TextMessage msgCanónico = session.createTextMessage(jsonCanónico);
                    producer.send(msgCanónico);

                    System.out.println("Pedido traducido JSON->JSON Canónico: " + canonico.getId_pedido());
                    System.out.println("Enviado a cola mkp_pedidos");
                }
            } catch (Exception e) {
                System.out.println("ERROR al procesar mensaje: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}
