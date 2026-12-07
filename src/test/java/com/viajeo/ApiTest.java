package com.viajeo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.viajeo.repository.UsuarioRepository;
import com.viajeo.service.DatosInicialesService;

// Recorre la API como lo haría Swagger: registro, login y el caso Cancún completo.
@SpringBootTest
@AutoConfigureMockMvc
class ApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UsuarioRepository usuarioRepository;
    @Autowired DatosInicialesService datosIniciales;

    @BeforeEach
    void preparar() {
        datosIniciales.cargar();
    }

    private String enviar(String metodo, String url, String cuerpo, int estadoEsperado) throws Exception {
        var peticion = metodo.equals("POST") ? post(url) : metodo.equals("PUT") ? put(url) : delete(url);
        if (cuerpo != null) {
            peticion = peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
        }
        return mvc.perform(peticion).andExpect(status().is(estadoEsperado)).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }

    // POST de algo que pertenece a otra cosa: agrega al cuerpo el id del "padre" (idViaje, idServicio...).
    private String conPadre(String url, String campo, int idPadre, String cuerpo, int estadoEsperado) throws Exception {
        String completo = "{\"" + campo + "\":" + idPadre + "," + cuerpo.trim().substring(1);
        return enviar("POST", url, completo, estadoEsperado);
    }

    private int id(String respuesta) throws Exception {
        return json.readTree(respuesta).get("id").asInt();
    }

    @Test
    void registroYLoginConContrasenaEncriptada() throws Exception {
        // Registro: aunque envíen rol ADMINISTRADOR queda ASESOR, y la respuesta no trae la contraseña.
        String registro = enviar("POST", "/api/usuarios/registro", """
                {"nombres":"Matias","apellidos":"Agudelo","email":"Matias@Viajeo.test",
                 "contrasena":"clave-segura-1","rol":"ADMINISTRADOR"}
                """, 200);
        assertThat(registro).contains("\"rol\":\"ASESOR\"").contains("matias@viajeo.test")
                .doesNotContain("contrasena").doesNotContain("clave-segura-1");
        int idUsuario = id(registro);

        // En la base de datos la contraseña quedó encriptada con BCrypt.
        String guardada = usuarioRepository.findById(idUsuario).orElseThrow().getContrasena();
        assertThat(guardada).startsWith("$2").hasSize(60).isNotEqualTo("clave-segura-1");

        // Login correcto: responde id, email y rol.
        mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"matias@viajeo.test\",\"contrasena\":\"clave-segura-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(idUsuario))
                .andExpect(jsonPath("$.rol").value("ASESOR"));

        // Contraseña incorrecta o usuario que no existe: 401.
        enviar("POST", "/api/usuarios/login", "{\"email\":\"matias@viajeo.test\",\"contrasena\":\"otra-clave\"}", 401);
        enviar("POST", "/api/usuarios/login", "{\"email\":\"nadie@viajeo.test\",\"contrasena\":\"clave-segura-1\"}", 401);

        // Validaciones del registro: email repetido y contraseña corta.
        assertThat(enviar("POST", "/api/usuarios/registro", """
                {"nombres":"Otro","apellidos":"Usuario","email":"matias@viajeo.test","contrasena":"clave-segura-2"}
                """, 400)).contains("Ya existe un usuario con ese email");
        assertThat(enviar("POST", "/api/usuarios/registro", """
                {"nombres":"Otro","apellidos":"Usuario","email":"otro@viajeo.test","contrasena":"corta"}
                """, 400)).contains("entre 8 y 60");

        // La lista de usuarios tampoco muestra contraseñas.
        mvc.perform(get("/api/usuarios")).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("contrasena"))))
                .andExpect(content().string(not(containsString("$2a$"))));

        // Un usuario inactivo no puede iniciar sesión.
        enviar("PUT", "/api/usuarios/" + idUsuario, """
                {"nombres":"Matias","apellidos":"Agudelo","email":"matias@viajeo.test","rol":"ADMINISTRADOR","activo":false}
                """, 200);
        enviar("POST", "/api/usuarios/login", "{\"email\":\"matias@viajeo.test\",\"contrasena\":\"clave-segura-1\"}", 403);
    }

    @Test
    void casoCancunDePrincipioAFin() throws Exception {
        LocalDate salida = LocalDate.now().plusDays(45);
        int idUsuario = id(enviar("POST", "/api/usuarios/registro", """
                {"nombres":"Ema","apellidos":"Castaño","email":"ema.api@viajeo.test","contrasena":"clave-segura-1"}
                """, 200));

        int idCliente = id(enviar("POST", "/api/clientes", """
                {"nombres":"Carlos","apellidos":"Ruiz","telefono":"+57 311 555 0101"}
                """, 200));
        assertThat(enviar("POST", "/api/clientes", """
                {"nombres":"Otro","apellidos":"Cliente","telefono":"+573115550101"}
                """, 400)).contains("Ya existe un cliente");
        conPadre("/api/autorizaciones", "idCliente", idCliente,
                "{\"idUsuario\":" + idUsuario + ",\"canal\":\"WHATSAPP\"}", 200);
        mvc.perform(get("/api/clientes/buscar/Ruiz")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombres").value("Carlos"));

        int idPasajero = id(enviar("POST", "/api/pasajeros", """
                {"nombres":"Carlos","apellidos":"Ruiz","tipoDocumento":"CC","numeroDocumento":"900800700",
                 "fechaNacimiento":"1985-03-10"}
                """, 200));

        int idViaje = id(enviar("POST", "/api/viajes", """
                {"idCliente":%d,"idAsesor":%d,"tipoVenta":"PAQUETE","destino":"Cancún",
                 "cargoAsesoria":300000,"fechaLimitePago":"%s"}
                """.formatted(idCliente, idUsuario, salida.minusDays(20)), 200));

        // Todavía le falta todo: no se puede confirmar.
        assertThat(enviar("POST", "/api/viajes/" + idViaje + "/confirmar", null, 400))
                .contains("No se puede confirmar").contains("no tiene pasajeros");

        enviar("POST", "/api/viaje-pasajeros", "{\"idViaje\":" + idViaje + ",\"idPasajero\":" + idPasajero + "}", 200);
        mvc.perform(get("/api/viaje-pasajeros/viaje/" + idViaje + "/pasajeros")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numeroDocumento").value("900800700"));
        int idVuelo = id(conPadre("/api/servicios", "idViaje", idViaje, """
                {"tipo":"VUELO","descripcion":"Tiquetes Bogotá - Cancún","precioCliente":2400000,"costoCotizado":2000000}
                """, 200));
        int idIda = id(conPadre("/api/trayectos", "idServicio", idVuelo, "{\"tipo\":\"IDA\"}", 200));
        conPadre("/api/segmentos", "idTrayecto", idIda, """
                {"idAerolinea":2,"numeroVuelo":"CM520","origen":"bog","destino":"pty",
                 "salida":"%sT06:00:00","llegada":"%sT07:30:00"}
                """.formatted(salida, salida), 200);
        conPadre("/api/segmentos", "idTrayecto", idIda, """
                {"idAerolinea":2,"numeroVuelo":"CM316","origen":"PTY","destino":"CUN",
                 "salida":"%sT09:00:00","llegada":"%sT11:30:00"}
                """.formatted(salida, salida), 200);
        int idRegreso = id(conPadre("/api/trayectos", "idServicio", idVuelo, "{\"tipo\":\"REGRESO\"}", 200));
        conPadre("/api/segmentos", "idTrayecto", idRegreso, """
                {"idAerolinea":1,"numeroVuelo":"AV257","origen":"CUN","destino":"BOG",
                 "salida":"%sT15:00:00","llegada":"%sT18:00:00"}
                """.formatted(salida.plusDays(7), salida.plusDays(7)), 200);
        conPadre("/api/servicios", "idViaje", idViaje, """
                {"tipo":"HOTEL","descripcion":"Hotel Riu Cancún","precioCliente":1800000,"costoCotizado":1500000,
                 "fechaInicio":"%sT15:00:00","fechaFin":"%sT12:00:00"}
                """.formatted(salida, salida.plusDays(7)), 200);
        conPadre("/api/servicios", "idViaje", idViaje, """
                {"tipo":"TRASLADO","descripcion":"Aeropuerto - hotel","precioCliente":200000,"costoCotizado":150000,
                 "fechaInicio":"%sT12:00:00"}
                """.formatted(salida), 200);
        // Un hotel sin fecha de ingreso no se acepta.
        assertThat(conPadre("/api/servicios", "idViaje", idViaje, """
                {"tipo":"HOTEL","descripcion":"Sin fecha","precioCliente":1,"costoCotizado":1}
                """, 400)).contains("fechaInicio");
        // Es un paquete y todavía no tiene seguro.
        assertThat(enviar("POST", "/api/viajes/" + idViaje + "/confirmar", null, 400)).contains("seguro");
        conPadre("/api/servicios", "idViaje", idViaje, """
                {"tipo":"SEGURO","descripcion":"Asistencia médica","precioCliente":100000,"costoCotizado":80000}
                """, 200);

        // Confirmar: responde las 8 tareas automáticas.
        mvc.perform(post("/api/viajes/" + idViaje + "/confirmar")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[0].origen").value("AUTOMATICA"));
        mvc.perform(get("/api/viajes/" + idViaje)).andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CONFIRMADO"))
                .andExpect(jsonPath("$.fechaConfirmacion").exists());
        mvc.perform(get("/api/viajes/" + idViaje + "/resumen")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(4800000.0))
                .andExpect(jsonPath("$.saldo").value(4800000.0))
                .andExpect(jsonPath("$.ganancia").value(1070000.0))
                .andExpect(jsonPath("$.estadoMostrado").value("CONFIRMADO"));

        // Abono por todo el saldo: la tarea de cobro se completa sola.
        conPadre("/api/abonos", "idViaje", idViaje,
                "{\"idUsuario\":" + idUsuario + ",\"valor\":4800000,\"medioPago\":\"TRANSFERENCIA\"}", 200);
        mvc.perform(get("/api/tareas/viaje/" + idViaje)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[?(@.estado == 'COMPLETADA')].titulo").value(org.hamcrest.Matchers.hasItem(containsString("Cobrar saldo"))));
        mvc.perform(get("/api/viajes/" + idViaje + "/resumen"))
                .andExpect(jsonPath("$.saldo").value(0.0));

        // Tarea manual y tablero.
        int idTarea = id(enviar("POST", "/api/tareas", """
                {"titulo":"Llamar a Carlos por el pasaporte","venceEn":"%sT10:00:00","idResponsable":%d,"idViaje":%d}
                """.formatted(LocalDate.now(), idUsuario, idViaje), 200));
        mvc.perform(get("/api/tareas/tablero")).andExpect(status().isOk())
                .andExpect(jsonPath("$.tareasDeHoy").isArray())
                .andExpect(jsonPath("$.saldosPendientes").isArray());
        enviar("POST", "/api/tareas/" + idTarea + "/completar", "{\"completadaPor\":" + idUsuario + "}", 200);
        mvc.perform(get("/api/tareas/estado/PENDIENTE")).andExpect(status().isOk());

        // Lo que no existe responde 404.
        mvc.perform(get("/api/viajes/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/clientes/999999")).andExpect(status().isNotFound());
    }

    @Test
    void swaggerDocumentaLosEndpointsYLosCatalogosVienenCargados() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/usuarios/login")))
                .andExpect(content().string(containsString("/api/usuarios/registro")))
                .andExpect(content().string(containsString("/api/viajes/{id}/confirmar")))
                .andExpect(content().string(containsString("/api/abonos")))
                .andExpect(content().string(containsString("/api/segmentos")))
                .andExpect(content().string(containsString("/api/tareas/tablero")));
        mvc.perform(get("/api/reglas-tarea")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(6));
        mvc.perform(get("/api/aeropuertos")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(21));
        mvc.perform(get("/api/aerolineas")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Avianca"))
                .andExpect(jsonPath("$[1].nombre").value("Copa Airlines"));
        mvc.perform(get("/api/proveedores")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        // Los catálogos se pueden editar; una unidad que no existe se rechaza y un id que no existe da 404.
        enviar("PUT", "/api/aerolineas/1", "{\"nombre\":\"Avianca\",\"codigoIata\":\"AV\",\"horasCheckin\":48}", 200);
        assertThat(enviar("PUT", "/api/reglas-tarea/3", "{\"desplazamiento\":-3,\"unidad\":\"SEMANAS\"}", 400)).contains("unidad");
        enviar("PUT", "/api/reglas-tarea/999", "{\"desplazamiento\":-3,\"unidad\":\"DIAS\"}", 404);
    }
}
