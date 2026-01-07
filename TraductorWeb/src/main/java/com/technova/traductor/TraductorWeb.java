package com.technova.traductor;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.jms.*;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Unmarshaller;
import org.apache.activemq.artemis.jms.client.ActiveMQConnectionFactory;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

public class TraductorWeb {

    public static void main(String[] args) throws Exception {
        System.out.println("=== Traductor Web Iniciando ===");

        String artemisUrl = System.getenv("ARTEMIS_URL");
        if (artemisUrl == null) {
            artemisUrl = "tcp://localhost:61616";
        }

        System.out.println("Artemis URL: " + artemisUrl);

        ConnectionFactory cf = new ActiveMQConnectionFactory(artemisUrl);
        Connection conn = cf.createConnection("admin", "admin");
        conn.start();
        Session session = conn.createSession(false, Session.AUTO_ACKNOWLEDGE);

        Queue queueOrigen = session.createQueue("mkp_web_pedidos");
        Queue queueDestino = session.createQueue("mkp_pedidos");

        MessageConsumer consumer = session.createConsumer(queueOrigen);
        MessageProducer producer = session.createProducer(queueDestino);

        JAXBContext jaxbContext = JAXBContext.newInstance(PedidoXML.class);
        Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
        ObjectMapper mapper = new ObjectMapper();

        System.out.println("Esperando mensajes de mkp_web_pedidos...");

        while (true) {
            try {
                Message mensaje = consumer.receive();
                if (mensaje instanceof TextMessage) {
                    TextMessage txtMsg = (TextMessage) mensaje;
                    String xml = txtMsg.getText();

                    System.out.println("Mensaje XML recibido");

                    StringReader reader = new StringReader(xml);
                    PedidoXML pedidoXML = (PedidoXML) unmarshaller.unmarshal(reader);

                    PedidoCanónico canonico = new PedidoCanónico();
                    canonico.setId_pedido(pedidoXML.getId());
                    canonico.setFecha(pedidoXML.getFecha());
                    canonico.setOrigen("WEB");

                    if (pedidoXML.getCliente() != null) {
                        canonico.setCliente_nombre(pedidoXML.getCliente().getNombre());
                        canonico.setCliente_apellido(pedidoXML.getCliente().getApellido());
                        canonico.setCliente_rut(pedidoXML.getCliente().getRut());
                    }

                    if (pedidoXML.getDireccion() != null) {
                        canonico.setCalle(pedidoXML.getDireccion().getCalle());
                        canonico.setNumero(pedidoXML.getDireccion().getNumero());
                        canonico.setComuna(pedidoXML.getDireccion().getComuna());
                        canonico.setCiudad(pedidoXML.getDireccion().getCiudad());
                    }

                    if (pedidoXML.getItems() != null) {
                        List<PedidoCanónico.Producto> productos = new ArrayList<>();
                        double subtotal = 0;

                        for (PedidoXML.Item item : pedidoXML.getItems()) {
                            PedidoCanónico.Producto prod = new PedidoCanónico.Producto();
                            prod.setNombre(item.getProducto());
                            prod.setCantidad(item.getCantidad());
                            prod.setPrecio_unitario(item.getPrecioUnitario());
                            productos.add(prod);

                            subtotal += item.getCantidad() * item.getPrecioUnitario();
                        }

                        canonico.setProductos(productos);
                        canonico.setSubtotal(subtotal);
                    }

                    canonico.setCosto_envio(0);
                    canonico.setTotal(canonico.getSubtotal() + canonico.getCosto_envio());
                    canonico.setMoneda("CLP");

                    String json = mapper.writeValueAsString(canonico);

                    TextMessage msgCanónico = session.createTextMessage(json);
                    producer.send(msgCanónico);

                    System.out.println("Pedido traducido XML->JSON Canónico: " + canonico.getId_pedido());
                    System.out.println("Enviado a cola mkp_pedidos");
                }
            } catch (Exception e) {
                System.out.println("ERROR al procesar mensaje: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}
