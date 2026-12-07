package com.viajeo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

// Pruebas de la API completa (controller -> service -> repository) con peticiones HTTP simuladas.
// Corren contra una base H2 en memoria: no tocan la base de datos real.
@SpringBootTest
@AutoConfigureMockMvc
class ViajeoApiTests {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registroYLogin() throws Exception {
        String usuario = "{\"nombres\":\"Laura\",\"apellidos\":\"Gomez\",\"email\":\"laura@viajeo.test\",\"contrasena\":\"clave12345\"}";

        MockHttpServletResponse registro = enviar(post("/api/usuarios/registro"), usuario);
        assertEquals(200, registro.getStatus());
        // La respuesta del registro no devuelve la contraseña, ni siquiera encriptada.
        assertFalse(texto(registro).contains("contrasena"));
        assertEquals("ASESOR", json(registro).get("rol").asText());

        // El mismo email no se registra dos veces.
        assertEquals(400, enviar(post("/api/usuarios/registro"), usuario).getStatus());

        MockHttpServletResponse login = enviar(post("/api/usuarios/login"),
                "{\"email\":\"laura@viajeo.test\",\"contrasena\":\"clave12345\"}");
        assertEquals(200, login.getStatus());
        assertEquals("laura@viajeo.test", json(login).get("email").asText());

        MockHttpServletResponse loginMalo = enviar(post("/api/usuarios/login"),
                "{\"email\":\"laura@viajeo.test\",\"contrasena\":\"claveEquivocada\"}");
        assertEquals(401, loginMalo.getStatus());
        assertTrue(texto(loginMalo).contains("Credenciales"));
    }

    @Test
    void flujoCompletoDeUnViaje() throws Exception {
        int asesor = json(enviar(post("/api/usuarios/registro"),
                "{\"nombres\":\"Carlos\",\"apellidos\":\"Ruiz\",\"email\":\"carlos@viajeo.test\",\"contrasena\":\"clave12345\"}"))
                .get("id").asInt();
        int cliente = json(enviar(post("/api/clientes"),
                "{\"nombres\":\"Ana\",\"apellidos\":\"Lopez\",\"telefono\":\"3115550001\"}")).get("id").asInt();

        // Funcionalidad 1: se crea el viaje y se le agregan los servicios.
        MockHttpServletResponse viajeCreado = enviar(post("/api/viajes"),
                "{\"idCliente\":" + cliente + ",\"idAsesor\":" + asesor
                        + ",\"tipoVenta\":\"PAQUETE\",\"destino\":\"Cartagena\"}");
        assertEquals(200, viajeCreado.getStatus());
        assertEquals("COTIZADO", json(viajeCreado).get("estado").asText());
        int viaje = json(viajeCreado).get("id").asInt();

        assertEquals(200, enviar(post("/api/servicios"), servicio(viaje, "VUELO", "2027-03-10T08:00:00", 1200000, 1000000)).getStatus());
        assertEquals(200, enviar(post("/api/servicios"), servicio(viaje, "HOTEL", "2027-03-10T15:00:00", 800000, 650000)).getStatus());
        int traslado = json(enviar(post("/api/servicios"), servicio(viaje, "TRASLADO", "2027-03-10T10:00:00", 120000, 80000)))
                .get("id").asInt();

        // Un paquete sin seguro no se puede confirmar.
        MockHttpServletResponse sinSeguro = enviar(post("/api/viajes/" + viaje + "/confirmar"), null);
        assertEquals(400, sinSeguro.getStatus());
        assertTrue(texto(sinSeguro).contains("seguro"));

        assertEquals(200, enviar(post("/api/servicios"),
                "{\"idViaje\":" + viaje + ",\"tipo\":\"SEGURO\",\"descripcion\":\"Asistencia medica\",\"precioCliente\":90000,\"costo\":60000}")
                .getStatus());

        JsonNode resumen = json(enviar(get("/api/viajes/" + viaje + "/resumen"), null));
        assertEquals(2210000.0, resumen.get("total").asDouble());
        assertEquals(420000.0, resumen.get("ganancia").asDouble());

        // Funcionalidad 2: al confirmar se crean solas las tres tareas.
        MockHttpServletResponse confirmado = enviar(post("/api/viajes/" + viaje + "/confirmar"), null);
        assertEquals(200, confirmado.getStatus());
        assertEquals(3, json(confirmado).size());

        JsonNode tareas = json(enviar(get("/api/tareas/viaje/" + viaje), null));
        assertEquals(3, tareas.size());
        // Llegan ordenadas por vencimiento: primero el hotel (3 días antes).
        assertEquals("CONFIRMAR_HOTEL", tareas.get(0).get("tipo").asText());
        assertEquals("2027-03-07T15:00:00", tareas.get(0).get("venceEn").asText());
        assertEquals("CHECKIN", tareas.get(1).get("tipo").asText());
        assertEquals("2027-03-08T08:00:00", tareas.get(1).get("venceEn").asText());

        // Completar una tarea.
        int tareaHotel = tareas.get(0).get("id").asInt();
        MockHttpServletResponse completada = enviar(post("/api/tareas/" + tareaHotel + "/completar"),
                "{\"completadaPor\":" + asesor + "}");
        assertEquals(200, completada.getStatus());
        assertEquals("COMPLETADA", json(completada).get("estado").asText());
        assertEquals(400, enviar(post("/api/tareas/" + tareaHotel + "/completar"), "{\"completadaPor\":" + asesor + "}").getStatus());

        // Eliminar el traslado cancela su tarea.
        assertEquals(200, enviar(delete("/api/servicios/" + traslado), null).getStatus());
        assertEquals(1, contar(viaje, "CANCELADA"));
        assertEquals(200, enviar(get("/api/tareas/estado/CANCELADA"), null).getStatus());

        // Cancelar el viaje cancela lo que quedaba pendiente.
        MockHttpServletResponse cancelado = enviar(post("/api/viajes/" + viaje + "/cancelar"), null);
        assertEquals(200, cancelado.getStatus());
        assertEquals("CANCELADO", json(cancelado).get("estado").asText());
        assertEquals(2, contar(viaje, "CANCELADA"));
        assertEquals(0, contar(viaje, "PENDIENTE"));
        assertEquals(1, contar(viaje, "COMPLETADA"));

        // Lo que no existe responde 404 y un estado inventado responde 400.
        assertEquals(404, enviar(get("/api/viajes/999999"), null).getStatus());
        assertEquals(404, enviar(get("/api/tareas/999999"), null).getStatus());
        assertEquals(400, enviar(get("/api/tareas/estado/INVENTADO"), null).getStatus());
    }

    @Test
    void swaggerPublicaLaDocumentacion() throws Exception {
        MockHttpServletResponse docs = enviar(get("/v3/api-docs"), null);
        assertEquals(200, docs.getStatus());
        assertTrue(texto(docs).contains("/api/usuarios/login"));
        assertTrue(texto(docs).contains("/api/viajes/{id}/confirmar"));
        assertTrue(texto(docs).contains("/api/tareas/{id}/completar"));
    }

    // ---------- Apoyo ----------

    private String servicio(int viaje, String tipo, String fechaInicio, int precio, int costo) {
        return "{\"idViaje\":" + viaje + ",\"tipo\":\"" + tipo + "\",\"descripcion\":\"" + tipo
                + " de prueba\",\"fechaInicio\":\"" + fechaInicio + "\",\"precioCliente\":" + precio + ",\"costo\":"
                + costo + "}";
    }

    // Cuántas tareas del viaje están en un estado.
    private int contar(int viaje, String estado) throws Exception {
        int cantidad = 0;
        for (JsonNode tarea : json(enviar(get("/api/tareas/viaje/" + viaje), null))) {
            if (tarea.get("estado").asText().equals(estado)) {
                cantidad = cantidad + 1;
            }
        }
        return cantidad;
    }

    private MockHttpServletResponse enviar(MockHttpServletRequestBuilder peticion, String cuerpo) throws Exception {
        if (cuerpo != null) {
            peticion = peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
        }
        return mockMvc.perform(peticion).andReturn().getResponse();
    }

    private String texto(MockHttpServletResponse respuesta) throws Exception {
        return respuesta.getContentAsString(StandardCharsets.UTF_8);
    }

    private JsonNode json(MockHttpServletResponse respuesta) throws Exception {
        return objectMapper.readTree(texto(respuesta));
    }
}
