
package prog2.policia_frontend.views;

import java.util.List;
import java.util.Map;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;

import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import prog2.policia_frontend.clients.AsaltanteClient;
import prog2.policia_frontend.clients.BandaClient;
import prog2.policia_frontend.components.PaginadorGrid;
import prog2.policia_frontend.dtos.AsaltanteDTO;
import prog2.policia_frontend.dtos.AbogadoDisponibleDTO;
import prog2.policia_frontend.dtos.ResultadoAsignacionAbogadoDTO;
import prog2.policia_frontend.dtos.BandaDTO;
import prog2.policia_frontend.layouts.MainLayout;
import prog2.policia_frontend.security.PermisosInterfaz;
import prog2.policia_frontend.utils.NormalizadorBusqueda;
import prog2.policia_frontend.utils.ErrorBackendUtils;
import prog2.policia_frontend.utils.NotificacionUtils;

// Pantalla utilizada para administrar asaltantes.
@Route(value = "asaltantes", layout = MainLayout.class)
@PageTitle("Asaltantes | Sistema Policial")
public class AsaltantesView extends VerticalLayout implements BeforeEnterObserver {

    private final AsaltanteClient asaltanteClient;
    private final BandaClient bandaClient;
    private final PermisosInterfaz permisosInterfaz;
    private final Grid<AsaltanteDTO> tabla = new Grid<>(AsaltanteDTO.class, false);
    private final PaginadorGrid<AsaltanteDTO> paginador = new PaginadorGrid<>(tabla, 10);
    private final Select<String> criterioBusqueda = new Select<>();
    private final com.vaadin.flow.component.textfield.TextField valorBusqueda = new com.vaadin.flow.component.textfield.TextField("Buscar");
    private List<AsaltanteDTO> datosBusqueda = List.of();
    private final Select<String> filtroEstado = new Select<>();
    private final Button botonNuevo = new Button("Nuevo asaltante");

    public AsaltantesView(AsaltanteClient asaltanteClient, BandaClient bandaClient, PermisosInterfaz permisosInterfaz) {
        this.asaltanteClient = asaltanteClient;
        this.bandaClient = bandaClient;
        this.permisosInterfaz = permisosInterfaz;
        configurarFiltros();
        configurarTabla();
        configurarVista();
    }

    private void configurarFiltros() {
        configurarBusqueda();
        filtroEstado.setLabel("Estado");
        filtroEstado.setItems("Todos", "Activos", "Inactivos");
        filtroEstado.setValue("Todos");
    }

    private void configurarTabla() {
        tabla.addColumn(AsaltanteDTO::getCodigo).setHeader("Código").setAutoWidth(true);
        tabla.addColumn(new com.vaadin.flow.function.ValueProvider<AsaltanteDTO, String>() {
            @Override
            public String apply(AsaltanteDTO asaltante) {
                return asaltante.getAbogadoDefensorCodigo() == null ? "Sin abogado" : asaltante.getAbogadoDefensorCodigo();
            }
        }).setHeader("Abogado defensor").setAutoWidth(true);
        tabla.addColumn(AsaltanteDTO::getNombre).setHeader("Nombre").setAutoWidth(true).setFlexGrow(1);
        tabla.addColumn(asaltante -> asaltante.getBandaCodigo() != null ? asaltante.getBandaCodigo() : "Sin banda").setHeader("Banda").setAutoWidth(true);
        tabla.addColumn(asaltante -> Boolean.TRUE.equals(asaltante.getActivo()) ? "Activo" : "Inactivo").setHeader("Estado").setAutoWidth(true);
        tabla.addColumn(asaltante -> asaltante.getMotivoBaja() != null ? asaltante.getMotivoBaja() : "-").setHeader("Motivo de baja").setAutoWidth(true);
        tabla.addComponentColumn(this::crearBotonesAccion).setHeader("Acciones").setAutoWidth(true);

        if (permisosInterfaz.puedeConsultarBandas()) {
            tabla.addComponentColumn(asaltante -> {
                Button boton = new Button("Ver banda", evento -> verBanda(asaltante));
                boton.setEnabled(asaltante.getBandaCodigo() != null && !asaltante.getBandaCodigo().isBlank());
                return boton;
            }).setAutoWidth(true);
        }

        tabla.setSizeFull();
        tabla.addThemeVariants(GridVariant.LUMO_COMPACT);
    }

    private Component crearBotonesAccion(AsaltanteDTO asaltante) {
        Button abogado = new Button("Asignar Abogado", new com.vaadin.flow.component.ComponentEventListener<com.vaadin.flow.component.ClickEvent<Button>>() {
            @Override
            public void onComponentEvent(com.vaadin.flow.component.ClickEvent<Button> evento) { abrirAsignacionAbogado(asaltante); }
        });
        abogado.setVisible(permisosInterfaz.puedeAsignarAbogados());
        Button botonVerCasos = new Button("Ver casos", evento -> verCasos(asaltante));
        botonVerCasos.setVisible(permisosInterfaz.puedeConsultarCasosJudiciales());

        if (!puedeEscribir()) {
            return new HorizontalLayout(botonVerCasos, abogado);
        }

        boolean estaActivo = Boolean.TRUE.equals(asaltante.getActivo());

        Button botonModificar = new Button("Modificar");
        Button botonBaja = new Button(estaActivo ? "Dar de baja" : "Baja definitiva");

        botonModificar.setEnabled(estaActivo);
        botonBaja.setEnabled(estaActivo);

        if (estaActivo) {
            botonModificar.addClickListener(evento -> abrirFormulario(asaltante));
            botonBaja.addClickListener(evento -> abrirConfirmacionBaja(asaltante));
        } else {
            botonModificar.setTooltipText("Los asaltantes inactivos no pueden modificarse.");
            botonBaja.setTooltipText("El backend no permite reactivar asaltantes.");
        }

        return new HorizontalLayout(botonVerCasos, botonModificar, botonBaja, abogado);
    }

    private void abrirAsignacionAbogado(AsaltanteDTO asaltante) {
        if (!permisosInterfaz.puedeAsignarAbogados()) { return; }
        try {
            List<AbogadoDisponibleDTO> abogados = asaltanteClient.listarAbogadosDisponibles();
            Dialog dialogo = new Dialog();
            dialogo.setHeaderTitle("Abogado de " + asaltante.getCodigo());
            ComboBox<AbogadoDisponibleDTO> campo = new ComboBox<>("Abogado activo");
            campo.setItems(abogados);
            campo.setItemLabelGenerator(new com.vaadin.flow.component.ItemLabelGenerator<AbogadoDisponibleDTO>() {
                @Override
                public String apply(AbogadoDisponibleDTO abogado) { return abogado.getCodigo() + " - " + abogado.getNombre(); }
            });
            campo.setWidthFull();
            for (AbogadoDisponibleDTO abogado : abogados) {
                if (abogado.getCodigo().equals(asaltante.getAbogadoDefensorCodigo())) { campo.setValue(abogado); }
            }
            Paragraph actual = new Paragraph("Asignado actualmente: " + (asaltante.getAbogadoDefensorCodigo() == null ? "Sin abogado" : asaltante.getAbogadoDefensorCodigo()));
            Button guardar = new Button("Guardar asignación", new com.vaadin.flow.component.ComponentEventListener<com.vaadin.flow.component.ClickEvent<Button>>() {
                @Override
                public void onComponentEvent(com.vaadin.flow.component.ClickEvent<Button> evento) {
                    if (campo.getValue() == null) {
                        campo.setInvalid(true); campo.setErrorMessage("Seleccione un abogado activo."); return;
                    }
                    try {
                        ResultadoAsignacionAbogadoDTO resultado = asaltanteClient.asignarAbogado(asaltante.getCodigo(), campo.getValue().getCodigo());
                        dialogo.close(); cargarAsaltantes(); NotificacionUtils.mostrarExito(resultado.getMensaje());
                    } catch (RestClientResponseException ex) { mostrarErrorOperacion(ex); }
                    catch (ResourceAccessException ex) { NotificacionUtils.mostrarAdvertencia("No se puede conectar con el backend."); }
                }
            });
            Button desvincular = new Button("Desvincular", new com.vaadin.flow.component.ComponentEventListener<com.vaadin.flow.component.ClickEvent<Button>>() {
                @Override
                public void onComponentEvent(com.vaadin.flow.component.ClickEvent<Button> evento) {
                    try {
                        ResultadoAsignacionAbogadoDTO resultado = asaltanteClient.desvincularAbogado(asaltante.getCodigo());
                        dialogo.close(); cargarAsaltantes(); NotificacionUtils.mostrarExito(resultado.getMensaje());
                    } catch (RestClientResponseException ex) { mostrarErrorOperacion(ex); }
                    catch (ResourceAccessException ex) { NotificacionUtils.mostrarAdvertencia("No se puede conectar con el backend."); }
                }
            });
            desvincular.setEnabled(asaltante.getAbogadoDefensorCodigo() != null);
            Button cancelar = new Button("Cancelar", new com.vaadin.flow.component.ComponentEventListener<com.vaadin.flow.component.ClickEvent<Button>>() {
                @Override
                public void onComponentEvent(com.vaadin.flow.component.ClickEvent<Button> evento) { dialogo.close(); }
            });
            dialogo.add(new VerticalLayout(actual, campo, new HorizontalLayout(guardar, desvincular, cancelar)));
            dialogo.open();
        } catch (RestClientResponseException ex) { mostrarErrorOperacion(ex); }
        catch (ResourceAccessException ex) { NotificacionUtils.mostrarAdvertencia("No se pueden consultar los abogados disponibles."); }
    }

    private void verCasos(AsaltanteDTO asaltante) {
        UI.getCurrent().navigate(CasosJudicialesView.class, QueryParameters.simple(Map.of("asaltante", asaltante.getCodigo())));
    }

    private void configurarVista() {
        H2 titulo = new H2("Asaltantes");

        botonNuevo.addClickListener(evento -> abrirFormulario(null));
        botonNuevo.setVisible(puedeEscribir());

        HorizontalLayout filtros = crearBarraBusqueda();
        filtros.setAlignItems(Alignment.END);

        setSizeFull();
        add(titulo, botonNuevo, filtros, tabla, paginador.getControles());
        expand(tabla);
    }

    private void abrirFormulario(AsaltanteDTO asaltante) {
        boolean esCreacion = asaltante == null;
        boolean puedeConsultarBandas = permisosInterfaz.puedeConsultarBandas();
        List<BandaDTO> bandasActivas = List.of();

        if (puedeConsultarBandas) {
            try {
                bandasActivas = bandaClient.listar(true);
            } catch (RestClientResponseException excepcion) {
                mostrarErrorOperacion(excepcion);
                return;
            } catch (ResourceAccessException excepcion) {
                NotificacionUtils.mostrarInformacion("No se pueden consultar las bandas.");
                return;
            }
        }

        Dialog dialogo = new Dialog();
        dialogo.setHeaderTitle(esCreacion ? "Nuevo asaltante" : "Modificar " + asaltante.getCodigo());

        TextField campoNombre = new TextField("Nombre");
        final ComboBox<BandaDTO> campoBanda;

        if (puedeConsultarBandas) {
            campoBanda = new ComboBox<>("Banda");
            campoBanda.setItems(bandasActivas);
            campoBanda.setItemLabelGenerator(BandaDTO::getCodigo);
            campoBanda.setClearButtonVisible(true);
            campoBanda.setPlaceholder("Sin banda");
            campoBanda.setWidthFull();
        } else {
            campoBanda = null;
        }

        if (!esCreacion) {
            campoNombre.setValue(asaltante.getNombre() != null ? asaltante.getNombre() : "");

            if (campoBanda != null) {
                for (BandaDTO banda : bandasActivas) {
                    if (banda.getCodigo() != null && banda.getCodigo().equalsIgnoreCase(asaltante.getBandaCodigo())) {
                        campoBanda.setValue(banda);
                        break;
                    }
                }
            }
        }

        campoNombre.setRequiredIndicatorVisible(true);
        campoNombre.setWidthFull();

        Button botonGuardar = new Button(esCreacion ? "Guardar" : "Guardar cambios");
        Button botonCancelar = new Button("Cancelar", evento -> dialogo.close());

        botonGuardar.addClickListener(evento -> {
            boolean nombreVacio = campoNombre.getValue().isBlank();
            campoNombre.setInvalid(nombreVacio);
            campoNombre.setErrorMessage("El nombre es obligatorio.");

            if (nombreVacio) {
                return;
            }

            BandaDTO bandaSeleccionada = campoBanda != null ? campoBanda.getValue() : null;
            AsaltanteDTO datos = new AsaltanteDTO(campoNombre.getValue().trim(), bandaSeleccionada != null ? bandaSeleccionada.getCodigo() : null);

            boolean quitarBanda = campoBanda != null && !esCreacion
                    && asaltante.getBandaCodigo() != null && bandaSeleccionada == null;
            datos.setQuitarDeBanda(quitarBanda);

            try {
                AsaltanteDTO asaltanteGuardado;

                if (esCreacion) {
                    asaltanteGuardado = asaltanteClient.crear(datos);
                } else {
                    asaltanteGuardado = asaltanteClient.actualizar(asaltante.getCodigo(), datos);
                }

                dialogo.close();
                cargarAsaltantes();

                NotificacionUtils.mostrarExito(esCreacion
                        ? "Asaltante " + asaltanteGuardado.getCodigo() + " creado correctamente."
                        : "Asaltante " + asaltanteGuardado.getCodigo() + " - " + asaltanteGuardado.getNombre() + " modificado correctamente.");

            } catch (RestClientResponseException excepcion) {
                mostrarErrorOperacion(excepcion);
            } catch (ResourceAccessException excepcion) {
                NotificacionUtils.mostrarInformacion("No se puede conectar con el backend.");
            } catch (IllegalArgumentException excepcion) {
                NotificacionUtils.mostrarInformacion(excepcion.getMessage());
            }
        });

        VerticalLayout contenido = new VerticalLayout(campoNombre);
        if (campoBanda != null) {
            contenido.add(campoBanda);
        } else if (!esCreacion && asaltante.getBandaCodigo() != null) {
            contenido.add(new Span("Banda actual: " + asaltante.getBandaCodigo() + " (se conserva)."));
        }
        contenido.add(new HorizontalLayout(botonGuardar, botonCancelar));
        dialogo.add(contenido);
        dialogo.open();
    }

    private void abrirConfirmacionBaja(AsaltanteDTO asaltante) {
        Dialog dialogo = new Dialog();
        dialogo.setHeaderTitle("Baja definitiva de " + asaltante.getCodigo());

        Paragraph mensaje = new Paragraph("La única baja permitida es por fallecimiento y el asaltante no podrá reactivarse.");
        Button botonConfirmar = new Button("Confirmar baja");
        Button botonCancelar = new Button("Cancelar", evento -> dialogo.close());

        botonConfirmar.addClickListener(evento -> {
            try {
                asaltanteClient.darDeBaja(asaltante.getCodigo());
                dialogo.close();
                cargarAsaltantes();
                NotificacionUtils.mostrarInformacion("Asaltante dado de baja definitivamente.");

            } catch (RestClientResponseException excepcion) {
                mostrarErrorOperacion(excepcion);
            } catch (ResourceAccessException excepcion) {
                NotificacionUtils.mostrarInformacion("No se puede conectar con el backend.");
            }
        });

        dialogo.add(new VerticalLayout(mensaje, new HorizontalLayout(botonConfirmar, botonCancelar)));
        dialogo.open();
    }

    private Boolean obtenerEstado() {
        return switch (filtroEstado.getValue()) {
            case "Activos" -> true;
            case "Inactivos" -> false;
            default -> null;
        };
    }

    private boolean puedeEscribir() {
        return permisosInterfaz.puedeModificarAsaltantes();
    }

    private void cargarAsaltantes() {
        datosBusqueda = List.of();
        aplicarFiltros();
        try {
            datosBusqueda = asaltanteClient.listar(null);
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

    private void mostrarErrorOperacion(RestClientResponseException excepcion) {
        NotificacionUtils.mostrarAdvertencia(ErrorBackendUtils.obtenerMensaje(excepcion));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent evento) {
        cargarAsaltantes();
    }

    private void verBanda(AsaltanteDTO asaltante) {
        try {
            for (BandaDTO banda : bandaClient.listar(null)) {
                if (asaltante.getBandaCodigo().equalsIgnoreCase(banda.getCodigo())) {
                    Dialog dialogo = new Dialog();
                    dialogo.setHeaderTitle("Banda " + banda.getCodigo());

                    String estado = Boolean.TRUE.equals(banda.getActivo()) ? "Activa" : "Inactiva";
                    int miembros = banda.getCantMiembros() != null ? banda.getCantMiembros() : 0;

                    VerticalLayout contenido = new VerticalLayout();
                    contenido.add(new Span("Estado: " + estado));
                    contenido.add(new Span("Cantidad de miembros: " + miembros));
                    contenido.add(new Span("Integrantes activos:"));

                    List<AsaltanteDTO> integrantes = bandaClient.listarIntegrantes(banda.getCodigo());

                    if (integrantes.isEmpty()) {
                        contenido.add(new Span("Sin integrantes activos."));
                    } else {
                        for (AsaltanteDTO integrante : integrantes) {
                            contenido.add(new Span(integrante.getNombre() + " (" + integrante.getCodigo() + ")"));
                        }
                    }

                    contenido.add(new Button("Cerrar", evento -> dialogo.close()));
                    dialogo.add(contenido);
                    dialogo.open();
                    return;
                }
            }

            NotificacionUtils.mostrarInformacion("No se encontró la banda.");

        } catch (RestClientResponseException excepcion) {
            mostrarErrorOperacion(excepcion);
        } catch (ResourceAccessException excepcion) {
            NotificacionUtils.mostrarInformacion("No se pudo consultar la banda.");
        }
    }

    private void configurarBusqueda() {
        criterioBusqueda.setLabel("Criterio de búsqueda");
        criterioBusqueda.setItems("Todas", "Código", "Nombre", "Banda", "Abogado defensor", "Motivo de baja");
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
        List<AsaltanteDTO> filtrados = new java.util.ArrayList<>();
        for (AsaltanteDTO dato : datosBusqueda) {
            if ((obtenerEstado() == null || obtenerEstado().equals(dato.getActivo())) && coincideCriterio(dato, criterio, texto)) {
                filtrados.add(dato);
            }
        }
        paginador.setItems(filtrados);
    }

    private boolean coincideCriterio(AsaltanteDTO dato, String criterio, String texto) {
        if ("Código".equals(criterio)) { return NormalizadorBusqueda.normalizar(dato.getCodigo()).contains(texto); }
        if ("Nombre".equals(criterio)) { return NormalizadorBusqueda.normalizar(dato.getNombre()).contains(texto); }
        if ("Banda".equals(criterio)) { return NormalizadorBusqueda.normalizar(dato.getBandaCodigo()).contains(texto); }
        if ("Abogado defensor".equals(criterio)) { return NormalizadorBusqueda.normalizar(dato.getAbogadoDefensorCodigo()).contains(texto); }
        if ("Motivo de baja".equals(criterio)) { return NormalizadorBusqueda.normalizar(dato.getMotivoBaja()).contains(texto); }
        return true;
    }

}
