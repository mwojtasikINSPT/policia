package prog2.policia_frontend.views;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import prog2.policia_frontend.clients.RolClient;
import prog2.policia_frontend.clients.UsuarioClient;
import prog2.policia_frontend.components.PaginadorGrid;
import prog2.policia_frontend.dtos.ResultadoBajaUsuarioDTO;
import prog2.policia_frontend.dtos.RolDTO;
import prog2.policia_frontend.dtos.UsuarioDTO;
import prog2.policia_frontend.dtos.UsuarioFormularioDTO;
import prog2.policia_frontend.layouts.MainLayout;
import prog2.policia_frontend.security.PermisosInterfaz;
import prog2.policia_frontend.utils.NormalizadorBusqueda;
import prog2.policia_frontend.utils.ErrorBackendUtils;
import prog2.policia_frontend.utils.NotificacionUtils;

// Pantalla para consultar y administrar usuarios.
@Route(value = "usuarios", layout = MainLayout.class)
@PageTitle("Usuarios | Sistema Policial")
public class UsuariosView extends VerticalLayout implements BeforeEnterObserver {

    private final UsuarioClient usuarioClient;
    private final RolClient rolClient;
    private final PermisosInterfaz permisosInterfaz;

    private final Grid<UsuarioDTO> tablaUsuarios = new Grid<>(UsuarioDTO.class, false);
    private final PaginadorGrid<UsuarioDTO> paginadorUsuarios = new PaginadorGrid<>(tablaUsuarios, 10);
    private final Select<String> criterioBusqueda = new Select<>();
    private final com.vaadin.flow.component.textfield.TextField valorBusqueda = new com.vaadin.flow.component.textfield.TextField("Buscar");
    private List<UsuarioDTO> datosBusqueda = List.of();
    private final Select<String> filtroEstado = new Select<>();
    private final Button botonNuevoUsuario = new Button("Nuevo usuario");

    public UsuariosView(UsuarioClient usuarioClient, RolClient rolClient, PermisosInterfaz permisosInterfaz) {
        this.usuarioClient = usuarioClient;
        this.rolClient = rolClient;
        this.permisosInterfaz = permisosInterfaz;
        configurarFiltros();
        configurarVista();
        configurarTabla();
    }

    // Configura los filtros por nombre, estado y rol.
    private void configurarFiltros() {
        configurarBusqueda();
        filtroEstado.setLabel("Estado");
        filtroEstado.setItems("Todos", "Activos", "Inactivos");
        filtroEstado.setValue("Todos");
    }

    // Organiza los componentes de la pantalla.
    private void configurarVista() {
        H2 titulo = new H2("Usuarios");
        HorizontalLayout barraFiltros = crearBarraBusqueda();
        barraFiltros.setAlignItems(Alignment.END);

        botonNuevoUsuario.addClickListener(evento -> abrirFormularioNuevo());
        botonNuevoUsuario.setVisible(puedeEscribir());

        setSizeFull();
        add(titulo, botonNuevoUsuario, barraFiltros, tablaUsuarios, paginadorUsuarios.getControles());
    }

    // Define las columnas y acciones según los permisos y el estado.
    private void configurarTabla() {
        tablaUsuarios.addColumn(UsuarioDTO::getCodigo).setHeader("Código").setAutoWidth(true);
        tablaUsuarios.addColumn(UsuarioDTO::getNombre).setHeader("Nombre").setAutoWidth(true);
        tablaUsuarios.addColumn(UsuarioDTO::getEdad).setHeader("Edad").setAutoWidth(true);
        tablaUsuarios.addColumn(usuario -> usuario.getFechaNacimiento() != null ? usuario.getFechaNacimiento().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "").setHeader("Fecha de nacimiento").setAutoWidth(true);
        tablaUsuarios.addColumn(UsuarioDTO::getRol).setHeader("Rol").setAutoWidth(true);
        tablaUsuarios.addColumn(usuario -> Boolean.TRUE.equals(usuario.getActivo()) ? "Activo" : "Inactivo").setHeader("Estado").setAutoWidth(true);
        tablaUsuarios.addColumn(usuario -> usuario.getMotivoBaja() != null ? usuario.getMotivoBaja() : "-").setHeader("Motivo de baja").setAutoWidth(true);
        tablaUsuarios.addComponentColumn(this::crearBotonesAccion).setHeader("Acciones").setAutoWidth(true);

        tablaUsuarios.setWidthFull();
        tablaUsuarios.setAllRowsVisible(true);
        tablaUsuarios.addThemeVariants(GridVariant.LUMO_COMPACT);
    }

    // Permite modificar, dar de baja o reactivar según corresponda.
    private Component crearBotonesAccion(UsuarioDTO usuario) {
        if (!puedeEscribir()) {
            return new Span("Solo lectura");
        }

        boolean activo = Boolean.TRUE.equals(usuario.getActivo());
        Button botonModificar = new Button("Modificar");
        botonModificar.setEnabled(activo);
        botonModificar.addClickListener(evento -> abrirFormularioEdicion(usuario));

        if (!activo) {
            botonModificar.setTooltipText("Debe reactivar el usuario antes de modificarlo.");
        }

        Button botonEstado = new Button();

        if (activo) {
            botonEstado.setText("Dar de baja");
            botonEstado.addClickListener(evento -> abrirDialogoBaja(usuario));
        } else if ("FALLECIMIENTO".equals(usuario.getMotivoBaja())) {
            botonEstado.setText("No reactivable");
            botonEstado.setEnabled(false);
            botonEstado.setTooltipText("El motivo de baja fue fallecimiento.");
        } else {
            botonEstado.setText("Reactivar");
            botonEstado.addClickListener(evento -> reactivarUsuario(usuario));
        }

        return new HorizontalLayout(botonModificar, botonEstado);
    }

    // Crea el selector de fecha de nacimiento (se puede escribir manual tambien).
    private DatePicker crearCampoFechaNacimiento() {
        DatePicker campo = new DatePicker("Fecha de nacimiento");
        campo.setLocale(java.util.Locale.of("es", "AR"));
        campo.setPlaceholder("dd/mm/aaaa");
        campo.setHelperText("Escribí la fecha: día/mes/año.");
        campo.setRequiredIndicatorVisible(true);
        campo.setMax(LocalDate.now());
        campo.setWidthFull();
        return campo;
    }

    // Valida que la edad esté entre 18 y 70 años para nuevos usuarios.
    private boolean fechaNacimientoInvalida(LocalDate fecha) {
        if (fecha == null || fecha.isAfter(LocalDate.now())) {
            return true;
        }
        int edad = Period.between(fecha, LocalDate.now()).getYears();
        return edad < 18 || edad > 70;
    }

    private void validarCampoFecha(DatePicker campo) {
        LocalDate fecha = campo.getValue();

        if (fecha == null) {
            campo.setInvalid(true);
            campo.setErrorMessage("Ingresá una fecha válida");
            return;
        }

        campo.setInvalid(fechaNacimientoInvalida(fecha));
        campo.setErrorMessage("El usuario debe tener entre 18 y 70 años.");
    }

    // Modifica los datos del usuario y opcionalmente su contraseña.
    private void abrirFormularioEdicion(UsuarioDTO usuario) {
        Dialog dialogo = new Dialog();
        dialogo.setHeaderTitle("Modificar usuario " + usuario.getCodigo());

        TextField campoNombre = new TextField("Nombre");
        campoNombre.setValue(usuario.getNombre() != null ? usuario.getNombre() : "");
        campoNombre.setRequiredIndicatorVisible(true);
        campoNombre.setWidthFull();

        DatePicker campoFechaNacimiento = crearCampoFechaNacimiento();

        if (usuario.getFechaNacimiento() != null) {
            campoFechaNacimiento.setValue(usuario.getFechaNacimiento());
        }

        PasswordField campoPassword = new PasswordField("Nueva contraseña");
        campoPassword.setHelperText("Dejar vacío para conservar la contraseña actual.");
        campoPassword.setWidthFull();

        Button botonGuardar = new Button("Guardar cambios");
        Button botonCancelar = new Button("Cancelar", evento -> dialogo.close());

        botonGuardar.addClickListener(evento -> {
            boolean nombreVacio = campoNombre.getValue().isBlank();
            String nuevaPassword = campoPassword.getValue();
            boolean passwordInvalida = !nuevaPassword.isBlank() && (nuevaPassword.length() < 4 || nuevaPassword.length() > 20);

            validarCampoFecha(campoFechaNacimiento);
            campoNombre.setInvalid(nombreVacio);
            campoNombre.setErrorMessage("El nombre es obligatorio.");
            campoPassword.setInvalid(passwordInvalida);
            campoPassword.setErrorMessage("La contraseña debe tener entre 4 y 20 caracteres.");

            if (nombreVacio || passwordInvalida || campoFechaNacimiento.isInvalid()) {
                return;
            }

            String passwordParaEnviar = nuevaPassword.isBlank() ? null : nuevaPassword;
            UsuarioFormularioDTO datos = new UsuarioFormularioDTO(campoNombre.getValue().trim(), passwordParaEnviar, null, campoFechaNacimiento.getValue());

            try {
                UsuarioDTO usuarioModificado = usuarioClient.actualizar(usuario.getCodigo(), datos);
                dialogo.close();
                cargarUsuarios();
                NotificacionUtils.mostrarExito("Usuario " + usuarioModificado.getCodigo() + " - " + usuarioModificado.getNombre() + " modificado correctamente.");

            } catch (RestClientResponseException excepcion) {
                mostrarErrorOperacion(excepcion);
            } catch (ResourceAccessException excepcion) {
                NotificacionUtils.mostrarInformacion("No se puede conectar con el backend.");
            } catch (IllegalArgumentException excepcion) {
                NotificacionUtils.mostrarInformacion(excepcion.getMessage());
            }
        });

        dialogo.add(new VerticalLayout(campoNombre, campoFechaNacimiento, campoPassword, new HorizontalLayout(botonGuardar, botonCancelar)));
        dialogo.open();
    }

    // Crea usuarios con rol, contraseña y fecha de nacimiento obligatorios.
    private void abrirFormularioNuevo() {
        List<RolDTO> rolesActivos;

        try {
            rolesActivos = rolClient.listar(true);
        } catch (RestClientResponseException excepcion) {
            mostrarErrorOperacion(excepcion);
            return;
        } catch (ResourceAccessException excepcion) {
            NotificacionUtils.mostrarInformacion("No se pueden consultar los roles.");
            return;
        }

        if (rolesActivos.isEmpty()) {
            NotificacionUtils.mostrarInformacion("No existen roles activos disponibles.");
            return;
        }

        Dialog dialogo = new Dialog();
        dialogo.setHeaderTitle("Crear nuevo usuario");

        TextField campoNombre = new TextField("Nombre");
        PasswordField campoPassword = new PasswordField("Contraseña");
        DatePicker campoFechaNacimiento = crearCampoFechaNacimiento();

        Select<RolDTO> campoRol = new Select<>();
        campoRol.setLabel("Rol");
        campoRol.setItemLabelGenerator(RolDTO::getNombre);
        campoRol.setItems(rolesActivos);

        campoNombre.setRequiredIndicatorVisible(true);
        campoPassword.setRequiredIndicatorVisible(true);
        campoRol.setRequiredIndicatorVisible(true);

        campoNombre.setWidthFull();
        campoPassword.setWidthFull();
        campoRol.setWidthFull();

        campoRol.addValueChangeListener(evento -> campoFechaNacimiento.setInvalid(false));

        Button botonGuardar = new Button("Guardar");
        Button botonCancelar = new Button("Cancelar", evento -> dialogo.close());

        botonGuardar.addClickListener(evento -> {
            boolean nombreVacio = campoNombre.getValue().isBlank();
            boolean passwordVacio = campoPassword.getValue().isBlank();
            boolean passwordInvalida = passwordVacio || campoPassword.getValue().length() < 4 || campoPassword.getValue().length() > 20;
            boolean rolVacio = campoRol.getValue() == null;

            campoNombre.setInvalid(nombreVacio);
            campoNombre.setErrorMessage("El nombre es obligatorio.");
            campoPassword.setInvalid(passwordInvalida);
            campoPassword.setErrorMessage("La contraseña debe tener entre 4 y 20 caracteres.");
            campoRol.setInvalid(rolVacio);
            campoRol.setErrorMessage("Debe seleccionar un rol.");
            validarCampoFecha(campoFechaNacimiento);

            if (nombreVacio || passwordInvalida || rolVacio || campoFechaNacimiento.isInvalid()) {
                return;
            }

            RolDTO rolSeleccionado = campoRol.getValue();

            try {
                UsuarioFormularioDTO datosUsuario = new UsuarioFormularioDTO(campoNombre.getValue().trim(), campoPassword.getValue(), rolSeleccionado.getNombre(), campoFechaNacimiento.getValue());
                UsuarioDTO creado = usuarioClient.crear(datosUsuario);

                dialogo.close();
                cargarUsuarios();
                NotificacionUtils.mostrarExito("Usuario creado correctamente. Código: " + creado.getCodigo());

            } catch (RestClientResponseException excepcion) {
                mostrarErrorOperacion(excepcion);
            } catch (ResourceAccessException excepcion) {
                NotificacionUtils.mostrarInformacion("No se puede conectar con el backend.");
            } catch (IllegalArgumentException excepcion) {
                NotificacionUtils.mostrarInformacion(excepcion.getMessage());
            }
        });

        dialogo.add(new VerticalLayout(campoNombre, campoPassword, campoRol, campoFechaNacimiento, new HorizontalLayout(botonGuardar, botonCancelar)));
        dialogo.open();
    }

    // Solicita el motivo antes de dar de baja un usuario.
    private void abrirDialogoBaja(UsuarioDTO usuario) {
        Dialog dialogo = new Dialog();
        dialogo.setHeaderTitle("Dar de baja a " + usuario.getNombre());

        Select<String> campoMotivo;
        try {
            campoMotivo = crearCampoMotivo();
        } catch (RestClientResponseException excepcion) {
            mostrarErrorOperacion(excepcion);
            return;
        } catch (ResourceAccessException excepcion) {
            NotificacionUtils.mostrarInformacion("No se pueden consultar los motivos de baja.");
            return;
        }

        Button botonConfirmar = new Button("Confirmar baja");
        Button botonCancelar = new Button("Cancelar", evento -> dialogo.close());

        botonConfirmar.addClickListener(evento -> {
            if (!validarMotivo(campoMotivo)) {
                return;
            }

            darDeBajaUsuario(usuario, campoMotivo.getValue(), dialogo, false);
        });

        dialogo.add(campoMotivo, new HorizontalLayout(botonConfirmar, botonCancelar));
        dialogo.open();
    }

    private void darDeBajaUsuario(UsuarioDTO usuario, String motivo, Dialog dialogo, boolean confirmarFiscalia) {
        try {
            ResultadoBajaUsuarioDTO resultado = usuarioClient.darDeBaja(usuario.getCodigo(), motivo, confirmarFiscalia);
            dialogo.close(); cargarUsuarios();
            NotificacionUtils.mostrarExito(resultado == null ? "Usuario dado de baja." : resultado.getMensaje());
        } catch (RestClientResponseException ex) {
            if (!confirmarFiscalia && ErrorBackendUtils.tieneCodigo(ex, "CONFIRMACION_FISCALIA_REQUERIDA")) {
                ConfirmDialog confirmacion = new ConfirmDialog();
                confirmacion.setHeader("Dar de baja y desvincular casos");
                confirmacion.setText("Los casos asignados quedarán sin fiscal. Las pruebas y su autoría se conservarán. "
                        + "Reactivar al usuario no recuperará las asignaciones. ¿Desea continuar?");
                confirmacion.setCancelable(true); confirmacion.setCancelText("Cancelar");
                confirmacion.setConfirmText("Confirmar baja y desvinculación");
                confirmacion.addConfirmListener(e -> darDeBajaUsuario(usuario, motivo, dialogo, true));
                confirmacion.open();
            } else if (ErrorBackendUtils.tieneCodigo(ex, "VigilanteConContratoFuturoException")) {
                dialogo.close(); mostrarContratosPendientes(usuario);
            } else { mostrarErrorOperacion(ex); }
        } catch (ResourceAccessException ex) {
            NotificacionUtils.mostrarInformacion("No se puede conectar con el backend.");
        } catch (IllegalArgumentException ex) { NotificacionUtils.mostrarInformacion(ex.getMessage()); }
    }

    // Orienta la reasignación sin ejecutar automáticamente la baja.
    private void mostrarContratosPendientes(UsuarioDTO usuario) {
        Dialog dialogo = new Dialog();
        dialogo.setHeaderTitle("Contratos pendientes");
        dialogo.add(new com.vaadin.flow.component.html.Paragraph(
                "No se puede dar de baja al vigilante porque tiene contratos pendientes. "
                + "Debe reasignarlos antes de volver a solicitar la baja."));
        Button cancelar = new Button("Cancelar", evento -> dialogo.close());
        Button verContratos = new Button("Ver contratos pendientes", evento -> {
            dialogo.close();
            com.vaadin.flow.component.UI.getCurrent().navigate(ContratosVigilanciaView.class,
                    com.vaadin.flow.router.QueryParameters.simple(java.util.Map.of(
                            "vigilante", usuario.getCodigo(), "pendientes", "true")));
        });
        dialogo.add(new HorizontalLayout(cancelar, verContratos));
        dialogo.open();
    }

    // Expone los motivos de baja disponibles.
    private Select<String> crearCampoMotivo() {
        Select<String> campoMotivo = new Select<>();
        campoMotivo.setLabel("Motivo de baja");
        campoMotivo.setItems(usuarioClient.listarMotivosBaja());
        campoMotivo.setRequiredIndicatorVisible(true);
        return campoMotivo;
    }

    private boolean validarMotivo(Select<String> campoMotivo) {
        String motivo = campoMotivo.getValue();
        boolean motivoVacio = motivo == null || motivo.isBlank();
        campoMotivo.setInvalid(motivoVacio);
        campoMotivo.setErrorMessage("Debe seleccionar un motivo.");
        return !motivoVacio;
    }

    // Reactiva usuarios cuya baja permite reincorporación.
    private void reactivarUsuario(UsuarioDTO usuario) {
        try {
            usuarioClient.reactivar(usuario.getCodigo());
            cargarUsuarios();
            NotificacionUtils.mostrarExito("Usuario reactivado correctamente.");

        } catch (RestClientResponseException excepcion) {
            mostrarErrorOperacion(excepcion);
        } catch (ResourceAccessException excepcion) {
            NotificacionUtils.mostrarInformacion("No se puede conectar con el backend.");
        } catch (IllegalArgumentException excepcion) {
            NotificacionUtils.mostrarInformacion(excepcion.getMessage());
        }
    }

    // Carga roles disponibles o los obtiene de los usuarios si no hay permiso de consulta.


    private Boolean obtenerEstadoSeleccionado() {
        return switch (filtroEstado.getValue()) {
            case "Activos" ->
                true;
            case "Inactivos" ->
                false;
            default ->
                null;
        };
    }

    // Filtra los usuarios por nombre, estado y rol, ordenándolos por código.
    private void cargarUsuarios() {
        datosBusqueda = List.of();
        aplicarFiltros();
        try {
            datosBusqueda = usuarioClient.listar(null);
            aplicarFiltros();
        } catch (RestClientResponseException excepcion) {
            datosBusqueda = List.of();
            mostrarErrorOperacion(excepcion);
        } catch (ResourceAccessException excepcion) {
            datosBusqueda = List.of();
            NotificacionUtils.mostrarInformacion("No se puede conectar con el backend.");
        } catch (IllegalStateException excepcion) {
            datosBusqueda = List.of();
            NotificacionUtils.mostrarInformacion("Debe iniciar sesión.");
        }
    }

    private boolean puedeEscribir() {
        return permisosInterfaz.puedeModificarUsuarios();
    }

    private void mostrarErrorOperacion(RestClientResponseException excepcion) {
        NotificacionUtils.mostrarAdvertencia(ErrorBackendUtils.obtenerMensaje(excepcion));
    }

    // Carga los filtros y usuarios al ingresar a la vista.
    @Override
    public void beforeEnter(BeforeEnterEvent evento) {
        cargarUsuarios();
    }

    private void configurarBusqueda() {
        criterioBusqueda.setLabel("Criterio de búsqueda");
        criterioBusqueda.setItems("Todas", "Código", "Nombre", "Rol", "Edad", "Fecha de nacimiento", "Motivo de baja");
        criterioBusqueda.setValue("Todas");
        valorBusqueda.setPlaceholder("Ingrese una coincidencia");
        valorBusqueda.setClearButtonVisible(true);
        valorBusqueda.setVisible(false);
        criterioBusqueda.addValueChangeListener(new com.vaadin.flow.component.HasValue.ValueChangeListener<com.vaadin.flow.component.AbstractField.ComponentValueChangeEvent<Select<String>, String>>() {
            @Override public void valueChanged(com.vaadin.flow.component.AbstractField.ComponentValueChangeEvent<Select<String>, String> evento) {
                valorBusqueda.clear();
                valorBusqueda.setVisible(!"Todas".equals(evento.getValue()));
                valorBusqueda.setLabel(evento.getValue());
            }
        });
    }

    private HorizontalLayout crearBarraBusqueda() {
        Button buscar = new Button("Buscar", new com.vaadin.flow.component.ComponentEventListener<com.vaadin.flow.component.ClickEvent<Button>>() {
            @Override public void onComponentEvent(com.vaadin.flow.component.ClickEvent<Button> evento) { aplicarFiltros(); }
        });
        Button limpiar = new Button("Limpiar", new com.vaadin.flow.component.ComponentEventListener<com.vaadin.flow.component.ClickEvent<Button>>() {
            @Override public void onComponentEvent(com.vaadin.flow.component.ClickEvent<Button> evento) {
                criterioBusqueda.setValue("Todas");
                valorBusqueda.clear();
                filtroEstado.setValue("Todos");
                aplicarFiltros();
            }
        });
        HorizontalLayout barra = new HorizontalLayout(criterioBusqueda, valorBusqueda, filtroEstado, buscar, limpiar);
        barra.setAlignItems(HorizontalLayout.Alignment.END);
        return barra;
    }

    private void aplicarFiltros() {
        String criterio = criterioBusqueda.getValue();
        String texto = NormalizadorBusqueda.normalizar(valorBusqueda.getValue());
        List<UsuarioDTO> filtrados = new java.util.ArrayList<>();
        for (UsuarioDTO dato : datosBusqueda) {
            if ((obtenerEstadoSeleccionado() == null || obtenerEstadoSeleccionado().equals(dato.getActivo())) && coincideCriterio(dato, criterio, texto)) {
                filtrados.add(dato);
            }
        }
        filtrados.sort(new Comparator<UsuarioDTO>() {
            @Override public int compare(UsuarioDTO primero, UsuarioDTO segundo) {
                String a = primero.getCodigo();
                String b = segundo.getCodigo();
                if (a == null && b == null) { return 0; }
                if (a == null) { return 1; }
                if (b == null) { return -1; }
                return a.compareToIgnoreCase(b);
            }
        });
        paginadorUsuarios.setItems(filtrados);
    }

    private boolean coincideCriterio(UsuarioDTO dato, String criterio, String texto) {
        if ("Código".equals(criterio)) { return NormalizadorBusqueda.normalizar(dato.getCodigo()).contains(texto); }
        if ("Nombre".equals(criterio)) { return NormalizadorBusqueda.normalizar(dato.getNombre()).contains(texto); }
        if ("Rol".equals(criterio)) { return NormalizadorBusqueda.normalizar(dato.getRol()).contains(texto); }
        if ("Edad".equals(criterio)) { return NormalizadorBusqueda.normalizar(dato.getEdad()).contains(texto); }
        if ("Fecha de nacimiento".equals(criterio)) { return NormalizadorBusqueda.normalizar(dato.getFechaNacimiento()).contains(texto); }
        if ("Motivo de baja".equals(criterio)) { return NormalizadorBusqueda.normalizar(dato.getMotivoBaja()).contains(texto); }
        return true;
    }

}
