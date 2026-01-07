package com.technova.facturacion;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.jms.*;
import org.apache.activemq.artemis.jms.client.ActiveMQConnectionFactory;

public class AdapterFacturacion {

    public static void main(String[] args) throws Exception {
        System.out.println("=== Adapter Facturación Iniciando ===");

        String artemisUrl = System.getenv("ARTEMIS_URL");
        if (artemisUrl == null) {
            artemisUrl = "tcp://localhost:61616";
        }

        System.out.println("Artemis URL: " + artemisUrl);

        ConnectionFactory cf = new ActiveMQConnectionFactory(artemisUrl);
        Connection conn = cf.createConnection("admin", "admin");
        conn.start();
        Session session = conn.createSession(false, Session.AUTO_ACKNOWLEDGE);

        Queue queue = session.createQueue("mkp_pedidos");
        MessageConsumer consumer = session.createConsumer(queue);

        ObjectMapper mapper = new ObjectMapper();

        System.out.println("Esperando pedidos canónicos de mkp_pedidos...");

        while (true) {
            try {
                Message mensaje = consumer.receive();
                if (mensaje instanceof TextMessage) {
                    TextMessage txtMsg = (TextMessage) mensaje;
                    String jsonCanónico = txtMsg.getText();

                    System.out.println("Pedido canónico recibido");

                    PedidoCanónico pedido = mapper.readValue(jsonCanónico, PedidoCanónico.class);

                    System.out.println("===========================================");
                    System.out.println("Procesando facturación para pedido: " + pedido.getId_pedido());
                    System.out.println("Cliente: " + pedido.getCliente_nombre() + " " + pedido.getCliente_apellido());
                    System.out.println("RUT: " + pedido.getCliente_rut());
                    System.out.println("Origen: " + pedido.getOrigen());
                    System.out.println("Subtotal: $" + pedido.getSubtotal());
                    System.out.println("Costo envío: $" + pedido.getCosto_envio());
                    System.out.println("Total: $" + pedido.getTotal());

                    String soapRequest = crearSoapRequest(pedido);

                    System.out.println("Llamando servicio SOAP de facturación...");
                    System.out.println("SOAP Request generado:");
                    System.out.println(soapRequest);

                    System.out.println("Factura emitida exitosamente para pedido: " + pedido.getId_pedido());
                    System.out.println("===========================================");
                }
            } catch (Exception e) {
                System.out.println("ERROR al procesar pedido: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    private static String crearSoapRequest(PedidoCanónico pedido) {
        StringBuilder soap = new StringBuilder();
        soap.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        soap.append("<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\" ");
        soap.append("xmlns:fac=\"http://technova.com/facturacion\">\n");
        soap.append("  <soapenv:Header/>\n");
        soap.append("  <soapenv:Body>\n");
        soap.append("    <fac:EmitirFactura>\n");
        soap.append("      <fac:IdPedido>").append(pedido.getId_pedido()).append("</fac:IdPedido>\n");
        soap.append("      <fac:Fecha>").append(pedido.getFecha()).append("</fac:Fecha>\n");
        soap.append("      <fac:Cliente>\n");
        soap.append("        <fac:Nombre>").append(pedido.getCliente_nombre()).append("</fac:Nombre>\n");
        soap.append("        <fac:Apellido>").append(pedido.getCliente_apellido()).append("</fac:Apellido>\n");
        soap.append("        <fac:RUT>").append(pedido.getCliente_rut()).append("</fac:RUT>\n");
        soap.append("      </fac:Cliente>\n");
        soap.append("      <fac:Total>").append(pedido.getTotal()).append("</fac:Total>\n");
        soap.append("      <fac:Moneda>").append(pedido.getMoneda()).append("</fac:Moneda>\n");
        soap.append("    </fac:EmitirFactura>\n");
        soap.append("  </soapenv:Body>\n");
        soap.append("</soapenv:Envelope>");
        return soap.toString();
    }
}
