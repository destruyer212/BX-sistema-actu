const grState = {
  comprobanteId: null,
  notaPedidoId: null,
  origenTipo: null,
  origenId: null,
  comprobante: null,
  notaPedido: null,
  cliente: null,
  partida: null,
  conductores: [],
  llegadaInvalida: false,
  isSubmitting: false,
  guiaId: null,
  serie: null,
  correlativo: null,
  numero: null,
  guiaEstado: null,
  sunatEstado: null,
  sunatMensaje: null,
  sunatTicket: null,
  sunatHash: null,
  sunatCdrNombre: null,
  sunatCdrPath: null,
  sunatXmlPath: null,
  sunatZipPath: null,
  sunatFechaEnvio: null,
  sunatFechaRespuesta: null,
  cdrCodigo: null,
  cdrDescripcion: null,
  descripcionMotivo: null,
  detalles: []
};

const DESCRIPCIONES_MOTIVO = {
  VENTA: [
    "Venta de mercaderia",
    "Entrega por venta",
    "Otro"
  ],
  CONSIGNACION: [
    "Consignacion de mercaderia",
    "Devolucion consignacion",
    "Otro"
  ]
};

const SUNAT_ESTADOS_FINALES = ["ACEPTADO", "RECHAZADO", "OBSERVADO", "ERROR"];
const SUNAT_ESTADOS_ERROR = ["RECHAZADO", "OBSERVADO", "ERROR"];

let grSunatModalInstance = null;

document.addEventListener("DOMContentLoaded", async () => {
  if (window.httpReady) {
    await window.httpReady;
  }
  bindEvents();
  await cargarDatosIniciales();
});

function bindEvents() {
  document.getElementById("grModalidadTraslado")?.addEventListener("change", () => {
    actualizarModalidad();
    validarFormulario();
  });
  document.getElementById("grMotivoTraslado")?.addEventListener("change", () => {
    actualizarMotivoDescripcion();
    validarFormulario();
  });
  document.getElementById("grDescripcionMotivoSelect")?.addEventListener("change", () => {
    toggleDescripcionMotivoInput();
    validarFormulario();
  });
  [
    "grFechaInicioTraslado",
    "grEmpresaTransporte",
    "grEmpresaRuc",
    "grEmpresaDireccion",
    "grConductorId",
    "grPlacaVehiculo",
    "grPesoBrutoTotal",
    "grDescripcionMotivoTexto"
  ].forEach(id => {
    document.getElementById(id)?.addEventListener("input", validarFormulario);
    document.getElementById(id)?.addEventListener("change", validarFormulario);
  });
  document.getElementById("grGuardarBtn")?.addEventListener("click", guardarGuia);
  document.getElementById("grEmitirBtn")?.addEventListener("click", emitirGuia);
  document.getElementById("grEnviarSunatBtn")?.addEventListener("click", () => enviarSunat(false));
  document.getElementById("grSunatBtn")?.addEventListener("click", abrirSunatModal);
  document.getElementById("grCancelarBtn")?.addEventListener("click", () => window.history.back());
  document.getElementById("grSunatXmlDownloadBtn")?.addEventListener("click", (e) => descargarSunatArchivo("xml", e.currentTarget));
  document.getElementById("grSunatZipDownloadBtn")?.addEventListener("click", (e) => descargarSunatArchivo("zip", e.currentTarget));
  document.getElementById("grSunatCdrDownloadBtn")?.addEventListener("click", (e) => descargarSunatArchivo("cdr", e.currentTarget));
}

async function cargarDatosIniciales() {
  const params = new URLSearchParams(window.location.search);
  const guiaId = Number(params.get("id") || 0);
  const comprobanteId = Number(params.get("comprobanteVentaId") || 0);
  const notaPedidoId = Number(params.get("notaPedidoId") || 0);
  grState.guiaId = guiaId || null;
  grState.comprobanteId = comprobanteId || null;
  grState.notaPedidoId = notaPedidoId || null;
  grState.origenTipo = grState.comprobanteId ? "COMPROBANTE" : (grState.notaPedidoId ? "NOTA_PEDIDO" : null);
  grState.origenId = grState.comprobanteId || grState.notaPedidoId || null;
  setEstadoCarga("Cargando");
  try {
    if (grState.guiaId) {
      await cargarGuiaExistente(grState.guiaId);
      return;
    }
    if ((!grState.comprobanteId && !grState.notaPedidoId)
      || (grState.comprobanteId && grState.notaPedidoId)) {
      mostrarError("Debe indicar comprobanteVentaId o notaPedidoId (solo uno).");
      return;
    }
    const origenPromise = grState.comprobanteId
      ? window.http.get(`/api/comprobante-venta/${grState.comprobanteId}`)
      : window.http.get(`/api/nota-pedido/${grState.notaPedidoId}`);
    const [partidaResp, origenResp, conductoresResp] = await Promise.all([
      window.http.get("/api/guia-remision/config/partida"),
      origenPromise,
      window.http.get("/api/conductores?activos=true")
    ]);
    grState.partida = partidaResp.data || null;
    grState.conductores = Array.isArray(conductoresResp.data) ? conductoresResp.data : [];
    let clienteId = null;
    if (grState.comprobanteId) {
      grState.comprobante = origenResp.data || null;
      if (!grState.comprobante?.clienteId) {
        throw new Error("El comprobante no tiene cliente asociado.");
      }
      if (grState.comprobante?.estado && grState.comprobante.estado !== "EMITIDA") {
        throw new Error("El Comprobante debe estar EMITIDO para generar guía.");
      }
      grState.detalles = Array.isArray(grState.comprobante?.detalles) ? grState.comprobante.detalles : [];
      clienteId = grState.comprobante.clienteId;
    } else {
      grState.notaPedido = origenResp.data || null;
      if (!grState.notaPedido?.clienteId) {
        throw new Error("La nota de pedido no tiene cliente asociado.");
      }
      if (grState.notaPedido?.estado && !["CONFIRMADA", "APROBADA"].includes(grState.notaPedido.estado)) {
        throw new Error("La Nota Pedido debe estar APROBADA para generar guía.");
      }
      grState.detalles = Array.isArray(grState.notaPedido?.detalles) ? grState.notaPedido.detalles : [];
      clienteId = grState.notaPedido.clienteId;
    }

    const clienteResp = await window.http.get(`/api/clientes/${clienteId}`);
    grState.cliente = clienteResp.data || null;

    renderPartida();
    renderOrigen();
    actualizarOrigenBtn();
    renderCliente();
    renderTipoComprobanteReferencia();
    renderConductores();
    renderDetalles();
    setDefaultFechaInicio();
    actualizarModalidad();
    actualizarMotivoDescripcion();
    validarFormulario();
    setEstadoCarga("Listo");
  } catch (e) {
    console.error("Error cargando guia", e?.response || e);
    const msg = e?.response?.data?.message || e?.message || "No se pudo cargar la guia";
    mostrarError(msg);
  }
}

async function cargarGuiaExistente(id) {
  try {
    const [partidaResp, guiaResp, conductoresResp] = await Promise.all([
      window.http.get("/api/guia-remision/config/partida"),
      window.http.get(`/api/guias-remision/${id}`),
      window.http.get("/api/conductores?activos=true")
    ]);
    grState.partida = partidaResp.data || null;
    grState.conductores = Array.isArray(conductoresResp.data) ? conductoresResp.data : [];

    const guia = guiaResp.data || {};
    actualizarGuiaInfo(guia);
    grState.detalles = Array.isArray(guia.detalles) ? guia.detalles : [];
    const origenTipo = guia.origenTipo || null;
    const origenId = guia.origenId || null;
    grState.origenTipo = origenTipo;
    grState.origenId = origenId;
    grState.comprobanteId = origenTipo === "COMPROBANTE" ? origenId : null;
    grState.notaPedidoId = origenTipo === "NOTA_PEDIDO" ? origenId : null;

    let origenResp = null;
    if (grState.comprobanteId) {
      origenResp = await window.http.get(`/api/comprobante-venta/${grState.comprobanteId}`);
      grState.comprobante = origenResp.data || null;
    } else if (grState.notaPedidoId) {
      origenResp = await window.http.get(`/api/nota-pedido/${grState.notaPedidoId}`);
      grState.notaPedido = origenResp.data || null;
    } else {
      throw new Error("La guía no tiene origen asociado.");
    }

    const clienteId = guia.clienteId || guia?.cliente?.id;
    if (!clienteId) {
      throw new Error("La guía no tiene cliente asociado.");
    }
    const clienteResp = await window.http.get(`/api/clientes/${clienteId}`);
    grState.cliente = clienteResp.data || null;

    renderPartida();
    renderOrigen();
    actualizarOrigenBtn();
    renderCliente();
    renderTipoComprobanteReferencia();
    renderConductores();
    aplicarGuiaExistente(guia);
    actualizarModalidad();
    actualizarMotivoDescripcion();
    setFormularioEditable(grState.guiaEstado === "REGISTRADA");
    if (!grState.detalles.length) {
      if (grState.comprobante?.detalles?.length) {
        grState.detalles = grState.comprobante.detalles;
      } else if (grState.notaPedido?.detalles?.length) {
        grState.detalles = grState.notaPedido.detalles;
      }
    }
    renderDetalles();
    validarFormulario();
    setEstadoCarga(grState.guiaEstado || "Listo");
  } catch (e) {
    console.error("Error cargando guía", e?.response || e);
    const msg = e?.response?.data?.message || e?.message || "No se pudo cargar la guía";
    mostrarError(msg);
  }
}

function renderPartida() {
  const partida = grState.partida || {};
  setValue("grPartidaDireccion", partida.direccion);
  setValue("grPartidaDepartamento", partida.departamentoNombre);
  setValue("grPartidaProvincia", partida.provinciaNombre);
  setValue("grPartidaDistrito", partida.distritoNombre);
}

function renderOrigen() {
  if (grState.comprobanteId) {
    const comp = grState.comprobante || {};
    const numero = comp.numero || construirNumero(comp.serie, comp.correlativo);
    setText("grComprobanteRef", `Comprobante ${numero || "-"}`);
    setValue("grSerieComprobante", comp.serie || "");
    setValue("grNumeroComprobante", comp.correlativo != null ? String(comp.correlativo).padStart(8, "0") : "");
    return;
  }
  const nota = grState.notaPedido || {};
  const numero = nota.numero || construirNumero(nota.serie, nota.correlativo);
  setText("grComprobanteRef", `Nota de pedido ${numero || "-"}`);
  setValue("grSerieComprobante", nota.serie || "");
  if (nota.numero) {
    setValue("grNumeroComprobante", nota.numero);
  } else {
  setValue("grNumeroComprobante", nota.correlativo != null ? String(nota.correlativo).padStart(8, "0") : "");
  }
}

function actualizarOrigenBtn() {
  const btn = document.getElementById("grEditarOrigenBtn");
  if (!btn) return;
  if (grState.comprobanteId) {
    btn.href = `/facturacion/borradores/editar?id=${grState.comprobanteId}`;
    btn.textContent = "Editar comprobante";
    btn.classList.remove("d-none");
    return;
  }
  btn.classList.add("d-none");
}

function renderTipoComprobanteReferencia() {
  const select = document.getElementById("grTipoComprobanteSelect");
  const input = document.getElementById("grTipoComprobanteInput");
  if (!select || !input) return;

  if (grState.origenTipo === "NOTA_PEDIDO") {
    select.classList.add("d-none");
    input.classList.remove("d-none");
    input.value = "NOTA_PEDIDO";
    select.disabled = true;
    input.disabled = true;
    return;
  }

  if (grState.origenTipo === "COMPROBANTE") {
    input.classList.add("d-none");
    select.classList.remove("d-none");
    select.disabled = false;
    select.innerHTML = ["FACTURA", "BOLETA"]
      .map(tipo => `<option value="${tipo}">${tipo}</option>`)
      .join("");
    if (grState.comprobante?.tipo) {
      setValue("grTipoComprobanteSelect", grState.comprobante.tipo);
    }
    aplicarReglasTipoComprobanteReferencia(false);
    return;
  }

  select.classList.add("d-none");
  input.classList.add("d-none");
}

function aplicarReglasTipoComprobanteReferencia(informar) {
  const select = document.getElementById("grTipoComprobanteSelect");
  if (!select) return;
  const cliente = grState.cliente || {};
  const persona = String(cliente.tipoPersonaCodigo || "").toUpperCase();
  const ruc = String(cliente.ruc || "").trim();
  const facturaOption = select.querySelector('option[value="FACTURA"]');
  const boletaOption = select.querySelector('option[value="BOLETA"]');

  if (persona === "JURIDICA") {
    if (facturaOption) facturaOption.disabled = false;
    if (boletaOption) boletaOption.disabled = true;
    select.value = "FACTURA";
    select.disabled = true;
  } else if (persona === "NATURAL") {
    if (boletaOption) boletaOption.disabled = false;
    if (facturaOption) facturaOption.disabled = !ruc;
    select.disabled = false;
    if (!ruc && select.value === "FACTURA") {
      select.value = "BOLETA";
      if (informar) {
        toastError("Para emitir FACTURA el cliente debe tener RUC.");
      }
    }
  } else {
    if (facturaOption) facturaOption.disabled = false;
    if (boletaOption) boletaOption.disabled = false;
    select.disabled = false;
  }
}

function renderCliente() {
  const cliente = grState.cliente || {};
  const nombre = resolverNombreCliente(cliente);
  const documento = resolverDocumentoCliente(cliente);
  setValue("grDestinatarioNombre", nombre);
  setValue("grDestinatarioDocumento", documento);
  setValue("grDestinatarioDireccion", cliente.direccion || "");

  setValue("grLlegadaDireccion", cliente.direccion || "");
  setValue("grLlegadaDepartamento", cliente.departamentoNombre || "");
  setValue("grLlegadaProvincia", cliente.provinciaNombre || "");
  setValue("grLlegadaDistrito", cliente.distritoNombre || "");

  grState.llegadaInvalida = !cliente.direccion
    || !cliente.departamentoId
    || !cliente.provinciaId
    || !cliente.distritoId;

  const llegadaError = document.getElementById("grLlegadaError");
  if (grState.llegadaInvalida) {
    if (llegadaError) {
      llegadaError.textContent = "El cliente no tiene direccion o ubigeo completo. No se puede guardar la guia.";
    }
  } else if (llegadaError) {
    llegadaError.textContent = "";
  }

  if (grState.origenTipo === "COMPROBANTE") {
    aplicarReglasTipoComprobanteReferencia(false);
  }
}

function renderConductores() {
  const select = document.getElementById("grConductorId");
  if (!select) return;
  const options = grState.conductores.map(c => {
    const doc = [c.tipoDocumentoNombre, c.numeroDocumento].filter(Boolean).join(" ");
    const nombre = [c.nombres, c.apellidos].filter(Boolean).join(" ").trim();
    const label = [doc, nombre].filter(Boolean).join(" - ") || `Conductor ${c.id}`;
    return `<option value="${c.id}">${esc(label)}</option>`;
  });
  select.innerHTML = ["<option value=\"\">Seleccione</option>"].concat(options).join("");
}

function renderDetalles() {
  const detalles = Array.isArray(grState.detalles) ? grState.detalles : [];
  const normalizados = detalles.map(normalizarDetalle).filter(Boolean);
  const body = document.getElementById("grDetalleBody");
  const cards = document.getElementById("grDetalleCards");
  const hint = document.getElementById("grDetalleHint");
  const total = normalizados.length;

  if (hint) {
    hint.textContent = total
      ? `${total} producto${total === 1 ? "" : "s"} del origen.`
      : "Sin productos en el origen.";
  }

  if (body) {
    if (!total) {
      body.innerHTML = "<tr><td colspan=\"3\" class=\"text-center text-muted py-3\">Sin productos</td></tr>";
    } else {
      body.innerHTML = normalizados.map(item => {
        const cantidad = formatearCantidad(item.cantidad);
        const cantidadLabel = item.unidad && cantidad !== "-"
          ? `${cantidad} ${item.unidad}`
          : cantidad;
        const subtotal = item.subtotal != null ? formatearMoneda(item.subtotal) : "-";
        return `
          <tr>
            <td>
              <div class="fw-semibold">${esc(item.label || "-")}</div>
            </td>
            <td class="text-center">${esc(cantidadLabel)}</td>
            <td class="text-end fw-semibold">${esc(subtotal)}</td>
          </tr>
        `;
      }).join("");
    }
  }

  if (cards) {
    if (!total) {
      cards.innerHTML = "<div class=\"gr-detalle-card text-muted text-center\">Sin productos</div>";
    } else {
      cards.innerHTML = normalizados.map(item => {
        const cantidad = formatearCantidad(item.cantidad);
        const cantidadLabel = item.unidad && cantidad !== "-"
          ? `${cantidad} ${item.unidad}`
          : cantidad;
        const subtotal = item.subtotal != null ? formatearMoneda(item.subtotal) : "-";
        return `
          <div class="gr-detalle-card">
            <div class="gr-detalle-title">${esc(item.label || "-")}</div>
            <div class="gr-detalle-meta">
              <span>Cantidad: ${esc(cantidadLabel)}</span>
              <span>Subtotal: ${esc(subtotal)}</span>
            </div>
          </div>
        `;
      }).join("");
    }
  }
}

function normalizarDetalle(det, index) {
  if (!det || typeof det !== "object") return null;
  const producto = det.producto || det.productoInfo || det.productoData || {};
  const codigo = limpiarTexto(
    det.productoCodigoInventario
      || det.productoSku
      || det.codigoInventario
      || det.sku
      || det.productoCodigo
      || producto.codigoInventario
      || producto.sku
      || producto.codigo
  );
  const nombre = limpiarTexto(
    det.productoNombre
      || det.nombre
      || det.descripcion
      || producto.nombre
      || producto.descripcion
  );
  const label = [codigo, nombre].filter(Boolean).join(" - ")
    || nombre
    || codigo
    || `Producto ${index + 1}`;
  const cantidad = det.cantidad ?? det.cantidadItem ?? det.cantidadProducto ?? det.qty ?? null;
  const unidad = limpiarTexto(det.unidad || det.unidadMedida || det.unidadMedidaCodigo || det.unidadCodigo);
  const subtotal = resolverSubtotal(det, cantidad);
  return {
    codigo,
    nombre,
    label,
    cantidad,
    unidad: unidad || null,
    subtotal
  };
}

function resolverSubtotal(det, cantidadRef) {
  const posibles = [
    det.subtotal,
    det.subtotalItem,
    det.totalItem,
    det.total,
    det.importe,
    det.importeTotal
  ];
  for (const valor of posibles) {
    if (valor == null) continue;
    const num = Number(valor);
    if (!Number.isNaN(num)) return num;
  }
  const cantidad = Number(cantidadRef ?? det.cantidadItem ?? det.cantidadProducto ?? det.qty);
  const precio = Number(det.precioUnitario ?? det.precioUnitarioFinal ?? det.precioBase);
  if (!Number.isNaN(cantidad) && !Number.isNaN(precio)) {
    return cantidad * precio;
  }
  return null;
}

function aplicarGuiaExistente(guia) {
  if (!guia) return;
  if (guia.estado && !grState.guiaEstado) {
    grState.guiaEstado = guia.estado;
  }
  setValue("grModalidadTraslado", guia.modalidadTraslado || "");
  setValue("grFechaInicioTraslado", guia.fechaInicioTraslado || "");
  setValue("grEmpresaTransporte", guia.empresaTransporte || "");
  setValue("grEmpresaRuc", guia.empresaTransporteRuc || "");
  setValue("grEmpresaDireccion", guia.empresaTransporteDireccion || "");
  setValue("grConductorId", guia.conductorId != null ? String(guia.conductorId) : "");
  setValue("grPlacaVehiculo", guia.placaVehiculo || "");
  setValue("grPesoBrutoTotal", guia.pesoBrutoTotal != null ? guia.pesoBrutoTotal : "");
  setValue("grUnidadMedida", guia.unidadMedida || "KGM");
  setValue("grMotivoTraslado", guia.motivoTraslado || "");
  grState.descripcionMotivo = guia.descripcionMotivo || null;
}

function setFormularioEditable(editable) {
  [
    "grModalidadTraslado",
    "grFechaInicioTraslado",
    "grEmpresaTransporte",
    "grEmpresaRuc",
    "grEmpresaDireccion",
    "grConductorId",
    "grPlacaVehiculo",
    "grPesoBrutoTotal",
    "grMotivoTraslado",
    "grDescripcionMotivoSelect",
    "grDescripcionMotivoTexto",
    "grTipoComprobanteSelect"
  ].forEach(id => {
    const el = document.getElementById(id);
    if (!el) return;
    el.disabled = !editable;
  });
}

function setDefaultFechaInicio() {
  const input = document.getElementById("grFechaInicioTraslado");
  if (!input || input.value) return;
  const hoy = new Date();
  const local = new Date(hoy.getTime() - hoy.getTimezoneOffset() * 60000)
    .toISOString()
    .slice(0, 10);
  input.value = local;
}

function actualizarModalidad() {
  const modalidad = getValue("grModalidadTraslado");
  const publica = document.getElementById("grPublicaBlock");
  const privada = document.getElementById("grPrivadaBlock");
  if (!publica || !privada) return;
  if (modalidad === "PUBLICA") {
    publica.classList.remove("d-none");
    privada.classList.add("d-none");
  } else if (modalidad === "PRIVADA") {
    privada.classList.remove("d-none");
    publica.classList.add("d-none");
  } else {
    publica.classList.add("d-none");
    privada.classList.add("d-none");
  }
}

function actualizarMotivoDescripcion() {
  const motivo = getValue("grMotivoTraslado");
  const selectWrap = document.getElementById("grDescripcionSelectWrap");
  const inputWrap = document.getElementById("grDescripcionInputWrap");
  const select = document.getElementById("grDescripcionMotivoSelect");
  const pendiente = grState.descripcionMotivo;

  if (!selectWrap || !inputWrap || !select) return;
  if (!motivo) {
    selectWrap.classList.add("d-none");
    inputWrap.classList.add("d-none");
    select.innerHTML = "";
    return;
  }

  if (motivo === "OTROS") {
    selectWrap.classList.add("d-none");
    inputWrap.classList.remove("d-none");
    select.innerHTML = "";
    if (pendiente) {
      setValue("grDescripcionMotivoTexto", pendiente);
      grState.descripcionMotivo = null;
    }
    return;
  }

  const opciones = DESCRIPCIONES_MOTIVO[motivo] || [];
  const valorActual = getValue("grDescripcionMotivoSelect");
  const html = ["<option value=\"\">Seleccione</option>"]
    .concat(opciones.map(opt => `<option value="${escAttr(opt)}">${esc(opt)}</option>`))
    .join("");
  select.innerHTML = html;
  selectWrap.classList.remove("d-none");

  if (pendiente) {
    if (opciones.includes(pendiente)) {
      setValue("grDescripcionMotivoSelect", pendiente);
    } else {
      setValue("grDescripcionMotivoSelect", "Otro");
      setValue("grDescripcionMotivoTexto", pendiente);
    }
    grState.descripcionMotivo = null;
  } else if (valorActual && opciones.includes(valorActual)) {
    setValue("grDescripcionMotivoSelect", valorActual);
  }
  toggleDescripcionMotivoInput();
}

function toggleDescripcionMotivoInput() {
  const inputWrap = document.getElementById("grDescripcionInputWrap");
  if (!inputWrap) return;
  if (getValue("grDescripcionMotivoSelect") === "Otro") {
    inputWrap.classList.remove("d-none");
  } else {
    inputWrap.classList.add("d-none");
  }
}

function validarFormulario() {
  const errors = {};
  if (!grState.origenTipo || !grState.origenId) {
    errors.grModalidadTraslado = "Origen no definido";
  }
  if (grState.llegadaInvalida) {
    errors.grLlegadaDireccion = "Direccion llegada invalida";
  }

  const modalidad = getValue("grModalidadTraslado");
  const peso = Number(getValue("grPesoBrutoTotal") || 0);
  const motivo = getValue("grMotivoTraslado");
  const fechaInicio = getValue("grFechaInicioTraslado");

  if (!modalidad) errors.grModalidadTraslado = "Campo obligatorio";
  if (!fechaInicio) errors.grFechaInicioTraslado = "Campo obligatorio";
  if (!peso || peso <= 0) errors.grPesoBrutoTotal = "Peso bruto obligatorio";
  if (!motivo) errors.grMotivoTraslado = "Campo obligatorio";

  if (modalidad === "PRIVADA") {
    if (!getValue("grConductorId")) errors.grConductorId = "Seleccione conductor";
    const placa = getValue("grPlacaVehiculo");
    if (!placa) {
      errors.grPlacaVehiculo = "Placa obligatoria";
    } else if (!/^[A-Za-z0-9-]{5,10}$/.test(placa)) {
      errors.grPlacaVehiculo = "Formato de placa invalido";
    }
  }

  if (modalidad === "PUBLICA") {
    if (!getValue("grEmpresaTransporte")) errors.grEmpresaTransporte = "Campo obligatorio";
    const ruc = getValue("grEmpresaRuc");
    if (!ruc) {
      errors.grEmpresaRuc = "Campo obligatorio";
    } else if (!/^\d{11}$/.test(ruc)) {
      errors.grEmpresaRuc = "RUC invalido";
    }
    if (!getValue("grEmpresaDireccion")) errors.grEmpresaDireccion = "Campo obligatorio";
  }

  const descSelect = getValue("grDescripcionMotivoSelect");
  const descTexto = getValue("grDescripcionMotivoTexto");
  if (motivo === "OTROS") {
    if (!descTexto) errors.grDescripcionMotivoTexto = "Campo obligatorio";
  } else if (motivo) {
    if (!descSelect) {
      errors.grDescripcionMotivoSelect = "Campo obligatorio";
    } else if (descSelect === "Otro" && !descTexto) {
      errors.grDescripcionMotivoTexto = "Campo obligatorio";
    }
  }

  aplicarErrores(errors);
  const valido = Object.keys(errors).length === 0;
  const puedeEditar = !grState.guiaEstado || grState.guiaEstado === "REGISTRADA";
  const btn = document.getElementById("grGuardarBtn");
  if (btn) btn.disabled = !valido || grState.isSubmitting || !puedeEditar;
  const emitirBtn = document.getElementById("grEmitirBtn");
  if (emitirBtn) {
    emitirBtn.disabled = !valido || grState.isSubmitting || !grState.guiaId || grState.guiaEstado !== "REGISTRADA";
  }
  actualizarAccionesSunat();
  return valido;
}

function aplicarErrores(errors) {
  document.querySelectorAll(".field-error").forEach(el => {
    const field = el.dataset.field;
    el.textContent = errors[field] || "";
  });
  [
    "grModalidadTraslado",
    "grFechaInicioTraslado",
    "grEmpresaTransporte",
    "grEmpresaRuc",
    "grEmpresaDireccion",
    "grConductorId",
    "grPlacaVehiculo",
    "grPesoBrutoTotal",
    "grMotivoTraslado",
    "grDescripcionMotivoSelect",
    "grDescripcionMotivoTexto",
    "grLlegadaDireccion"
  ].forEach(id => {
    const el = document.getElementById(id);
    if (!el) return;
    const hasError = errors[id];
    el.classList.toggle("is-invalid", Boolean(hasError));
    if (!hasError) {
      el.classList.remove("is-valid");
    }
  });
}

async function guardarGuia() {
  if (!validarFormulario()) return;
  const payload = construirPayload();
  grState.isSubmitting = true;
  validarFormulario();
  try {
    const esEdicion = Boolean(grState.guiaId);
    const url = esEdicion ? `/api/guias-remision/${grState.guiaId}` : "/api/guias-remision";
    const resp = esEdicion
      ? await window.http.put(url, payload)
      : await window.http.post(url, payload);
    actualizarGuiaInfo(resp.data);
    const numero = resp.data?.numero || construirNumero(resp.data?.serie, resp.data?.correlativo);
    toastSuccess(esEdicion ? `Guia actualizada: ${numero || "OK"}` : `Guia registrada: ${numero || "OK"}`);
    setTimeout(() => {
      window.location.href = "/guia-remision";
    }, 300);
  } catch (e) {
    console.error("Error guardando guia", e?.response || e);
    const apiErrors = e?.response?.data?.errors;
    if (apiErrors && typeof apiErrors === "object") {
      const first = Object.values(apiErrors)[0];
      toastError(first || "Validacion fallida");
    } else {
      toastError(e?.response?.data?.message || "No se pudo guardar la guia");
    }
  } finally {
    grState.isSubmitting = false;
    validarFormulario();
  }
}

async function emitirGuia() {
  if (!grState.guiaId) {
    toastError("Debe registrar la guia antes de emitir.");
    return;
  }
  if (!validarFormulario()) return;
  grState.isSubmitting = true;
  validarFormulario();
  try {
    const resp = await window.http.post(`/api/guias-remision/${grState.guiaId}/emitir`);
    actualizarGuiaInfo(resp.data);
    const numero = resp.data?.numero || construirNumero(resp.data?.serie, resp.data?.correlativo);
    toastSuccess(`Guia emitida: ${numero || "OK"}`);
    mostrarInfo("Guia emitida. Falta enviar a SUNAT.");
    setFormularioEditable(false);
    actualizarAccionesSunat();
  } catch (e) {
    console.error("Error emitiendo guia", e?.response || e);
    const apiErrors = e?.response?.data?.errors;
    if (apiErrors && typeof apiErrors === "object") {
      const first = Object.values(apiErrors)[0];
      toastError(first || "Validacion fallida");
    } else {
      toastError(e?.response?.data?.message || "No se pudo emitir la guia");
    }
  } finally {
    grState.isSubmitting = false;
    validarFormulario();
  }
}

async function enviarSunat(reenviar) {
  if (!grState.guiaId) {
    toastError("Debe registrar la guia antes de enviar a SUNAT.");
    return;
  }
  const estadoLocal = normalizarEstado(grState.guiaEstado);
  if (!["EMITIDA", "APROBADA"].includes(estadoLocal)) {
    toastError("La guia debe estar EMITIDA para enviar a SUNAT.");
    return;
  }
  grState.isSubmitting = true;
  actualizarAccionesSunat();
  const btn = document.getElementById("grEnviarSunatBtn");
  const originalHtml = btn?.innerHTML || "";
  if (btn) {
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Enviando...';
  }
  try {
    const resp = await window.http.post(`/api/guias-remision/${grState.guiaId}/enviar-sunat?reenviar=${reenviar ? "true" : "false"}`);
    actualizarSunatInfo(resp.data);
    const numero = resp.data?.numero || grState.numero || construirNumero(grState.serie, grState.correlativo);
    const estadoSunat = normalizarEstado(resp.data?.sunatEstado);
    const mensaje = resp.data?.sunatMensaje || "";
    if (estadoSunat === "ACEPTADO") {
      toastSuccess(`SUNAT acepto la guia ${numero || ""}`.trim());
    } else if (SUNAT_ESTADOS_ERROR.includes(estadoSunat)) {
      toastError(mensaje ? `SUNAT ${sunatLabel(estadoSunat)}: ${mensaje}` : `SUNAT ${sunatLabel(estadoSunat)}`);
    } else {
      toastSuccess(mensaje ? `SUNAT ${sunatLabel(estadoSunat)}: ${mensaje}` : `SUNAT ${sunatLabel(estadoSunat)}`);
    }
    await refrescarGuia();
    actualizarAccionesSunat();
    setTimeout(() => {
      window.location.href = "/guia-remision";
    }, 800);
  } catch (e) {
    console.error("Error enviando a SUNAT", e?.response || e);
    const msg = e?.response?.data?.message || "No se pudo enviar a SUNAT";
    toastError(msg);
  } finally {
    grState.isSubmitting = false;
    if (btn) {
      btn.disabled = false;
      btn.innerHTML = originalHtml || "Enviar a SUNAT";
    }
    validarFormulario();
  }
}

function construirPayload() {
  const modalidad = getValue("grModalidadTraslado");
  const motivo = getValue("grMotivoTraslado");
  const descSelect = getValue("grDescripcionMotivoSelect");
  const descTexto = getValue("grDescripcionMotivoTexto");
  let descripcionMotivo = null;
  if (motivo === "OTROS") {
    descripcionMotivo = descTexto || null;
  } else if (descSelect === "Otro") {
    descripcionMotivo = descTexto || null;
  } else {
    descripcionMotivo = descSelect || null;
  }
  const payload = {
    origenTipo: grState.origenTipo || null,
    origenId: grState.origenId || null,
    modalidadTraslado: modalidad || null,
    conductorId: modalidad === "PRIVADA" ? toNumber(getValue("grConductorId")) : null,
    placaVehiculo: modalidad === "PRIVADA" ? getValue("grPlacaVehiculo") : null,
    empresaTransporte: modalidad === "PUBLICA" ? getValue("grEmpresaTransporte") : null,
    empresaTransporteRuc: modalidad === "PUBLICA" ? getValue("grEmpresaRuc") : null,
    empresaTransporteDireccion: modalidad === "PUBLICA" ? getValue("grEmpresaDireccion") : null,
    fechaInicioTraslado: getValue("grFechaInicioTraslado") || null,
    pesoBrutoTotal: toNumber(getValue("grPesoBrutoTotal")),
    motivoTraslado: motivo || null,
    descripcionMotivo: descripcionMotivo
  };
  return payload;
}

function resolverNombreCliente(cliente) {
  if (cliente.razonSocial) return cliente.razonSocial;
  const partes = [cliente.nombres, cliente.apellidoPaterno, cliente.apellidoMaterno].filter(Boolean);
  return partes.join(" ").trim();
}

function resolverDocumentoCliente(cliente) {
  if (cliente.ruc) return `RUC ${cliente.ruc}`;
  if (cliente.numeroDocumento) return cliente.numeroDocumento;
  return "";
}

function construirNumero(serie, correlativo) {
  if (!serie || correlativo == null) return "";
  return `${serie}-${String(correlativo).padStart(8, "0")}`;
}

function setEstadoCarga(texto) {
  const badge = document.getElementById("grEstadoCarga");
  if (!badge) return;
  const info = obtenerEstadoInfo(texto);
  badge.textContent = info.label;
  badge.classList.remove("npn-listado-estado--success", "npn-listado-estado--warning", "npn-listado-estado--danger");
  badge.classList.add(`npn-listado-estado--${info.variant}`);
}

function actualizarGuiaInfo(data) {
  if (!data) return;
  if (data.id) grState.guiaId = data.id;
  if (data.estado) grState.guiaEstado = data.estado;
  if (Object.prototype.hasOwnProperty.call(data, "serie")) {
    grState.serie = data.serie;
  }
  if (Object.prototype.hasOwnProperty.call(data, "correlativo")) {
    grState.correlativo = data.correlativo;
  }
  if (Object.prototype.hasOwnProperty.call(data, "numero")) {
    grState.numero = data.numero;
  }
  const numero = data.numero || construirNumero(data.serie, data.correlativo) || "Pendiente";
  if (grState.guiaId) {
    setText("grGuiaNumero", `Guia: ${numero}`);
  }
  if (grState.guiaEstado) {
    setEstadoCarga(grState.guiaEstado);
  }
  actualizarSunatInfo(data);
  actualizarAccionesSunat();
}

function actualizarSunatInfo(data) {
  if (!data) return;
  if (Object.prototype.hasOwnProperty.call(data, "sunatEstado")) {
    grState.sunatEstado = data.sunatEstado;
  }
  if (Object.prototype.hasOwnProperty.call(data, "sunatMensaje")) {
    grState.sunatMensaje = data.sunatMensaje;
  }
  if (Object.prototype.hasOwnProperty.call(data, "sunatTicket")) {
    grState.sunatTicket = data.sunatTicket;
  }
  if (Object.prototype.hasOwnProperty.call(data, "sunatHash")) {
    grState.sunatHash = data.sunatHash;
  }
  if (Object.prototype.hasOwnProperty.call(data, "sunatCdrNombre")) {
    grState.sunatCdrNombre = data.sunatCdrNombre;
  }
  if (Object.prototype.hasOwnProperty.call(data, "sunatCdrPath")) {
    grState.sunatCdrPath = data.sunatCdrPath;
  }
  if (Object.prototype.hasOwnProperty.call(data, "sunatXmlPath")) {
    grState.sunatXmlPath = data.sunatXmlPath;
  }
  if (Object.prototype.hasOwnProperty.call(data, "sunatZipPath")) {
    grState.sunatZipPath = data.sunatZipPath;
  }
  if (Object.prototype.hasOwnProperty.call(data, "sunatFechaEnvio")) {
    grState.sunatFechaEnvio = data.sunatFechaEnvio;
  }
  if (Object.prototype.hasOwnProperty.call(data, "sunatFechaRespuesta")) {
    grState.sunatFechaRespuesta = data.sunatFechaRespuesta;
  }
  if (Object.prototype.hasOwnProperty.call(data, "fechaEnvioSunat")) {
    grState.sunatFechaEnvio = data.fechaEnvioSunat;
  }
  if (Object.prototype.hasOwnProperty.call(data, "fechaRespuestaSunat")) {
    grState.sunatFechaRespuesta = data.fechaRespuestaSunat;
  }
  if (Object.prototype.hasOwnProperty.call(data, "cdrCodigo")) {
    grState.cdrCodigo = data.cdrCodigo;
  }
  if (Object.prototype.hasOwnProperty.call(data, "cdrDescripcion")) {
    grState.cdrDescripcion = data.cdrDescripcion;
  }
  renderSunatEstadoLabel();
}

function actualizarAccionesSunat() {
  const estadoLocal = normalizarEstado(grState.guiaEstado);
  const sunatEstado = normalizarEstado(grState.sunatEstado);
  const emitida = ["EMITIDA", "APROBADA"].includes(estadoLocal);
  const anulada = estadoLocal === "ANULADA";
  const enviarVisible = emitida && !anulada && sunatEstado !== "ACEPTADO";
  const enviarBtn = document.getElementById("grEnviarSunatBtn");
  if (enviarBtn) {
    enviarBtn.classList.toggle("d-none", !enviarVisible);
    enviarBtn.disabled = grState.isSubmitting || !enviarVisible;
  }
  const emitirBtn = document.getElementById("grEmitirBtn");
  if (emitirBtn) {
    emitirBtn.classList.toggle("d-none", emitida);
  }
  const sunatBtn = document.getElementById("grSunatBtn");
  const sunatVisible = SUNAT_ESTADOS_FINALES.includes(sunatEstado);
  if (sunatBtn) {
    sunatBtn.classList.toggle("d-none", !sunatVisible);
  }
}

async function refrescarGuia() {
  if (!grState.guiaId) return null;
  try {
    const resp = await window.http.get(`/api/guias-remision/${grState.guiaId}`);
    actualizarGuiaInfo(resp.data || {});
    return resp.data || null;
  } catch (e) {
    console.error("Error refrescando guia", e?.response || e);
    return null;
  }
}

function mostrarError(msg) {
  const alertEl = document.getElementById("grAlert");
  if (alertEl) {
    alertEl.textContent = msg || "Error inesperado";
    alertEl.classList.remove("d-none");
  }
  ocultarInfo();
  setEstadoCarga("Error");
  const btn = document.getElementById("grGuardarBtn");
  if (btn) btn.disabled = true;
  const emitirBtn = document.getElementById("grEmitirBtn");
  if (emitirBtn) emitirBtn.disabled = true;
  const enviarBtn = document.getElementById("grEnviarSunatBtn");
  if (enviarBtn) enviarBtn.disabled = true;
}

function mostrarInfo(msg, variant = "info") {
  const infoEl = document.getElementById("grInfoAlert");
  if (!infoEl) return;
  infoEl.textContent = msg || "";
  infoEl.classList.remove("d-none", "alert-info", "alert-success", "alert-warning");
  infoEl.classList.add(`alert-${variant}`);
}

function ocultarInfo() {
  const infoEl = document.getElementById("grInfoAlert");
  if (!infoEl) return;
  infoEl.textContent = "";
  infoEl.classList.add("d-none");
}

function getValue(id) {
  const el = document.getElementById(id);
  return el ? String(el.value || "").trim() : "";
}

function setValue(id, value) {
  const el = document.getElementById(id);
  if (!el) return;
  el.value = value == null ? "" : value;
}

function setText(id, value) {
  const el = document.getElementById(id);
  if (!el) return;
  el.textContent = value == null ? "" : value;
}

function toNumber(valor) {
  const n = Number(valor);
  return Number.isNaN(n) ? null : n;
}

function limpiarTexto(valor) {
  const texto = String(valor || "").trim();
  return texto || "";
}

function formatearCantidad(valor) {
  if (valor == null || valor === "") return "-";
  const num = Number(valor);
  if (Number.isNaN(num)) return String(valor);
  return Number.isInteger(num) ? String(num) : num.toFixed(2);
}

function formatearMoneda(valor) {
  if (valor == null || valor === "") return "-";
  const num = Number(valor);
  if (Number.isNaN(num)) return "-";
  return `S/ ${num.toFixed(2)}`;
}

function obtenerEstadoInfo(texto) {
  const raw = String(texto || "");
  const estado = raw.trim().toUpperCase();
  const labels = {
    REGISTRADA: "Pendiente",
    BORRADOR: "Pendiente",
    EMITIDA: "Emitida",
    CONFIRMADA: "Confirmada",
    ANULADA: "Anulada",
    CANCELADA: "Anulada"
  };
  const label = labels[estado] || raw || "";
  let variant = "warning";
  if (["EMITIDA", "CONFIRMADA", "LISTO"].includes(estado)) {
    variant = "success";
  } else if (["ANULADA", "CANCELADA", "ERROR"].includes(estado)) {
    variant = "danger";
  }
  return { label, variant };
}

function normalizarEstado(valor) {
  return String(valor || "").trim().toUpperCase();
}

function sunatLabel(estado) {
  const labels = {
    PENDIENTE: "PENDIENTE",
    ENVIADO: "ENVIADO",
    ACEPTADO: "ACEPTADO",
    OBSERVADO: "OBSERVADO",
    RECHAZADO: "RECHAZADO",
    ERROR: "ERROR"
  };
  return labels[estado] || (estado ? estado : "-");
}

function sunatClase(estado) {
  if (estado === "ACEPTADO") return "npn-listado-estado--success";
  if (estado === "RECHAZADO" || estado === "ERROR") return "npn-listado-estado--danger";
  return "npn-listado-estado--warning";
}

function renderSunatEstadoLabel() {
  const labelEl = document.getElementById("grSunatEstadoLabel");
  if (!labelEl) return;
  if (!grState.guiaId) {
    labelEl.textContent = "";
    return;
  }
  const estado = normalizarEstado(grState.sunatEstado || "PENDIENTE");
  const label = sunatLabel(estado);
  labelEl.textContent = `SUNAT: ${label}`;
}

function formatSunatValue(value) {
  if (value == null) return "-";
  const texto = String(value);
  return texto.trim() ? texto : "-";
}

function formatSunatDate(value) {
  if (!value) return "-";
  if (window.DateUtils?.formatDateTime) {
    const formatted = window.DateUtils.formatDateTime(value);
    return formatted || "-";
  }
  return String(value);
}

function ensureSunatModal() {
  const modalEl = document.getElementById("grSunatModal");
  if (!modalEl || !window.bootstrap?.Modal) return null;
  grSunatModalInstance = bootstrap.Modal.getOrCreateInstance(modalEl);
  return grSunatModalInstance;
}

function abrirSunatModal() {
  if (!grState.guiaId) return;
  ensureSunatModal();
  resetSunatModal();
  renderSunatModal(grState);
  grSunatModalInstance?.show();
}

function resetSunatModal() {
  setText("grSunatModalNumero", grState.numero ? `(${grState.numero})` : (grState.guiaId ? `(#${grState.guiaId})` : ""));
  const loader = document.getElementById("grSunatModalLoader");
  const errorEl = document.getElementById("grSunatModalError");
  const content = document.getElementById("grSunatModalContent");
  if (loader) loader.classList.remove("d-none");
  if (errorEl) {
    errorEl.textContent = "";
    errorEl.classList.add("d-none");
  }
  if (content) content.classList.add("d-none");
}

function renderSunatModal(data) {
  const loader = document.getElementById("grSunatModalLoader");
  const errorEl = document.getElementById("grSunatModalError");
  const content = document.getElementById("grSunatModalContent");
  if (loader) loader.classList.add("d-none");
  if (errorEl) {
    errorEl.textContent = "";
    errorEl.classList.add("d-none");
  }
  if (content) content.classList.remove("d-none");

  const numero = data?.numero || construirNumero(data?.serie, data?.correlativo);
  setSunatText("grSunatNumeroValue", numero);
  setSunatText("grSunatSerieValue", data?.serie);
  setSunatText("grSunatCorrelativoValue", data?.correlativo != null ? String(data.correlativo).padStart(8, "0") : null);
  setSunatEstadoValue(data?.sunatEstado);
  setSunatText("grSunatMensajeValue", data?.sunatMensaje);
  setSunatText("grSunatTicketValue", data?.sunatTicket);
  setSunatText("grSunatHashValue", data?.sunatHash);
  setSunatText("grSunatFechaEnvioValue", formatSunatDate(data?.sunatFechaEnvio || data?.fechaEnvioSunat));
  setSunatText("grSunatFechaRespuestaValue", formatSunatDate(data?.sunatFechaRespuesta || data?.fechaRespuestaSunat));
  setSunatText("grSunatXmlPathValue", data?.sunatXmlPath);
  setSunatText("grSunatZipPathValue", data?.sunatZipPath);
  setSunatText("grSunatCdrNombreValue", data?.sunatCdrNombre);
  setSunatText("grSunatCdrPathValue", data?.sunatCdrPath);

  toggleCdrRow("grSunatCdrCodigoRow", "grSunatCdrCodigoValue", data?.cdrCodigo);
  toggleCdrRow("grSunatCdrDescripcionRow", "grSunatCdrDescripcionValue", data?.cdrDescripcion);

  toggleDownloadButton("grSunatXmlDownloadBtn", Boolean(data?.sunatXmlPath));
  toggleDownloadButton("grSunatZipDownloadBtn", Boolean(data?.sunatZipPath));
  toggleDownloadButton("grSunatCdrDownloadBtn", Boolean(data?.sunatCdrPath || data?.sunatCdrNombre));
}

function setSunatText(id, value) {
  const el = document.getElementById(id);
  if (!el) return;
  el.textContent = formatSunatValue(value);
}

function setSunatEstadoValue(value) {
  const el = document.getElementById("grSunatEstadoValue");
  if (!el) return;
  const estado = normalizarEstado(value);
  if (!estado) {
    el.className = "text-muted fw-semibold";
    el.textContent = "-";
    return;
  }
  el.className = `npn-listado-estado ${sunatClase(estado)}`;
  el.textContent = sunatLabel(estado);
}

function toggleCdrRow(rowId, valueId, value) {
  const row = document.getElementById(rowId);
  const hasValue = value != null && String(value).trim() !== "";
  if (row) row.classList.toggle("d-none", !hasValue);
  setSunatText(valueId, value);
}

function toggleDownloadButton(btnId, enabled) {
  const btn = document.getElementById(btnId);
  if (!btn) return;
  btn.disabled = !enabled;
}

async function descargarSunatArchivo(tipo, btn) {
  if (!grState.guiaId) return;
  const rutas = {
    xml: "signed-xml",
    zip: "zip",
    cdr: "cdr"
  };
  const endpoint = rutas[tipo];
  if (!endpoint) return;
  const originalHtml = btn?.innerHTML || "";
  if (btn) {
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Descargando';
  }
  try {
    const resp = await window.http.get(`/api/guias-remision/${grState.guiaId}/sunat-evidence/${endpoint}`, {
      responseType: "blob"
    });
    const contentType = tipo === "xml" ? "application/xml" : "application/zip";
    const blob = new Blob([resp.data], { type: contentType });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    const fallbackName = resolveSunatFileName(tipo);
    link.href = url;
    link.download = resolveFileName(resp.headers, fallbackName);
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
  } catch (e) {
    console.error("Error descargando evidencia SUNAT", e?.response || e);
    const msg = e?.response?.data?.message || "No se pudo descargar evidencia SUNAT";
    toastError(msg);
  } finally {
    if (btn) {
      btn.disabled = false;
      btn.innerHTML = originalHtml || "Descargar";
    }
  }
}

function resolveSunatFileName(tipo) {
  if (tipo === "xml") {
    return filenameFromPath(grState.sunatXmlPath, "gre.xml");
  }
  if (tipo === "zip") {
    return filenameFromPath(grState.sunatZipPath, "gre.zip");
  }
  if (tipo === "cdr") {
    const fallback = grState.sunatCdrNombre || "cdr.zip";
    return filenameFromPath(grState.sunatCdrPath, fallback);
  }
  return "evidencia.zip";
}

function resolveFileName(headers, fallback) {
  const disposition = headers?.["content-disposition"] || headers?.["Content-Disposition"];
  if (disposition) {
    const match = /filename=\"?([^\";]+)\"?/i.exec(disposition);
    if (match && match[1]) {
      return match[1];
    }
  }
  return fallback;
}

function filenameFromPath(path, fallback) {
  if (!path) return fallback;
  const idx = path.lastIndexOf("/");
  if (idx >= 0 && idx + 1 < path.length) {
    return path.slice(idx + 1);
  }
  return path;
}

function esc(texto) {
  if (texto == null) return "";
  return String(texto)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/\"/g, "&quot;")
    .replace(/'/g, "&#039;");
}

function escAttr(valor) {
  if (valor == null) return "";
  return String(valor)
    .replace(/&/g, "&amp;")
    .replace(/\"/g, "&quot;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;");
}

function toastSuccess(msg) {
  if (window.UIFeedback?.toastSuccess) {
    window.UIFeedback.toastSuccess(msg);
    return;
  }
  if (typeof window.showToast === "function") {
    window.showToast(msg, 3500, "success");
  }
}

function toastError(msg) {
  if (window.UIFeedback?.toastError) {
    window.UIFeedback.toastError(msg);
    return;
  }
  if (typeof window.showToast === "function") {
    window.showToast(msg, 5500, "danger");
  }
}
