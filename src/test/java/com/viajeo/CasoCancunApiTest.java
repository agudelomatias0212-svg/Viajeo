package com.viajeo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.viajeo.config.Zonas;

/**
 * Recorrido completo por la API, igual al que se muestra en Swagger en la sustentación:
 * login, cliente, pasajero, viaje, servicios, vuelos, confirmar, tareas, abonos y tablero.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CasoCancunApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    String token;

    @Test
    void casoCancunDePrincipioAFin() throws Exception {
        token = llamar(HttpMethod.POST, "/api/auth/login",
                "{\"email\":\"admin@viajeo.test\",\"contrasena\":\"clave-de-prueba-123\"}", 200).get("token").asText();
        LocalDate hoy = LocalDate.now(Zonas.BOGOTA);
        LocalDate ida = hoy.plusDays(45);
        LocalDate regreso = ida.plusDays(7);

        // --- Cliente: sin autorización de datos no se registra (RN2); el teléfono se normaliza ---
        String cliente = """
                {"nombres":"Carlos","apellidos":"Ramírez","telefono":"301 777-8899","email":"carlos@correo.test",
                 "contactoEmergNombre":"Marta Ramírez","contactoEmergTelefono":"3027778800",
                 "autorizacion":{"aceptada":%s,"canal":"WHATSAPP","versionPolitica":"v1"}}
                """;
        assertThat(llamar(HttpMethod.POST, "/api/clientes", cliente.formatted("false"), 422).get("codigo").asText())
                .isEqualTo("AUTORIZACION_REQUERIDA");
        JsonNode clienteCreado = llamar(HttpMethod.POST, "/api/clientes", cliente.formatted("true"), 201);
        long clienteId = clienteCreado.get("id").asLong();
        assertThat(clienteCreado.get("telefono").asText()).isEqualTo("+573017778899");
        assertThat(clienteCreado.get("ultimaAutorizacion").get("canal").asText()).isEqualTo("WHATSAPP");
        assertThat(llamar(HttpMethod.POST, "/api/clientes", cliente.formatted("true"), 409).get("codigo").asText())
                .isEqualTo("TELEFONO_DUPLICADO");
        assertThat(llamar(HttpMethod.GET, "/api/clientes?q=ramír", null, 200)).hasSize(1);

        // --- Pasajeros: el cliente y su hijo (un cliente paga por varios pasajeros) ---
        long pasajero1 = llamar(HttpMethod.POST, "/api/pasajeros", """
                {"clienteId":%d,"nombres":"Carlos","apellidos":"Ramírez","tipoDocumento":"CC",
                 "numeroDocumento":"79000111","fechaNacimiento":"1985-03-10"}
                """.formatted(clienteId), 201).get("id").asLong();
        long pasajero2 = llamar(HttpMethod.POST, "/api/pasajeros", """
                {"nombres":"Tomás","apellidos":"Ramírez","tipoDocumento":"TI",
                 "numeroDocumento":"1090000222","fechaNacimiento":"2014-08-21"}
                """, 201).get("id").asLong();
        assertThat(llamar(HttpMethod.POST, "/api/pasajeros", """
                {"nombres":"Otro","apellidos":"Nombre","tipoDocumento":"TI",
                 "numeroDocumento":"1090000222","fechaNacimiento":"2014-08-21"}
                """, 409).get("codigo").asText()).isEqualTo("DOCUMENTO_DUPLICADO");
        assertThat(llamar(HttpMethod.GET, "/api/pasajeros?documento=1090000222", null, 200)).hasSize(1);

        // --- Catálogos ---
        long copa = idPorNombre(llamar(HttpMethod.GET, "/api/aerolineas", null, 200), "Copa Airlines");
        long bestravel = idPorNombre(llamar(HttpMethod.GET, "/api/proveedores", null, 200), "Bestravel");
        assertThat(llamar(HttpMethod.GET, "/api/reglas-tarea", null, 200)).hasSize(6);
        assertThat(llamar(HttpMethod.GET, "/api/aeropuertos", null, 200).size()).isGreaterThan(10);

        // --- Viaje (cotizado) ---
        long viajeId = llamar(HttpMethod.POST, "/api/viajes", """
                {"clienteId":%d,"pasajeroIds":[%d,%d],"tipoVenta":"PAQUETE","destino":"Cancún",
                 "fechaLimitePago":"%s","cargoAsesoria":200000,
                 "urlCarpetaDrive":"https://drive.google.com/drive/folders/ejemplo"}
                """.formatted(clienteId, pasajero1, pasajero2, hoy.plusDays(20)), 201).get("id").asLong();

        // Todavía no se puede confirmar: responde la lista de lo que falta.
        JsonNode incompleto = llamar(HttpMethod.POST, "/api/viajes/" + viajeId + "/confirmar", null, 422);
        assertThat(incompleto.get("codigo").asText()).isEqualTo("VIAJE_INCOMPLETO");
        assertThat(incompleto.get("detalles").size()).isGreaterThanOrEqualTo(2);

        // --- Servicios ---
        long vueloId = llamar(HttpMethod.POST, "/api/viajes/" + viajeId + "/servicios", """
                {"tipo":"VUELO","descripcion":"Tiquetes BOG-CUN-BOG","codigoReserva":"XK9P2L","proveedorId":%d,
                 "precioCliente":2500000,"costoCotizado":2300000}
                """.formatted(bestravel), 201).get("id").asLong();
        // Un hotel sin fechas no se acepta.
        assertThat(llamar(HttpMethod.POST, "/api/viajes/" + viajeId + "/servicios", """
                {"tipo":"HOTEL","descripcion":"Hotel sin fechas","precioCliente":1,"costoCotizado":1}
                """, 422).get("codigo").asText()).isEqualTo("FECHAS_INVALIDAS");
        llamar(HttpMethod.POST, "/api/viajes/" + viajeId + "/servicios", """
                {"tipo":"HOTEL","descripcion":"Hotel Riu Cancún","fechaInicio":"%sT15:00:00","fechaFin":"%sT11:00:00",
                 "precioCliente":1500000,"costoCotizado":1300000}
                """.formatted(ida, regreso), 201);
        llamar(HttpMethod.POST, "/api/viajes/" + viajeId + "/servicios", """
                {"tipo":"TRASLADO","descripcion":"Aeropuerto - hotel","fechaInicio":"%sT14:00:00",
                 "precioCliente":100000,"costoCotizado":80000}
                """.formatted(ida), 201);
        llamar(HttpMethod.POST, "/api/viajes/" + viajeId + "/servicios", """
                {"tipo":"SEGURO","descripcion":"Asistencia médica","precioCliente":80000,"costoCotizado":60000}
                """, 201);

        // --- Vuelos: horas locales como en el tiquete; la ida tiene conexión en Panamá ---
        JsonNode trayectoIda = llamar(HttpMethod.POST, "/api/servicios/" + vueloId + "/trayectos", """
                {"tipo":"IDA","segmentos":[
                  {"aerolineaId":%d,"numeroVuelo":"CM254","origen":"BOG","destino":"PTY",
                   "salidaLocal":"%sT08:00:00","llegadaLocal":"%sT09:45:00"},
                  {"aerolineaId":%d,"numeroVuelo":"CM316","origen":"PTY","destino":"CUN",
                   "salidaLocal":"%sT11:00:00","llegadaLocal":"%sT13:30:00"}]}
                """.formatted(copa, ida, ida, copa, ida, ida), 201);
        assertThat(trayectoIda.get("segmentos")).hasSize(2);
        assertThat(trayectoIda.get("segmentos").get(0).get("salidaUtc").asText()).isEqualTo(ida + "T13:00:00Z");
        llamar(HttpMethod.POST, "/api/servicios/" + vueloId + "/trayectos", """
                {"tipo":"REGRESO","segmentos":[
                  {"aerolineaId":%d,"numeroVuelo":"CM317","origen":"CUN","destino":"PTY",
                   "salidaLocal":"%sT14:00:00","llegadaLocal":"%sT16:30:00"},
                  {"aerolineaId":%d,"numeroVuelo":"CM255","origen":"PTY","destino":"BOG",
                   "salidaLocal":"%sT18:00:00","llegadaLocal":"%sT19:40:00"}]}
                """.formatted(copa, regreso, regreso, copa, regreso, regreso), 201);

        // --- Confirmar: aquí nacen las tareas automáticas ---
        JsonNode confirmacion = llamar(HttpMethod.POST, "/api/viajes/" + viajeId + "/confirmar", null, 200);
        assertThat(confirmacion.get("viaje").get("estado").asText()).isEqualTo("CONFIRMADO");
        assertThat(confirmacion.get("tareasCreadas")).hasSize(8);
        assertThat(llamar(HttpMethod.POST, "/api/viajes/" + viajeId + "/confirmar", null, 422).get("codigo").asText())
                .isEqualTo("ESTADO_INVALIDO");

        JsonNode viaje = llamar(HttpMethod.GET, "/api/viajes/" + viajeId, null, 200);
        assertThat(viaje.get("pasajeros")).hasSize(2);
        assertThat(viaje.get("servicios")).hasSize(4);
        assertThat(viaje.get("resumen").get("total").decimalValue()).isEqualByComparingTo("4380000");
        assertThat(viaje.get("resumen").get("ganancia").decimalValue()).isEqualByComparingTo("640000");
        assertThat(viaje.get("resumen").get("estadoMostrado").asText()).isEqualTo("CONFIRMADO");
        assertThat(viaje.get("resumen").get("fechaInicio").asText()).isEqualTo(ida + "T08:00:00");
        assertThat(llamar(HttpMethod.GET, "/api/viajes?estado=CONFIRMADO&clienteId=" + clienteId, null, 200)).hasSize(1);

        // --- Tareas ---
        JsonNode tareas = llamar(HttpMethod.GET, "/api/viajes/" + viajeId + "/tareas", null, 200);
        assertThat(tipos(tareas)).containsExactlyInAnyOrder("CHECKIN", "CHECKIN", "CONFIRMAR_LLEGADA",
                "CONFIRMAR_LLEGADA", "CONFIRMAR_HOTEL", "CONFIRMAR_TRASLADO", "COBRAR_SALDO", "ENTREGAR_PAQUETE");
        assertThat(llamar(HttpMethod.GET, "/api/tareas?vista=mias", null, 200).size()).isGreaterThanOrEqualTo(8);
        long checkinId = primeraDeTipo(tareas, "CHECKIN");
        JsonNode completada = llamar(HttpMethod.PATCH, "/api/tareas/" + checkinId + "/completar", null, 200);
        assertThat(completada.get("estado").asText()).isEqualTo("COMPLETADA");
        assertThat(completada.get("completadaPor").asText()).isNotBlank();
        assertThat(llamar(HttpMethod.DELETE, "/api/tareas/" + primeraDeTipo(tareas, "CONFIRMAR_HOTEL"), null, 422)
                .get("codigo").asText()).isEqualTo("TAREA_AUTOMATICA");

        // Tarea manual: ligada al viaje, se puede editar y eliminar.
        long manualId = llamar(HttpMethod.POST, "/api/tareas", """
                {"titulo":"Llamar a Carlos por requisitos de entrada","venceEn":"%sT10:00:00","viajeId":%d}
                """.formatted(hoy.plusDays(3), viajeId), 201).get("id").asLong();
        assertThat(llamar(HttpMethod.POST, "/api/tareas", """
                {"titulo":"Mal ligada","venceEn":"%sT10:00:00","viajeId":%d,"clienteId":%d}
                """.formatted(hoy.plusDays(3), viajeId, clienteId), 422).get("codigo").asText()).isEqualTo("VIAJE_O_CLIENTE");
        llamar(HttpMethod.DELETE, "/api/tareas/" + manualId, null, 204);

        // --- Abonos ---
        assertThat(llamar(HttpMethod.POST, "/api/viajes/" + viajeId + "/abonos", """
                {"fecha":"%s","valor":5000000,"medioPago":"TRANSFERENCIA"}
                """.formatted(hoy), 422).get("codigo").asText()).isEqualTo("SALDO_EXCEDIDO");
        llamar(HttpMethod.POST, "/api/viajes/" + viajeId + "/abonos", """
                {"fecha":"%s","valor":4380000,"medioPago":"TRANSFERENCIA","referencia":"TRX-001"}
                """.formatted(hoy), 201);
        JsonNode abonos = llamar(HttpMethod.GET, "/api/viajes/" + viajeId + "/abonos", null, 200);
        assertThat(abonos.get("saldo").decimalValue()).isEqualByComparingTo("0");
        assertThat(abonos.get("abonos")).hasSize(1);
        JsonNode trasPagar = llamar(HttpMethod.GET, "/api/viajes/" + viajeId + "/tareas", null, 200);
        assertThat(estadoDeTipo(trasPagar, "COBRAR_SALDO")).isEqualTo("COMPLETADA"); // se completó sola

        // --- Tablero ---
        JsonNode proximos = llamar(HttpMethod.GET, "/api/tablero/proximos?dias=60", null, 200);
        assertThat(ids(proximos, "id")).contains(viajeId);
        assertThat(ids(llamar(HttpMethod.GET, "/api/tablero/saldos-pendientes", null, 200), "viajeId")).doesNotContain(viajeId);
        llamar(HttpMethod.GET, "/api/tablero/viajan-hoy", null, 200);
        llamar(HttpMethod.GET, "/api/tareas/hoy", null, 200);
        llamar(HttpMethod.GET, "/api/tareas/alertas", null, 200);

        // --- Cancelar: se cancelan las automáticas pendientes y los abonos se conservan ---
        assertThat(llamar(HttpMethod.POST, "/api/viajes/" + viajeId + "/cancelar", null, 200).get("estado").asText())
                .isEqualTo("CANCELADO");
        JsonNode alFinal = llamar(HttpMethod.GET, "/api/viajes/" + viajeId + "/tareas", null, 200);
        assertThat(estados(alFinal)).doesNotContain("PENDIENTE");
        assertThat(llamar(HttpMethod.GET, "/api/viajes/" + viajeId + "/abonos", null, 200).get("abonos")).hasSize(1);
        assertThat(llamar(HttpMethod.GET, "/api/viajes/999999", null, 404).get("codigo").asText()).isEqualTo("NO_ENCONTRADO");
    }

    @Test
    void elAdministradorGestionaCatalogos() throws Exception {
        token = llamar(HttpMethod.POST, "/api/auth/login",
                "{\"email\":\"admin@viajeo.test\",\"contrasena\":\"clave-de-prueba-123\"}", 200).get("token").asText();

        // Aerolínea nueva sin horas: toma el valor por defecto de la regla de check-in (48).
        JsonNode nueva = llamar(HttpMethod.POST, "/api/aerolineas", "{\"nombre\":\"JetSMART\",\"codigoIata\":\"ja\"}", 201);
        assertThat(nueva.get("horasCheckin").asInt()).isEqualTo(48);
        assertThat(nueva.get("codigoIata").asText()).isEqualTo("JA");
        assertThat(llamar(HttpMethod.POST, "/api/aerolineas", "{\"nombre\":\"jetsmart\"}", 409).get("codigo").asText())
                .isEqualTo("AEROLINEA_DUPLICADA");
        JsonNode editada = llamar(HttpMethod.PUT, "/api/aerolineas/" + nueva.get("id").asLong(),
                "{\"nombre\":\"JetSMART\",\"codigoIata\":\"JA\",\"horasCheckin\":72,\"activa\":false}", 200);
        assertThat(editada.get("horasCheckin").asInt()).isEqualTo(72);
        assertThat(editada.get("activa").asBoolean()).isFalse();

        assertThat(llamar(HttpMethod.POST, "/api/aeropuertos", """
                {"codigoIata":"eze","nombre":"Ministro Pistarini","ciudad":"Buenos Aires","pais":"Argentina",
                 "zonaHoraria":"Zona/Inventada"}
                """, 400).get("codigo").asText()).isEqualTo("ZONA_HORARIA_INVALIDA");
        assertThat(llamar(HttpMethod.POST, "/api/aeropuertos", """
                {"codigoIata":"eze","nombre":"Ministro Pistarini","ciudad":"Buenos Aires","pais":"Argentina",
                 "zonaHoraria":"America/Argentina/Buenos_Aires"}
                """, 201).get("codigoIata").asText()).isEqualTo("EZE");

        JsonNode proveedor = llamar(HttpMethod.POST, "/api/proveedores",
                "{\"nombre\":\"Assist Card\",\"tipo\":\"ASEGURADORA\"}", 201);
        assertThat(proveedor.get("activo").asBoolean()).isTrue();
    }

    // ---------- Apoyo ----------

    private JsonNode llamar(HttpMethod metodo, String url, String cuerpo, int estadoEsperado) throws Exception {
        MockHttpServletRequestBuilder peticion = request(metodo, java.net.URI.create(codificar(url)));
        if (token != null) {
            peticion.header("Authorization", "Bearer " + token);
        }
        if (cuerpo != null) {
            peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
        }
        MockHttpServletResponse respuesta = mvc.perform(peticion).andReturn().getResponse();
        String texto = respuesta.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(respuesta.getStatus()).as("%s %s -> %s", metodo, url, texto).isEqualTo(estadoEsperado);
        return texto.isBlank() ? json.createObjectNode() : json.readTree(texto);
    }

    private String codificar(String url) {
        return url.replace("í", "%C3%AD");
    }

    private long idPorNombre(JsonNode lista, String nombre) {
        for (JsonNode n : lista) {
            if (n.get("nombre").asText().equals(nombre)) {
                return n.get("id").asLong();
            }
        }
        throw new AssertionError("No está " + nombre);
    }

    private List<String> tipos(JsonNode tareas) {
        List<String> tipos = new ArrayList<>();
        tareas.forEach(t -> tipos.add(t.get("tipo").asText()));
        return tipos;
    }

    private List<String> estados(JsonNode tareas) {
        List<String> estados = new ArrayList<>();
        tareas.forEach(t -> estados.add(t.get("estado").asText()));
        return estados;
    }

    private List<Long> ids(JsonNode lista, String campo) {
        List<Long> ids = new ArrayList<>();
        lista.forEach(n -> ids.add(n.get(campo).asLong()));
        return ids;
    }

    private long primeraDeTipo(JsonNode tareas, String tipo) {
        for (JsonNode t : tareas) {
            if (t.get("tipo").asText().equals(tipo)) {
                return t.get("id").asLong();
            }
        }
        throw new AssertionError("No hay tarea " + tipo);
    }

    private String estadoDeTipo(JsonNode tareas, String tipo) {
        for (JsonNode t : tareas) {
            if (t.get("tipo").asText().equals(tipo)) {
                return t.get("estado").asText();
            }
        }
        throw new AssertionError("No hay tarea " + tipo);
    }
}
