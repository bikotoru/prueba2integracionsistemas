package com.technova.adapter;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.jms.*;
import org.apache.activemq.artemis.jms.client.ActiveMQConnectionFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

public class MarketplaceAdapter {

    public static void main(String[] args) throws Exception {
        System.out.println("=== Marketplace Adapter Iniciando ===");

        String artemisUrl = System.getenv("ARTEMIS_URL");
        if (artemisUrl == null) {
            artemisUrl = "tcp://localhost:61616";
        }

        String marketplaceUrl = System.getenv("MARKETPLACE_URL");
        if (marketplaceUrl == null) {
            marketplaceUrl = "http://localhost:8091";
        }

        System.out.println("Artemis URL: " + artemisUrl);
        System.out.println("Marketplace URL: " + marketplaceUrl);

        ConnectionFactory cf = new ActiveMQConnectionFactory(artemisUrl);
        Connection conn = cf.createConnection("admin", "admin");
        conn.start();
        Session session = conn.createSession(false, Session.AUTO_ACKNOWLEDGE);
        Queue queue = session.createQueue("mkp_mkp_pedidos");
        MessageProducer producer = session.createProducer(queue);

        HttpClient client = HttpClient.newHttpClient();
        ObjectMapper mapper = new ObjectMapper();

        System.out.println("Conectando al Marketplace...");

        try {
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(marketplaceUrl + "/orders/today"))
                .GET()
                .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            System.out.println("Respuesta del Marketplace: " + response.statusCode());

            if (response.statusCode() == 200) {
                List<Map<String, Object>> pedidos = mapper.readValue(response.body(), List.class);

                System.out.println("Total de pedidos obtenidos: " + pedidos.size());

                for (Map<String, Object> pedido : pedidos) {
                    String id = (String) pedido.get("id");
                    System.out.println("Procesando pedido: " + id);

                    HttpRequest shippingRequest = HttpRequest.newBuilder()
                        .uri(URI.create(marketplaceUrl + "/orders/" + id + "/shipping-cost"))
                        .GET()
                        .build();

                    try {
                        HttpResponse<String> shippingResponse = client.send(shippingRequest, HttpResponse.BodyHandlers.ofString());

                        if (shippingResponse.statusCode() == 200) {
                            Map<String, Object> shippingData = mapper.readValue(shippingResponse.body(), Map.class);

                            Object costoEnvioObj = shippingData.get("costoEnvio");
                            double costoEnvio = 0;
                            if (costoEnvioObj instanceof Integer) {
                                costoEnvio = ((Integer) costoEnvioObj).doubleValue();
                            } else if (costoEnvioObj instanceof Double) {
                                costoEnvio = (Double) costoEnvioObj;
                            }

                            pedido.put("costoEnvio", costoEnvio);

                            System.out.println("Costo de envío agregado: $" + costoEnvio);
                        } else {
                            System.out.println("ERROR al obtener costo de envío: " + shippingResponse.statusCode());
                            pedido.put("costoEnvio", 0);
                        }
                    } catch (Exception e) {
                        System.out.println("ERROR al obtener costo de envío: " + e.getMessage());
                        pedido.put("costoEnvio", 0);
                    }

                    String jsonEnriquecido = mapper.writeValueAsString(pedido);
                    TextMessage msg = session.createTextMessage(jsonEnriquecido);
                    producer.send(msg);

                    System.out.println("Pedido enriquecido enviado a cola mkp_mkp_pedidos: " + id);
                }

                System.out.println("=== Proceso completado. Total pedidos procesados: " + pedidos.size() + " ===");

            } else {
                System.out.println("ERROR: No se pudieron obtener pedidos del Marketplace");
            }

        } catch (Exception e) {
            System.out.println("ERROR: " + e.getMessage());
            e.printStackTrace();
        } finally {
            producer.close();
            session.close();
            conn.close();
            System.out.println("Conexiones cerradas");
        }
    }
}
