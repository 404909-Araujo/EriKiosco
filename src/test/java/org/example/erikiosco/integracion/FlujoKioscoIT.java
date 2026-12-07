package org.example.erikiosco.integracion;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Un día de kiosco de punta a punta, por HTTP y contra SQL Server:
 * alta de datos, compra a proveedor, caja, ventas, anulación, reportes y cierre con arqueo.
 * Los pasos dependen del anterior, por eso van ordenados.
 */
@PruebaIntegracion
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FlujoKioscoIT {

    @Autowired
    MockMvc mvc;

    static String tokenAdmin;
    static String tokenCajero;
    static long proveedorId;
    static long alfajorId;
    static long gaseosaId;
    static long ventaEfectivoId;
    static long promocionId;
    static long ventaPromoId;

    // ---------- autenticación ----------

    @Test
    @Order(0)
    void estadoDelSistema_okSinToken() throws Exception {
        mvc.perform(get("/estado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ok"))
                .andExpect(jsonPath("$.baseDeDatos").value("ok"));
    }

    @Test
    @Order(1)
    void sinTokenNoSePuedeUsarLaApi() throws Exception {
        mvc.perform(get("/productos"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @Order(2)
    void loginConContrasenaIncorrecta_401() throws Exception {
        mvc.perform(json(post("/usuarios/login"), """
                        {"nombre":"admin","contrasena":"incorrecta"}"""))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Usuario o contraseña incorrectos"));
    }

    @Test
    @Order(3)
    void elAdminInicialPuedeLoguearse() throws Exception {
        tokenAdmin = login(PruebaIntegracion.ADMIN, PruebaIntegracion.ADMIN_CONTRASENA);
    }

    @Test
    @Order(4)
    void muchosIntentosFallidos_bloqueanElUsuario_429() throws Exception {
        String malo = """
                {"nombre":"intruso","contrasena":"probando-123"}""";
        for (int i = 0; i < 5; i++) {
            mvc.perform(json(post("/usuarios/login"), malo)).andExpect(status().isUnauthorized());
        }
        mvc.perform(json(post("/usuarios/login"), malo))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.mensaje", containsString("Demasiados intentos")));
    }

    // ---------- alta de datos (ADMIN) ----------

    @Test
    @Order(10)
    void adminCreaCajeroProveedorYProductos() throws Exception {
        crear(tokenAdmin, "/usuarios", """
                {"nombre":"cajero","rol":"CAJERO","contrasena":"cajero-123"}""");
        tokenCajero = login("cajero", "cajero-123");

        proveedorId = crear(tokenAdmin, "/proveedores", """
                {"nombre":"Distribuidora Sur","telefono":"3515550000","email":"ventas@sur.com"}""");

        alfajorId = crear(tokenAdmin, "/productos", """
                {"nombre":"Alfajor","categoria":"Golosinas","codigoBarras":"7790001","precio":850,
                 "stockActual":0,"stockMinimo":5,"idProveedor":%d}""".formatted(proveedorId));
        gaseosaId = crear(tokenAdmin, "/productos", """
                {"nombre":"Gaseosa 500ml","categoria":"Bebidas","precio":1500,
                 "stockActual":2,"stockMinimo":3,"idProveedor":%d}""".formatted(proveedorId));
    }

    @Test
    @Order(11)
    void codigoDeBarrasRepetido_409() throws Exception {
        mvc.perform(json(con(tokenAdmin, post("/productos")), """
                        {"nombre":"Otro","categoria":"X","codigoBarras":"7790001","precio":1,
                         "stockActual":0,"stockMinimo":0,"idProveedor":%d}""".formatted(proveedorId)))
                .andExpect(status().isConflict());
    }

    @Test
    @Order(12)
    void elCajeroNoPuedeAdministrar_403() throws Exception {
        mvc.perform(json(con(tokenCajero, post("/productos")), """
                        {"nombre":"X","categoria":"X","precio":1,"stockActual":0,"stockMinimo":0,"idProveedor":%d}"""
                        .formatted(proveedorId)))
                .andExpect(status().isForbidden());
        mvc.perform(con(tokenCajero, get("/usuarios"))).andExpect(status().isForbidden());
        mvc.perform(con(tokenCajero, get("/reportes/ventas"))).andExpect(status().isForbidden());
    }

    @Test
    @Order(13)
    void datosInvalidos_400ConDetallePorCampo() throws Exception {
        mvc.perform(json(con(tokenAdmin, post("/productos")), """
                        {"nombre":"","precio":-5}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists())
                .andExpect(jsonPath("$.errores.precio").exists())
                .andExpect(jsonPath("$.errores.idProveedor").exists());
    }

    @Test
    @Order(14)
    void listadosConYSinFiltros() throws Exception {
        mvc.perform(con(tokenCajero, get("/productos"))).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(con(tokenCajero, get("/productos?soloActivos=true"))).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(con(tokenCajero, get("/productos?buscar=alfa"))).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(con(tokenCajero, get("/productos?buscar=bebidas&soloActivos=true"))).andExpect(jsonPath("$", hasSize(1)));

        String sinFiltros = """
                {"porcentaje":10,"redondeo":"NINGUNO"}""";
        String porProveedor = """
                {"porcentaje":10,"redondeo":"NINGUNO","idProveedor":%d}""".formatted(proveedorId);
        String porProveedorInexistente = """
                {"porcentaje":10,"redondeo":"NINGUNO","idProveedor":999999}""";
        mvc.perform(json(con(tokenAdmin, post("/productos/precios/vista-previa")), sinFiltros)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(json(con(tokenAdmin, post("/productos/precios/vista-previa")), porProveedor)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(json(con(tokenAdmin, post("/productos/precios/vista-previa")), porProveedorInexistente)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));

        for (String url : List.of("/proveedores", "/ventas", "/compras", "/promociones", "/caja", "/reportes/ventas",
                "/reportes/gastos", "/reportes/productos-mas-vendidos", "/ajustes-stock", "/usuarios", "/auditoria", "/backups", "/backups/disponible")) {
            mvc.perform(con(tokenAdmin, get(url))).andExpect(status().isOk());
        }
    }

    // ---------- compra a proveedor ----------

    @Test
    @Order(20)
    void compraSumaStock() throws Exception {
        mvc.perform(json(con(tokenCajero, post("/compras")), """
                        {"proveedorId":%d,"formaPago":"OTRO","items":[{"productoId":%d,"cantidad":20,"precioUnitario":500}]}"""
                        .formatted(proveedorId, alfajorId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(10000.00))
                .andExpect(jsonPath("$.usuarioNombre").value("cajero"));

        stockDe(alfajorId, 20);
        // la compra deja como costo del producto lo que se pagó
        mvc.perform(con(tokenAdmin, get("/productos/" + alfajorId))).andExpect(jsonPath("$.costo").value(500.00));
    }

    // ---------- caja y ventas ----------

    @Test
    @Order(30)
    void sinCajaAbiertaNoSeVende_409() throws Exception {
        mvc.perform(json(con(tokenCajero, post("/ventas")), venta("EFECTIVO", alfajorId, 1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje", containsString("caja abierta")));
    }

    @Test
    @Order(31)
    void abrirCaja() throws Exception {
        mvc.perform(json(con(tokenCajero, post("/caja/abrir")), """
                        {"montoInicial":5000}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.abierta").value(true));

        mvc.perform(json(con(tokenCajero, post("/caja/abrir")), """
                        {"montoInicial":1}"""))
                .andExpect(status().isConflict());
    }

    @Test
    @Order(32)
    void ventaCalculaTotalConPrecioDeLaBaseYDescuentaStock() throws Exception {
        String respuesta = mvc.perform(json(con(tokenCajero, post("/ventas")), venta("EFECTIVO", alfajorId, 4)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(3400.00)) // 4 x 850
                .andExpect(jsonPath("$.items[0].precioUnitario").value(850.00))
                .andExpect(jsonPath("$.cajaId").isNumber())
                .andReturn().getResponse().getContentAsString();
        ventaEfectivoId = ((Number) JsonPath.read(respuesta, "$.id")).longValue();

        mvc.perform(json(con(tokenCajero, post("/ventas")), venta("DEBITO", gaseosaId, 2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(3000.00));

        stockDe(alfajorId, 16);
        stockDe(gaseosaId, 0);
    }

    @Test
    @Order(33)
    void ventaConUnProductoSinStock_noTocaNingunStock() throws Exception {
        // el primer renglón tiene stock, el segundo no: la transacción entera tiene que deshacerse
        mvc.perform(json(con(tokenCajero, post("/ventas")), """
                        {"metodoPago":"EFECTIVO","items":[
                          {"productoId":%d,"cantidad":1},
                          {"productoId":%d,"cantidad":1}]}""".formatted(alfajorId, gaseosaId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje", containsString("Stock insuficiente")));

        stockDe(alfajorId, 16);
    }

    @Test
    @Order(34)
    void productosConStockBajo() throws Exception {
        mvc.perform(con(tokenCajero, get("/productos/stock-bajo")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombre", contains("Gaseosa 500ml")));
    }

    @Test
    @Order(35)
    void soloElAdminAnulaYElStockVuelve() throws Exception {
        mvc.perform(con(tokenCajero, patch("/ventas/" + ventaEfectivoId + "/anular")))
                .andExpect(status().isForbidden());

        mvc.perform(con(tokenAdmin, patch("/ventas/" + ventaEfectivoId + "/anular")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
        stockDe(alfajorId, 20);

        mvc.perform(con(tokenAdmin, patch("/ventas/" + ventaEfectivoId + "/anular")))
                .andExpect(status().isConflict());
    }

    @Test
    @Order(36)
    void otraVentaEnEfectivo() throws Exception {
        mvc.perform(json(con(tokenCajero, post("/ventas")), venta("EFECTIVO", alfajorId, 1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(850.00));
    }

    // ---------- reportes y cierre ----------

    @Test
    @Order(40)
    void reporteDeVentasNoCuentaLasAnuladas() throws Exception {
        mvc.perform(con(tokenAdmin, get("/reportes/ventas")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidadVentas").value(2))
                .andExpect(jsonPath("$.total").value(3850.00)) // 3000 débito + 850 efectivo
                .andExpect(jsonPath("$.porMetodoPago", hasSize(2)))
                .andExpect(jsonPath("$.porDia", hasSize(1)))
                // ganancia: el alfajor costó 500 (la compra) y se vendió a 850; la gaseosa no tiene costo cargado
                .andExpect(jsonPath("$.costo").value(500.00))
                .andExpect(jsonPath("$.ganancia").value(350.00))
                .andExpect(jsonPath("$.margen").value(0.4118))
                .andExpect(jsonPath("$.ventasSinCosto").value(3000.00));

        mvc.perform(con(tokenAdmin, get("/reportes/productos-mas-vendidos")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Gaseosa 500ml"))
                .andExpect(jsonPath("$[0].cantidad").value(2.00))
                .andExpect(jsonPath("$[0].ganancia").value(nullValue()))
                .andExpect(jsonPath("$[1].nombre").value("Alfajor"))
                .andExpect(jsonPath("$[1].ganancia").value(350.00));

        // la compra del día se ve como gasto, aunque no haya salido de la caja
        mvc.perform(con(tokenAdmin, get("/reportes/gastos")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidadCompras").value(1))
                .andExpect(jsonPath("$.totalCompras").value(10000.00))
                .andExpect(jsonPath("$.comprasConCaja").value(0.00))
                .andExpect(jsonPath("$.comprasSinCaja").value(10000.00))
                .andExpect(jsonPath("$.otrosEgresosCaja").value(0.00))
                .andExpect(jsonPath("$.totalSalidas").value(10000.00))
                .andExpect(jsonPath("$.porProveedor", hasSize(1)))
                .andExpect(jsonPath("$.porProveedor[0].total").value(10000.00));
    }

    @Test
    @Order(41)
    void cerrarCajaConArqueo() throws Exception {
        mvc.perform(con(tokenCajero, get("/caja/actual")))
                .andExpect(jsonPath("$.efectivoEsperado").value(5850.00)); // 5000 inicial + 850 efectivo

        mvc.perform(json(con(tokenCajero, post("/caja/cerrar")), """
                        {"efectivoContado":5800,"observaciones":"faltan 50"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.abierta").value(false))
                .andExpect(jsonPath("$.diferencia").value(-50.00))
                .andExpect(jsonPath("$.totalVentas").value(3850.00));

        mvc.perform(con(tokenCajero, get("/caja/actual"))).andExpect(status().isNotFound());
        mvc.perform(con(tokenAdmin, get("/caja")))
                .andExpect(jsonPath("$.contenido", hasSize(1)))
                .andExpect(jsonPath("$.totalElementos").value(1));
        mvc.perform(con(tokenAdmin, get("/caja?tamano=500"))).andExpect(status().isConflict());
    }

    // ---------- usuarios ----------

    @Test
    @Order(50)
    void cambioDeContrasenaYUltimoAdmin() throws Exception {
        mvc.perform(json(con(tokenCajero, put("/usuarios/me/contrasena")), """
                        {"contrasenaActual":"cajero-123","contrasenaNueva":"otra-clave-1"}"""))
                .andExpect(status().isNoContent());
        login("cajero", "otra-clave-1");

        long adminId = ((Number) JsonPath.read(
                mvc.perform(con(tokenAdmin, get("/usuarios/me"))).andReturn().getResponse().getContentAsString(),
                "$.id")).longValue();
        mvc.perform(con(tokenAdmin, patch("/usuarios/" + adminId + "/desactivar")))
                .andExpect(status().isConflict());
    }

    // ---------- promociones (a esta altura: 19 alfajores, 0 gaseosas, caja cerrada) ----------

    @Test
    @Order(60)
    void adminCreaUnaPromocion() throws Exception {
        mvc.perform(json(con(tokenCajero, post("/compras")), """
                        {"proveedorId":%d,"formaPago":"OTRO","items":[{"productoId":%d,"cantidad":10,"precioUnitario":900}]}"""
                        .formatted(proveedorId, gaseosaId)))
                .andExpect(status().isCreated());

        String merienda = """
                {"nombre":"Merienda","precio":2500,"items":[
                  {"productoId":%d,"cantidad":2},{"productoId":%d,"cantidad":1}]}""".formatted(alfajorId, gaseosaId);

        mvc.perform(json(con(tokenCajero, post("/promociones")), merienda)).andExpect(status().isForbidden());

        String respuesta = mvc.perform(json(con(tokenAdmin, post("/promociones")), merienda))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.precioRegular").value(3200.00)) // 2 x 850 + 1500
                .andExpect(jsonPath("$.ahorro").value(700.00))
                .andExpect(jsonPath("$.disponibles").value(9))         // la limitan los alfajores: 19 / 2
                .andExpect(jsonPath("$.vigente").value(true))
                .andReturn().getResponse().getContentAsString();
        promocionId = ((Number) JsonPath.read(respuesta, "$.id")).longValue();

        mvc.perform(json(con(tokenAdmin, post("/promociones")), merienda)).andExpect(status().isConflict()); // nombre repetido
        mvc.perform(con(tokenCajero, get("/promociones?soloVigentes=true"))).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @Order(61)
    void venderPromocionDescuentaElStockDeSusProductos() throws Exception {
        mvc.perform(json(con(tokenCajero, post("/caja/abrir")), """
                        {"montoInicial":0}"""))
                .andExpect(status().isCreated());

        String respuesta = mvc.perform(json(con(tokenCajero, post("/ventas")), ventaDePromo(2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(5000.00)) // 2 x 2500
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[*].promocionNombre", everyItem(is("Merienda"))))
                .andReturn().getResponse().getContentAsString();
        ventaPromoId = ((Number) JsonPath.read(respuesta, "$.id")).longValue();
        // los renglones suman exactamente el precio promocional
        List<Number> subtotales = JsonPath.read(respuesta, "$.items[*].subtotal");
        org.junit.jupiter.api.Assertions.assertEquals(5000.0, subtotales.stream().mapToDouble(Number::doubleValue).sum(), 0.001);

        stockDe(alfajorId, 15);
        stockDe(gaseosaId, 8);
    }

    @Test
    @Order(62)
    void promocionSinStock_noSeVendeNiTocaElStock() throws Exception {
        mvc.perform(json(con(tokenCajero, post("/ventas")), ventaDePromo(100)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje", containsString("Stock insuficiente")));
        stockDe(alfajorId, 15);
        stockDe(gaseosaId, 8);

        mvc.perform(json(con(tokenCajero, post("/ventas")), """
                        {"metodoPago":"QR"}"""))
                .andExpect(status().isBadRequest()); // ni productos ni promociones
    }

    @Test
    @Order(63)
    void promocionDesactivada_noSeVende() throws Exception {
        mvc.perform(con(tokenAdmin, patch("/promociones/" + promocionId + "/desactivar"))).andExpect(status().isNoContent());

        mvc.perform(json(con(tokenCajero, post("/ventas")), ventaDePromo(1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje", containsString("no está vigente")));
        mvc.perform(con(tokenCajero, get("/promociones?soloVigentes=true"))).andExpect(jsonPath("$", hasSize(0)));

        mvc.perform(con(tokenAdmin, patch("/promociones/" + promocionId + "/activar"))).andExpect(status().isNoContent());
    }

    @Test
    @Order(64)
    void anularVentaConPromocionDevuelveElStock_yCierreDeCaja() throws Exception {
        mvc.perform(con(tokenAdmin, patch("/ventas/" + ventaPromoId + "/anular"))).andExpect(status().isOk());
        stockDe(alfajorId, 19);
        stockDe(gaseosaId, 10);

        mvc.perform(json(con(tokenCajero, post("/caja/cerrar")), """
                        {"efectivoContado":0}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diferencia").value(0.00));
    }

    @Test
    @Order(65)
    void editarPromocion_cambiaSusProductos() throws Exception {
        mvc.perform(json(con(tokenAdmin, put("/promociones/" + promocionId)), """
                        {"nombre":"Merienda","precio":2000,"fechaHasta":"2000-01-01","items":[{"productoId":%d,"cantidad":3}]}"""
                        .formatted(alfajorId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.precioRegular").value(2550.00)) // 3 x 850
                .andExpect(jsonPath("$.vigente").value(false));        // venció en el 2000
    }

    // ---------- corrección de un arqueo ya cerrado ----------

    @Test
    @Order(70)
    void adminCorrigeElArqueoDeUnaCajaCerrada() throws Exception {
        // la primera caja del día se cerró con $50 de menos (esperado 5850, contado 5800)
        String historial = mvc.perform(con(tokenAdmin, get("/caja"))).andReturn().getResponse().getContentAsString();
        List<Number> ids = JsonPath.read(historial, "$.contenido[?(@.observaciones == \"faltan 50\")].id");
        long cajaId = ids.get(0).longValue();
        String correccion = """
                {"efectivoContado":5850,"observaciones":"aparecieron los $50 en el recuento"}""";

        mvc.perform(json(con(tokenCajero, put("/caja/" + cajaId + "/arqueo")), correccion))
                .andExpect(status().isForbidden());

        mvc.perform(json(con(tokenAdmin, put("/caja/" + cajaId + "/arqueo")), correccion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.efectivoContado").value(5850.00))
                .andExpect(jsonPath("$.diferencia").value(0.00))
                .andExpect(jsonPath("$.observaciones").value("aparecieron los $50 en el recuento"))
                .andExpect(jsonPath("$.abierta").value(false));

        mvc.perform(json(con(tokenAdmin, put("/caja/999999/arqueo")), correccion)).andExpect(status().isNotFound());
    }

    // ---------- actualización masiva de precios ----------

    @Test
    @Order(80)
    void aumentoDePreciosPorCategoria_conVistaPreviaYAplicar() throws Exception {
        String vistaPrevia = """
                {"porcentaje":10,"redondeo":"DIEZ","categoria":"golosinas"}""";

        mvc.perform(json(con(tokenCajero, post("/productos/precios/vista-previa")), vistaPrevia))
                .andExpect(status().isForbidden());

        // la vista previa calcula pero no guarda: 850 + 10 % = 935 → redondeado a 940
        mvc.perform(json(con(tokenAdmin, post("/productos/precios/vista-previa")), vistaPrevia))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].productoId").value(alfajorId))
                .andExpect(jsonPath("$[0].proveedorNombre").value("Distribuidora Sur"))
                .andExpect(jsonPath("$[0].precioActual").value(850.00))
                .andExpect(jsonPath("$[0].precioNuevo").value(940.00));
        mvc.perform(con(tokenAdmin, get("/productos/" + alfajorId))).andExpect(jsonPath("$.precio").value(850.00));

        String aplicar = """
                {"porcentaje":10,"redondeo":"DIEZ","productos":[{"productoId":%d,"precioActual":%s}]}""";

        // con un precio distinto al de la vista previa no se aplica
        mvc.perform(json(con(tokenAdmin, post("/productos/precios/aplicar")), aplicar.formatted(alfajorId, "800")))
                .andExpect(status().isConflict());

        mvc.perform(json(con(tokenAdmin, post("/productos/precios/aplicar")), aplicar.formatted(alfajorId, "850")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].precioNuevo").value(940.00));
        mvc.perform(con(tokenAdmin, get("/productos/" + alfajorId))).andExpect(jsonPath("$.precio").value(940.00));

        // mandar dos veces el mismo pedido no aumenta dos veces
        mvc.perform(json(con(tokenAdmin, post("/productos/precios/aplicar")), aplicar.formatted(alfajorId, "850")))
                .andExpect(status().isConflict());
        mvc.perform(con(tokenAdmin, get("/productos/" + alfajorId))).andExpect(jsonPath("$.precio").value(940.00));

        mvc.perform(json(con(tokenAdmin, post("/productos/precios/vista-previa")), """
                        {"porcentaje":0,"redondeo":"NINGUNO"}"""))
                .andExpect(status().isConflict());
        mvc.perform(json(con(tokenAdmin, post("/productos/precios/vista-previa")), """
                        {"porcentaje":600,"redondeo":"NINGUNO"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.porcentaje").exists());
    }

    // ---------- movimientos de caja ----------

    @Test
    @Order(90)
    void ingresosEgresosYCompraPagadaConLaCaja() throws Exception {
        mvc.perform(json(con(tokenCajero, post("/caja/abrir")), """
                {"montoInicial":1000}""")).andExpect(status().isCreated());

        // no se puede sacar más de lo que hay
        mvc.perform(json(con(tokenCajero, post("/caja/movimientos")), """
                        {"tipo":"EGRESO","monto":1500,"motivo":"retiro"}"""))
                .andExpect(status().isConflict());

        crear(tokenCajero, "/caja/movimientos", """
                {"tipo":"INGRESO","monto":500,"motivo":"cambio extra"}""");
        long retiroId = crear(tokenCajero, "/caja/movimientos", """
                {"tipo":"EGRESO","monto":300,"motivo":"retiro del dueño"}""");
        esperadoEnCaja(1200); // 1000 + 500 - 300

        // una compra pagada por transferencia no saca plata de la caja
        mvc.perform(json(con(tokenCajero, post("/compras")), """
                        {"proveedorId":%d,"formaPago":"TRANSFERENCIA","items":[{"productoId":%d,"cantidad":1,"precioUnitario":100}]}"""
                        .formatted(proveedorId, alfajorId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.formaPago").value("TRANSFERENCIA"));
        esperadoEnCaja(1200);

        String compra = mvc.perform(json(con(tokenCajero, post("/compras")), """
                        {"proveedorId":%d,"formaPago":"EFECTIVO_CAJA","items":[{"productoId":%d,"cantidad":2,"precioUnitario":100}]}"""
                        .formatted(proveedorId, alfajorId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.formaPago").value("EFECTIVO_CAJA"))
                .andReturn().getResponse().getContentAsString();
        long compraId = ((Number) JsonPath.read(compra, "$.id")).longValue();
        esperadoEnCaja(1000);

        String caja = mvc.perform(con(tokenCajero, get("/caja/actual"))).andReturn().getResponse().getContentAsString();
        List<Number> pagoIds = JsonPath.read(caja, "$.movimientos[?(@.motivo =~ /Compra #.*/)].id");
        long pagoId = pagoIds.get(0).longValue();

        mvc.perform(con(tokenCajero, patch("/caja/movimientos/" + retiroId + "/anular"))).andExpect(status().isForbidden());
        // el pago de una compra se anula anulando la compra
        mvc.perform(con(tokenAdmin, patch("/caja/movimientos/" + pagoId + "/anular"))).andExpect(status().isConflict());

        mvc.perform(con(tokenAdmin, patch("/compras/" + compraId + "/anular"))).andExpect(status().isOk());
        esperadoEnCaja(1200);
        mvc.perform(con(tokenAdmin, patch("/caja/movimientos/" + retiroId + "/anular")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
        esperadoEnCaja(1500);

        mvc.perform(json(con(tokenCajero, post("/caja/cerrar")), """
                        {"efectivoContado":1500}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diferencia").value(0.00))
                .andExpect(jsonPath("$.totalIngresos").value(500.00))
                .andExpect(jsonPath("$.totalEgresos").value(0.00));

        // sin caja abierta no se puede pagar con la caja ni registrar movimientos
        mvc.perform(json(con(tokenCajero, post("/compras")), """
                        {"proveedorId":%d,"formaPago":"EFECTIVO_CAJA","items":[{"productoId":%d,"cantidad":1,"precioUnitario":100}]}"""
                        .formatted(proveedorId, alfajorId)))
                .andExpect(status().isConflict());
        mvc.perform(json(con(tokenCajero, post("/caja/movimientos")), """
                        {"tipo":"INGRESO","monto":1,"motivo":"x"}"""))
                .andExpect(status().isNotFound());
    }

    private void esperadoEnCaja(double esperado) throws Exception {
        mvc.perform(con(tokenCajero, get("/caja/actual"))).andExpect(jsonPath("$.efectivoEsperado").value(esperado));
    }

    // ---------- ajuste de stock sin venta ----------

    @Test
    @Order(95)
    void consumoPropioDescuentaStockSinTocarLaCaja() throws Exception {
        long yerbaId = crear(tokenAdmin, "/productos", """
                {"nombre":"Yerba","categoria":"Almacén","precio":2000,"costo":1200,"stockActual":10,"stockMinimo":1,"idProveedor":%d}"""
                .formatted(proveedorId));

        String ajuste = """
                {"productoId":%d,"cantidad":3,"motivo":"CONSUMO_PROPIO","detalle":"para casa"}""".formatted(yerbaId);

        // solo el ADMIN puede descontar stock
        mvc.perform(json(con(tokenCajero, post("/ajustes-stock")), ajuste)).andExpect(status().isForbidden());
        // no se puede sacar más de lo que hay
        mvc.perform(json(con(tokenAdmin, post("/ajustes-stock")), """
                        {"productoId":%d,"cantidad":11,"motivo":"ROTURA"}""".formatted(yerbaId)))
                .andExpect(status().isConflict());

        mvc.perform(json(con(tokenAdmin, post("/ajustes-stock")), ajuste))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cantidad").value(3.00))
                .andExpect(jsonPath("$.costoUnitario").value(1200.00))
                // valor informativo al costo: 3 × 1200
                .andExpect(jsonPath("$.valorTotal").value(3600.00))
                .andExpect(jsonPath("$.usuarioNombre").value(PruebaIntegracion.ADMIN));

        stockDe(yerbaId, 7.00);

        // el reporte de gastos lo muestra como mercadería retirada, aparte de las salidas de caja
        mvc.perform(con(tokenAdmin, get("/reportes/gastos")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidadAjustesStock").value(1))
                .andExpect(jsonPath("$.valorAjustesStock").value(3600.00));

        // anularlo devuelve la mercadería al stock
        long ajusteId = ((Number) JsonPath.read(mvc.perform(con(tokenAdmin, get("/ajustes-stock")))
                .andReturn().getResponse().getContentAsString(), "$[0].id")).longValue();
        mvc.perform(con(tokenAdmin, patch("/ajustes-stock/" + ajusteId + "/anular")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
        stockDe(yerbaId, 10.00);
    }

    // ---------- venta y compra por caja ----------

    @Test
    @Order(96)
    void ventaYCompraPorCaja_muevenElStockEnUnidades() throws Exception {
        long cajaId = crear(tokenAdmin, "/productos", """
                {"nombre":"Alfajor caja x12","categoria":"Golosinas","precio":800,"costo":500,
                 "unidadesPorCaja":12,"precioCaja":9000,"codigoBarrasCaja":"7791234567890",
                 "stockActual":24,"stockMinimo":1,"idProveedor":%d}""".formatted(proveedorId));

        mvc.perform(con(tokenAdmin, get("/productos/" + cajaId)))
                .andExpect(jsonPath("$.unidadesPorCaja").value(12))
                .andExpect(jsonPath("$.precioCaja").value(9000.00))
                .andExpect(jsonPath("$.codigoBarrasCaja").value("7791234567890"));

        // una caja tiene que traer al menos 2 unidades
        mvc.perform(json(con(tokenAdmin, post("/productos")), """
                        {"nombre":"Caja inválida","categoria":"Golosinas","precio":1,"stockActual":1,"stockMinimo":0,
                         "unidadesPorCaja":1,"precioCaja":10,"idProveedor":%d}""".formatted(proveedorId)))
                .andExpect(status().isBadRequest());

        // el código de la caja no puede repetirse
        mvc.perform(json(con(tokenAdmin, post("/productos")), """
                        {"nombre":"Otra caja","categoria":"Golosinas","precio":1,"stockActual":1,"stockMinimo":0,
                         "unidadesPorCaja":6,"precioCaja":10,"codigoBarrasCaja":"7791234567890","idProveedor":%d}"""
                        .formatted(proveedorId)))
                .andExpect(status().isConflict());

        mvc.perform(json(con(tokenCajero, post("/caja/abrir")), """
                        {"montoInicial":0}"""))
                .andExpect(status().isCreated());

        // vender una caja descuenta sus 12 unidades y cobra el precio de la caja
        String respuesta = mvc.perform(json(con(tokenCajero, post("/ventas")), """
                        {"metodoPago":"QR","items":[{"productoId":%d,"cantidad":1,"porCaja":true}]}"""
                        .formatted(cajaId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(9000.00))
                .andExpect(jsonPath("$.items[0].cantidad").value(1.00))
                .andExpect(jsonPath("$.items[0].unidadesPorCaja").value(12))
                .andExpect(jsonPath("$.items[0].precioUnitario").value(9000.00))
                .andExpect(jsonPath("$.items[0].subtotal").value(9000.00))
                .andReturn().getResponse().getContentAsString();
        long ventaId = ((Number) JsonPath.read(respuesta, "$.id")).longValue();
        stockDe(cajaId, 12.00);

        // el reporte cuenta unidades sueltas, no cajas
        mvc.perform(con(tokenAdmin, get("/reportes/productos-mas-vendidos")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Alfajor caja x12"))
                .andExpect(jsonPath("$[0].cantidad").value(12.00))
                .andExpect(jsonPath("$[0].total").value(9000.00))
                .andExpect(jsonPath("$[0].ganancia").value(3000.00));

        // dos unidades sueltas descuentan dos, no una caja
        mvc.perform(json(con(tokenCajero, post("/ventas")), """
                        {"metodoPago":"QR","items":[{"productoId":%d,"cantidad":2}]}""".formatted(cajaId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(1600.00));
        stockDe(cajaId, 10.00);

        // con 10 unidades no alcanza para otra caja
        mvc.perform(json(con(tokenCajero, post("/ventas")), """
                        {"metodoPago":"QR","items":[{"productoId":%d,"cantidad":1,"porCaja":true}]}"""
                        .formatted(cajaId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje", containsString("Stock insuficiente")));
        stockDe(cajaId, 10.00);

        // anular la venta por caja devuelve las 12 unidades
        mvc.perform(con(tokenAdmin, patch("/ventas/" + ventaId + "/anular"))).andExpect(status().isOk());
        stockDe(cajaId, 22.00);

        // comprar 2 cajas suma 24 unidades y deja el costo por unidad (7200 / 12 = 600)
        String compra = mvc.perform(json(con(tokenCajero, post("/compras")), """
                        {"proveedorId":%d,"formaPago":"OTRO","items":[
                          {"productoId":%d,"cantidad":2,"precioUnitario":7200,"porCaja":true}]}"""
                        .formatted(proveedorId, cajaId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(14400.00))
                .andExpect(jsonPath("$.items[0].cantidad").value(2.00))
                .andExpect(jsonPath("$.items[0].unidadesPorCaja").value(12))
                .andExpect(jsonPath("$.items[0].subtotal").value(14400.00))
                .andReturn().getResponse().getContentAsString();
        stockDe(cajaId, 46.00);
        mvc.perform(con(tokenAdmin, get("/productos/" + cajaId)))
                .andExpect(jsonPath("$.costo").value(600.00));

        // anular la compra saca del stock las 24 unidades que habían entrado
        long compraId = ((Number) JsonPath.read(compra, "$.id")).longValue();
        mvc.perform(con(tokenAdmin, patch("/compras/" + compraId + "/anular"))).andExpect(status().isOk());
        stockDe(cajaId, 22.00);

        // el código de la caja también encuentra el producto
        mvc.perform(con(tokenAdmin, get("/productos/codigo/7791234567890")))
                .andExpect(jsonPath("$.id").value(cajaId));

        mvc.perform(json(con(tokenCajero, post("/caja/cerrar")), """
                        {"efectivoContado":0}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diferencia").value(0.00));
    }

    // ---------- importación de productos desde planilla ----------

    @Test
    @Order(100)
    void importarProductosDesdePlanilla_todoONada() throws Exception {
        String filasValidas = """
                {"numero":2,"codigoBarras":"7790001","precio":"1.000,00"},
                {"numero":3,"codigoBarras":"7790002","nombre":"gaseosa 500ml","costo":"900"},
                {"numero":4,"codigoBarras":"7790003","nombre":"Turrón","categoria":"Golosinas","precio":"300","stockActual":"10"}""";
        String conError = """
                {"idProveedorPorDefecto":%d,"filas":[%s,
                {"numero":5,"nombre":"Caramelo","precio":"abc"}]}""".formatted(proveedorId, filasValidas);

        mvc.perform(json(con(tokenCajero, post("/productos/importacion/vista-previa")), conError)).andExpect(status().isForbidden());

        mvc.perform(json(con(tokenAdmin, post("/productos/importacion/vista-previa")), conError))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.altas").value(1))
                .andExpect(jsonPath("$.actualizaciones").value(2))
                .andExpect(jsonPath("$.conErrores").value(1))
                .andExpect(jsonPath("$.filas[0].accion").value("ACTUALIZACION"))
                .andExpect(jsonPath("$.filas[1].productoId").value(gaseosaId)) // encontrada por nombre
                .andExpect(jsonPath("$.filas[2].accion").value("ALTA"))
                .andExpect(jsonPath("$.filas[3].accion").value("ERROR"))
                .andExpect(jsonPath("$.filas[3].errores", hasSize(2))); // falta categoría y el precio no es número

        // con una fila mala no se importa nada
        mvc.perform(json(con(tokenAdmin, post("/productos/importacion/aplicar")), conError)).andExpect(status().isConflict());
        mvc.perform(con(tokenAdmin, get("/productos/" + alfajorId))).andExpect(jsonPath("$.precio").value(940.00));

        mvc.perform(json(con(tokenAdmin, post("/productos/importacion/aplicar")), """
                        {"idProveedorPorDefecto":%d,"filas":[%s]}""".formatted(proveedorId, filasValidas)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aplicado").value(true))
                .andExpect(jsonPath("$.altas").value(1));

        mvc.perform(con(tokenAdmin, get("/productos/" + alfajorId))).andExpect(jsonPath("$.precio").value(1000.00));
        mvc.perform(con(tokenAdmin, get("/productos/" + gaseosaId)))
                .andExpect(jsonPath("$.codigoBarras").value("7790002"))
                .andExpect(jsonPath("$.costo").value(900.00))
                .andExpect(jsonPath("$.nombre").value("gaseosa 500ml"));
        mvc.perform(con(tokenAdmin, get("/productos/codigo/7790003")))
                .andExpect(jsonPath("$.nombre").value("Turrón"))
                .andExpect(jsonPath("$.stockActual").value(10.00))
                .andExpect(jsonPath("$.idProveedor").value(proveedorId));
    }

    // ---------- auditoría ----------

    @Test
    @Order(110)
    void quedaRegistroDeLasAccionesSensibles() throws Exception {
        mvc.perform(con(tokenCajero, get("/auditoria"))).andExpect(status().isForbidden());
        mvc.perform(con(tokenCajero, post("/backups"))).andExpect(status().isForbidden());
        mvc.perform(con(tokenAdmin, get("/backups"))).andExpect(status().isOk());

        String registro = mvc.perform(con(tokenAdmin, get("/auditoria")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<String> acciones = JsonPath.read(registro, "$[*].accion");
        org.assertj.core.api.Assertions.assertThat(acciones).contains(
                "CREAR_USUARIO", "ANULAR_VENTA", "ANULAR_COMPRA", "CORREGIR_ARQUEO",
                "ACTUALIZAR_PRECIOS", "ANULAR_MOVIMIENTO", "IMPORTAR_PRODUCTOS");
        // queda quién lo hizo
        List<String> quienAnulo = JsonPath.read(registro, "$[?(@.accion == \"ANULAR_VENTA\")].usuarioNombre");
        org.assertj.core.api.Assertions.assertThat(quienAnulo).contains(PruebaIntegracion.ADMIN);
    }

    // ---------- helpers ----------

    private static String ventaDePromo(int cantidad) {
        return """
                {"metodoPago":"QR","promociones":[{"promocionId":%d,"cantidad":%d}]}""".formatted(promocionId, cantidad);
    }

    private String login(String nombre, String contrasena) throws Exception {
        String respuesta = mvc.perform(json(post("/usuarios/login"), """
                        {"nombre":"%s","contrasena":"%s"}""".formatted(nombre, contrasena)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.token");
    }

    private long crear(String token, String url, String body) throws Exception {
        String respuesta = mvc.perform(json(con(token, post(url)), body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(respuesta, "$.id")).longValue();
    }

    private void stockDe(long productoId, double esperado) throws Exception {
        mvc.perform(con(tokenAdmin, get("/productos/" + productoId)))
                .andExpect(jsonPath("$.stockActual").value(esperado));
    }

    private static String venta(String metodo, long productoId, int cantidad) {
        return """
                {"metodoPago":"%s","items":[{"productoId":%d,"cantidad":%d}]}""".formatted(metodo, productoId, cantidad);
    }

    private static MockHttpServletRequestBuilder con(String token, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
