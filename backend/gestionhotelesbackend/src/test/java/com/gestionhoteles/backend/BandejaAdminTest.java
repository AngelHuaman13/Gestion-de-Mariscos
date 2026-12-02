package com.gestionhoteles.backend;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Bandeja de entrada del administrador (issue #37): los mensajes de Contacto y las
 * reservas de mesa se guardan y el administrador los revisa. Usa H2 en memoria,
 * así la prueba no necesita MySQL.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:bandeja;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
@AutoConfigureMockMvc
@Transactional
class BandejaAdminTest {

    @Autowired
    private MockMvc mvc;

    private MockHttpSession sesionAdmin() {
        MockHttpSession sesion = new MockHttpSession();
        sesion.setAttribute("admin", true);
        return sesion;
    }

    @Test
    void sinSesionDeAdminNoSePuedeVerLaBandeja() throws Exception {
        mvc.perform(get("/api/admin/bandeja/mensajes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/bandeja/reservas")).andExpect(status().isUnauthorized());
        mvc.perform(get("/admin/bandeja")).andExpect(redirectedUrl("/login"));
    }

    @Test
    void elAdminAbreLaPaginaDeLaBandeja() throws Exception {
        mvc.perform(get("/admin/bandeja").session(sesionAdmin()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-bandeja"));
    }

    @Test
    void elMensajeDeContactoLlegaSinLeerYSePuedeMarcarYEliminar() throws Exception {
        String creado = mvc.perform(post("/api/contacto").contentType(APPLICATION_JSON).content("""
                        {"nombre": "Lucía Prueba", "email": "lucia@example.com",
                         "asunto": "Delivery a Surco", "mensaje": "¿Llegan hasta Surco?", "leido": true}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.leido").value(false))
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(creado, "$.idMensaje");
        MockHttpSession admin = sesionAdmin();

        mvc.perform(get("/api/admin/bandeja/resumen").session(admin))
                .andExpect(jsonPath("$.mensajesNoLeidos").value(1));
        mvc.perform(get("/api/admin/bandeja/mensajes").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].asunto").value("Delivery a Surco"))
                .andExpect(jsonPath("$[0].leido").value(false));

        mvc.perform(patch("/api/admin/bandeja/mensajes/{id}", id).session(admin)
                        .contentType(APPLICATION_JSON).content("{\"leido\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leido").value(true));
        mvc.perform(get("/api/admin/bandeja/resumen").session(admin))
                .andExpect(jsonPath("$.mensajesNoLeidos").value(0));

        mvc.perform(delete("/api/admin/bandeja/mensajes/{id}", id).session(admin))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/admin/bandeja/mensajes/{id}", id).session(admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void laReservaDeMesaLlegaPendienteYElAdminLaConfirma() throws Exception {
        String visita = LocalDateTime.now().plusDays(3).withHour(19).withMinute(30).withSecond(0).withNano(0).toString();
        String creada = mvc.perform(post("/api/reservas").contentType(APPLICATION_JSON).content("""
                        {"nombre": "Carlos Prueba", "telefono": "987654321",
                         "fechaHora": "%s", "personas": 4, "comentario": "Cumpleaños"}
                        """.formatted(visita)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(creada, "$.idReserva");
        MockHttpSession admin = sesionAdmin();

        mvc.perform(get("/api/admin/bandeja/reservas").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("Pendiente de confirmación"));
        mvc.perform(get("/api/admin/bandeja/resumen").session(admin))
                .andExpect(jsonPath("$.reservasPendientes").value(1));

        mvc.perform(patch("/api/admin/bandeja/reservas/{id}", id).session(admin)
                        .contentType(APPLICATION_JSON).content("{\"estado\": \"Confirmada\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Confirmada"));
        mvc.perform(get("/api/admin/bandeja/resumen").session(admin))
                .andExpect(jsonPath("$.reservasPendientes").value(0));

        mvc.perform(patch("/api/admin/bandeja/reservas/{id}", id).session(admin)
                        .contentType(APPLICATION_JSON).content("{\"estado\": \"Lista\"}"))
                .andExpect(status().isBadRequest());
    }
}
