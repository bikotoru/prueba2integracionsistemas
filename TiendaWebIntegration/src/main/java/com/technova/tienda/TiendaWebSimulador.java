package com.technova.tienda;

import jakarta.jms.*;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Marshaller;
import org.apache.activemq.artemis.jms.client.ActiveMQConnectionFactory;

import java.io.StringWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TiendaWebSimulador {

    public static void main(String[] args) throws Exception {
        System.out.println("=== Tienda Web Simulador Iniciando ===");

        String artemisUrl = System.getenv("ARTEMIS_URL");
        if (artemisUrl == null) {
            artemisUrl = "tcp://localhost:61616";
        }

        System.out.println("Artemis URL: " + artemisUrl);

        ConnectionFactory cf = new ActiveMQConnectionFactory(artemisUrl);
        Connection conn = cf.createConnection("admin", "admin");
        conn.start();
        Session session = conn.createSession(false, Session.AUTO_ACKNOWLEDGE);
        Queue queue = session.createQueue("mkp_web_pedidos");
        MessageProducer producer = session.createProducer(queue);

        JAXBContext jaxbContext = JAXBContext.newInstance(PedidoXML.class);
        Marshaller marshaller = jaxbContext.createMarshaller();
        marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);

        System.out.println("Generando pedidos de prueba desde Tienda Web...");

        int numeroPedidos = 3;
        for (int i = 1; i <= numeroPedidos; i++) {
            PedidoXML pedido = crearPedidoDePrueba(i);

            StringWriter writer = new StringWriter();
            marshaller.marshal(pedido, writer);
            String xml = writer.toString();

            TextMessage msg = session.createTextMessage(xml);
            producer.send(msg);

            System.out.println("Pedido enviado a mkp_web_pedidos: " + pedido.getId());
            System.out.println("Cliente: " + pedido.getCliente().getNombre() + " " + pedido.getCliente().getApellido());

            Thread.sleep(2000);
        }

        System.out.println("=== Total pedidos enviados: " + numeroPedidos + " ===");

        producer.close();
        session.close();
        conn.close();
    }

    private static PedidoXML crearPedidoDePrueba(int numero) {
        String id = UUID.randomUUID().toString();
        String fecha = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);

        PedidoXML pedido = new PedidoXML(id, fecha);

        String[][] clientes = {
            {"Juan", "Pérez", "11.111.111-1"},
            {"María", "González", "22.222.222-2"},
            {"Carlos", "Rodríguez", "33.333.333-3"}
        };

        String[][] direcciones = {
            {"Av. Libertador", "123", "Santiago Centro", "Santiago"},
            {"Los Aromos", "456", "Providencia", "Santiago"},
            {"El Bosque", "789", "Las Condes", "Santiago"}
        };

        String[][] productos = {
            {"Mouse Inalámbrico Logitech", "2", "25000"},
            {"Teclado Mecánico RGB", "1", "89000"},
            {"Monitor 27 pulgadas", "1", "350000"}
        };

        int idx = (numero - 1) % 3;

        pedido.setCliente(new PedidoXML.Cliente(
            clientes[idx][0],
            clientes[idx][1],
            clientes[idx][2]
        ));

        pedido.setDireccion(new PedidoXML.Direccion(
            direcciones[idx][0],
            direcciones[idx][1],
            direcciones[idx][2],
            direcciones[idx][3]
        ));

        List<PedidoXML.Item> items = new ArrayList<>();
        items.add(new PedidoXML.Item(
            productos[idx][0],
            Integer.parseInt(productos[idx][1]),
            Double.parseDouble(productos[idx][2])
        ));

        pedido.setItems(items);

        return pedido;
    }
}
