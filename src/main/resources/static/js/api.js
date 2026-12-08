// Viajeo — conexión con el backend y funciones que comparten todas las pantallas.
// Las páginas y la API salen de la misma dirección (http://localhost:8080),
// por eso las rutas empiezan en /api y no hace falta configurar nada más.

const API = "/api";

// ---------- Llamadas al backend ----------

// Hace la petición y devuelve los datos. Si el backend responde con error
// (400, 401, 404...) lanza un Error con el texto que envió el controller.
async function pedir(metodo, ruta, cuerpo) {
    const opciones = { method: metodo, headers: {} };
    if (cuerpo !== undefined) {
        opciones.headers["Content-Type"] = "application/json";
        opciones.body = JSON.stringify(cuerpo);
    }
    const respuesta = await fetch(API + ruta, opciones);
    const texto = await respuesta.text();
    if (!respuesta.ok) {
        if (respuesta.status === 404 && texto === "") {
            throw new Error("No se encontró lo que se buscaba");
        }
        throw new Error(texto || "Error " + respuesta.status);
    }
    if (texto === "") {
        return null;
    }
    try {
        return JSON.parse(texto);
    } catch (error) {
        return texto; // algunas respuestas son texto, no JSON
    }
}

function obtener(ruta) { return pedir("GET", ruta); }
function crear(ruta, cuerpo) { return pedir("POST", ruta, cuerpo); }
function actualizar(ruta, cuerpo) { return pedir("PUT", ruta, cuerpo); }
function eliminar(ruta) { return pedir("DELETE", ruta); }

// ---------- Sesión ----------
// El backend no usa token: el login responde id, email y rol, y aquí se guardan
// en el navegador para saber quién entró.

function usuarioActual() {
    const guardado = localStorage.getItem("viajeoUsuario");
    return guardado ? JSON.parse(guardado) : null;
}

function guardarSesion(usuario) {
    localStorage.setItem("viajeoUsuario", JSON.stringify(usuario));
}

function cerrarSesion() {
    localStorage.removeItem("viajeoUsuario");
    location.href = "index.html";
}

// Si nadie ha iniciado sesión, vuelve al login.
function exigirSesion() {
    const usuario = usuarioActual();
    if (!usuario) {
        location.href = "index.html";
    }
    return usuario;
}

// ---------- Barra de navegación ----------

function pintarBarra(activa) {
    const usuario = exigirSesion();
    if (!usuario) {
        return null;
    }
    const enlaces = [
        ["inicio", "Inicio", "inicio.html"],
        ["clientes", "Clientes", "clientes.html"],
        ["viajes", "Viajes", "viajes.html"],
        ["tareas", "Tareas", "tareas.html"]
    ];
    let menu = "";
    for (const [clave, nombre, pagina] of enlaces) {
        menu += `<a href="${pagina}" class="${clave === activa ? "activo" : ""}">${nombre}</a>`;
    }
    const nombre = usuario.nombres ? usuario.nombres : usuario.email;
    document.getElementById("barra").innerHTML = `
        <a class="logo" href="inicio.html">VIAJEO</a>
        <nav class="menu">${menu}</nav>
        <div class="usuario">
            <div class="avatar"></div>
            <span>${esc(nombre)} · ${esc(nombreRol(usuario.rol))}</span>
            <button type="button" onclick="cerrarSesion()">Cerrar sesión</button>
        </div>`;
    return usuario;
}

// ---------- Texto y formatos ----------

// Evita que un dato escrito por el usuario se interprete como HTML.
function esc(valor) {
    if (valor === null || valor === undefined) {
        return "";
    }
    return String(valor)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#39;");
}

function pesos(valor) {
    return "$" + Math.round(valor || 0).toLocaleString("es-CO");
}

function dosDigitos(numero) {
    return String(numero).padStart(2, "0");
}

// "2027-03-10T08:00:00" -> "10/03/2027"
function fecha(texto) {
    if (!texto) {
        return "—";
    }
    const f = new Date(texto);
    return dosDigitos(f.getDate()) + "/" + dosDigitos(f.getMonth() + 1) + "/" + f.getFullYear();
}

// "2027-03-10T08:00:00" -> "10/03/2027 08:00"
function fechaHora(texto) {
    if (!texto) {
        return "—";
    }
    const f = new Date(texto);
    return fecha(texto) + " " + dosDigitos(f.getHours()) + ":" + dosDigitos(f.getMinutes());
}

// Convierte el valor de un <input type="datetime-local"> al formato del backend.
function paraBackend(valor) {
    if (!valor) {
        return null;
    }
    return valor.length === 16 ? valor + ":00" : valor;
}

// Convierte una fecha del backend al valor de un <input type="datetime-local">.
function paraCampo(texto) {
    return texto ? texto.substring(0, 16) : "";
}

function nombreCompleto(persona) {
    return persona ? persona.nombres + " " + persona.apellidos : "—";
}

function nombreRol(rol) {
    return rol === "ADMINISTRADOR" ? "Administrador" : "Asesor";
}

function nombreTipoVenta(tipo) {
    const nombres = {
        PAQUETE: "Paquete",
        SOLO_TIQUETE: "Solo tiquete aéreo",
        SOLO_HOTEL: "Solo hotel",
        OTRO: "Otro servicio"
    };
    return nombres[tipo] || tipo;
}

function nombreTipoServicio(tipo) {
    const nombres = { VUELO: "Vuelo", HOTEL: "Hotel", TRASLADO: "Traslado", SEGURO: "Seguro", OTRO: "Otro" };
    return nombres[tipo] || tipo;
}

// Etiqueta de estado de un viaje, con el estilo del mockup.
function pastillaViaje(estado) {
    if (estado === "CONFIRMADO") {
        return '<span class="pastilla llena">Confirmado</span>';
    }
    if (estado === "CANCELADO") {
        return '<span class="pastilla gris">Cancelado</span>';
    }
    return '<span class="pastilla">Cotizado</span>';
}

function pastillaTarea(estado) {
    if (estado === "COMPLETADA") {
        return '<span class="pastilla llena">Completada</span>';
    }
    if (estado === "CANCELADA") {
        return '<span class="pastilla gris">Cancelada</span>';
    }
    return '<span class="pastilla">Pendiente</span>';
}

// El título de la tarea llega como "Hacer check-in: Avianca — Cliente"; aquí se quita el cliente.
function tituloTarea(tarea) {
    return tarea.titulo.split(" — ")[0];
}

// Clasifica una tarea pendiente según su vencimiento: "vencida", "hoy" o "proxima".
function momentoTarea(tarea) {
    const vence = new Date(tarea.venceEn);
    const inicioHoy = new Date();
    inicioHoy.setHours(0, 0, 0, 0);
    const inicioManana = new Date(inicioHoy);
    inicioManana.setDate(inicioManana.getDate() + 1);
    if (vence < inicioHoy) {
        return "vencida";
    }
    if (vence < inicioManana) {
        return "hoy";
    }
    return "proxima";
}

// Convierte una lista en un objeto para buscar por id: { 1: {...}, 2: {...} }
function porId(lista) {
    const mapa = {};
    for (const elemento of lista) {
        mapa[elemento.id] = elemento;
    }
    return mapa;
}

// Lee un parámetro de la dirección: viaje.html?id=3 -> parametro("id") es "3"
function parametro(nombre) {
    return new URLSearchParams(location.search).get(nombre);
}

// Muestra un mensaje en la caja con id "mensaje" (error o confirmación).
function mostrarMensaje(texto, esError) {
    const caja = document.getElementById("mensaje");
    caja.textContent = texto;
    caja.className = esError ? "mensaje error" : "mensaje";
}

function ocultarMensaje() {
    document.getElementById("mensaje").className = "oculto";
}
