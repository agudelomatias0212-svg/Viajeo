package com.viajeo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.viajeo.repository.UsuarioRepository;

/** Bloque 2: registro, login con contraseña cifrada, token y roles. */
@SpringBootTest
@AutoConfigureMockMvc
class AuthFlujoTest {

    private static final String ADMIN_EMAIL = "admin@viajeo.test";
    private static final String ADMIN_CLAVE = "clave-de-prueba-123";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UsuarioRepository usuarioRepo;

    @Test
    void flujoCompleto_registro_activacion_login_y_roles() throws Exception {
        // 1. Registro: aunque el cliente envíe rol ADMINISTRADOR, queda como ASESOR inactivo.
        String registro = mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombres":"Ema","apellidos":"Castaño","email":"Ema@Viajeo.test",
                                 "contrasena":"clave-segura-1","rol":"ADMINISTRADOR","activo":true}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("ASESOR"))
                .andExpect(jsonPath("$.activo").value(false))
                .andExpect(jsonPath("$.email").value("ema@viajeo.test"))
                .andExpect(jsonPath("$.contrasena").doesNotExist())
                .andExpect(content().string(not(containsString("clave-segura-1"))))
                .andReturn().getResponse().getContentAsString();
        long emaId = json.readTree(registro).get("id").asLong();

        // La contraseña quedó cifrada con bcrypt en la base de datos.
        assertThat(usuarioRepo.findById(emaId).orElseThrow().getContrasena()).startsWith("$2").hasSize(60);

        // 2. Todavía no puede entrar: cuenta pendiente de activación.
        login("ema@viajeo.test", "clave-segura-1")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("CUENTA_PENDIENTE"));

        // 3. El administrador inicia sesión y lo activa.
        String tokenAdmin = token(ADMIN_EMAIL, ADMIN_CLAVE);
        mvc.perform(get("/api/usuarios").param("activo", "false").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email", hasItem("ema@viajeo.test")))
                .andExpect(content().string(not(containsString("contrasena"))));
        mvc.perform(patch("/api/usuarios/" + emaId + "/activar").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(true));

        // 4. Ahora sí entra y recibe su token.
        String tokenEma = token("ema@viajeo.test", "clave-segura-1");
        mvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer " + tokenEma))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ASESOR"));

        // 5. Un asesor no puede usar los endpoints de administrador.
        mvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + tokenEma))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("SIN_PERMISO"));
        mvc.perform(patch("/api/usuarios/" + emaId + "/rol").header("Authorization", "Bearer " + tokenEma)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rol\":\"ADMINISTRADOR\"}"))
                .andExpect(status().isForbidden());

        // 6. Si el administrador lo desactiva, su token deja de servir de inmediato.
        mvc.perform(patch("/api/usuarios/" + emaId + "/desactivar").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk());
        mvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer " + tokenEma))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("SESION_INVALIDA"));
    }

    @Test
    void loginRespondeIgualSiElUsuarioNoExisteOSiLaClaveEsIncorrecta() throws Exception {
        String claveMala = login(ADMIN_EMAIL, "clave-incorrecta")
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String noExiste = login("nadie@viajeo.test", "clave-incorrecta")
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        JsonNode a = json.readTree(claveMala);
        JsonNode b = json.readTree(noExiste);
        assertThat(a.get("codigo").asText()).isEqualTo("CREDENCIALES_INVALIDAS").isEqualTo(b.get("codigo").asText());
        assertThat(a.get("mensaje").asText()).isEqualTo(b.get("mensaje").asText());
    }

    @Test
    void sinTokenOConTokenInvalidoResponde401() throws Exception {
        mvc.perform(get("/api/clientes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("TOKEN_FALTANTE"))
                .andExpect(jsonPath("$.fecha").exists());
        mvc.perform(get("/api/clientes").header("Authorization", "Bearer esto.no.es-un-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("TOKEN_INVALIDO"));
    }

    @Test
    void registroValidaDatosYNoPermiteEmailRepetido() throws Exception {
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombres\":\"\",\"apellidos\":\"X\",\"email\":\"no-es-email\",\"contrasena\":\"corta\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"))
                .andExpect(jsonPath("$.detalles.length()").value(3));

        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombres\":\"Otro\",\"apellidos\":\"Admin\",\"email\":\"ADMIN@viajeo.test\",\"contrasena\":\"clave-segura-2\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EMAIL_DUPLICADO"));
    }

    @Test
    void elUltimoAdministradorNoSePuedeDesactivarNiDegradar() throws Exception {
        String tokenAdmin = token(ADMIN_EMAIL, ADMIN_CLAVE);
        long adminId = usuarioRepo.findByEmail(ADMIN_EMAIL).orElseThrow().getId();

        mvc.perform(patch("/api/usuarios/" + adminId + "/desactivar").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("AUTO_DESACTIVACION"));
        mvc.perform(patch("/api/usuarios/" + adminId + "/rol").header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rol\":\"ASESOR\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("ULTIMO_ADMINISTRADOR"));
    }

    @Test
    void swaggerEsPublicoYDocumentaLosEndpoints() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/auth/login")))
                .andExpect(content().string(containsString("/api/viajes/{id}/confirmar")))
                .andExpect(content().string(containsString("bearerAuth")));
    }

    private org.springframework.test.web.servlet.ResultActions login(String email, String clave) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("email", email, "contrasena", clave))));
    }

    private String token(String email, String clave) throws Exception {
        String respuesta = login(email, clave).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(respuesta).get("token").asText();
    }
}
