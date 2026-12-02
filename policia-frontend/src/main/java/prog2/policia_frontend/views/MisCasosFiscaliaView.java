package prog2.policia_frontend.views;

import java.util.ArrayList;
import java.util.List;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import prog2.policia_frontend.clients.CasoJudicialClient;
import prog2.policia_frontend.clients.PruebasClient;
import prog2.policia_frontend.components.PaginadorGrid;
import prog2.policia_frontend.components.PruebasCulpabilidadDialog;
import prog2.policia_frontend.components.PruebasDefensaDialog;
import prog2.policia_frontend.dtos.AsaltanteDTO;
import prog2.policia_frontend.dtos.CasoJudicialDTO;
import prog2.policia_frontend.dtos.SentenciaAsaltanteDTO;
import prog2.policia_frontend.layouts.MainLayout;
import prog2.policia_frontend.security.PermisosInterfaz;
import prog2.policia_frontend.utils.ErrorBackendUtils;
import prog2.policia_frontend.utils.NormalizadorBusqueda;
import prog2.policia_frontend.utils.NotificacionUtils;

/** Consulta únicamente casos asignados por el backend y sus datos judiciales autorizados. */
@Route(value = "mis-casos-fiscalia", layout = MainLayout.class)
@PageTitle("Mis casos de fiscalía | Sistema Policial")
public class MisCasosFiscaliaView extends VerticalLayout implements BeforeEnterObserver {
    private final CasoJudicialClient client;
    private final PruebasClient pruebasClient;
    private final PermisosInterfaz permisos;
    private final Grid<CasoJudicialDTO> tabla = new Grid<>(CasoJudicialDTO.class, false);
    private final PaginadorGrid<CasoJudicialDTO> paginador = new PaginadorGrid<>(tabla, 10);
    private final Select<String> criterio = new Select<>();
    private final Select<String> estado = new Select<>();
    private final TextField busqueda = new TextField("Buscar");
    private List<CasoJudicialDTO> datos = List.of();

    public MisCasosFiscaliaView(CasoJudicialClient client, PruebasClient pruebasClient, PermisosInterfaz permisos) {
        this.client = client; this.pruebasClient = pruebasClient; this.permisos = permisos;
        tabla.addColumn(CasoJudicialDTO::getCodigo).setHeader("Caso");
        tabla.addColumn(CasoJudicialDTO::getAsaltoCodigo).setHeader("Asalto");
        tabla.addColumn(CasoJudicialDTO::getJuezCodigo).setHeader("Juez");
        tabla.addColumn(CasoJudicialDTO::getEstado).setHeader("Estado");
        tabla.addComponentColumn(c -> {
            Button detalle = new Button("Participantes y sentencias", e -> abrirCaso(c.getCodigo()));
            detalle.setVisible(permisos.puedeLeerPropios("ASALTANTE") || permisos.puedeLeerPropios("SENTENCIA_ASALTANTE"));
            Button pruebas = new Button("Pruebas de culpabilidad", e -> abrirPruebas(c.getCodigo()));
            pruebas.setVisible(permisos.puedeConsultarPruebasCulpabilidad() || permisos.puedePresentarPruebasCulpabilidad());
            return new HorizontalLayout(detalle, pruebas);
        }).setHeader("Consulta");
        for (Grid.Column<CasoJudicialDTO> columna : tabla.getColumns()) {
            columna.setAutoWidth(true);
        }
        criterio.setLabel("Criterio de búsqueda");
        criterio.setItems("Todas", "Código", "Asalto", "Juez"); criterio.setValue("Todas");
        busqueda.setClearButtonVisible(true); busqueda.setVisible(false);
        criterio.addValueChangeListener(e -> {
            busqueda.clear(); busqueda.setVisible(!"Todas".equals(e.getValue())); busqueda.setLabel(e.getValue());
        });
        estado.setLabel("Estado"); estado.setItems("Todos"); estado.setValue("Todos");
        Button limpiar = new Button("Limpiar", e -> {
            criterio.setValue("Todas"); busqueda.clear(); estado.setValue("Todos"); filtrar();
        });
        HorizontalLayout filtros = new HorizontalLayout(criterio, busqueda, estado,
                new Button("Buscar", e -> filtrar()), limpiar, new Button("Actualizar", e -> cargar()));
        filtros.setAlignItems(HorizontalLayout.Alignment.END);
        filtros.setWidth("max-content");
        Scroller desplazamientoFiltros = new Scroller(filtros, Scroller.ScrollDirection.HORIZONTAL);
        desplazamientoFiltros.setWidthFull();
        setSizeFull(); tabla.setSizeFull();
        getStyle().set("overflow", "auto").set("min-width", "0");
        tabla.setMinHeight("260px");
        tabla.setMinWidth("0");
        H2 titulo = new H2("Mis casos de fiscalía");
        add(titulo, desplazamientoFiltros, tabla, paginador.getControles());
        setFlexShrink(0, titulo, desplazamientoFiltros, paginador.getControles());
        expand(tabla);
    }

    private void cargar() {
        datos = List.of(); paginador.setItems(datos);
        try {
            datos = client.listarMisCasosFiscalia();
            List<String> estados = new ArrayList<>(); estados.add("Todos");
            for (CasoJudicialDTO caso : datos) {
                if (caso.getEstado() != null && !estados.contains(caso.getEstado())) { estados.add(caso.getEstado()); }
            }
            String seleccionado = estado.getValue();
            estado.setItems(estados);
            estado.setValue(estados.contains(seleccionado) ? seleccionado : "Todos");
            filtrar();
        } catch (RestClientResponseException | ResourceAccessException ex) { mostrarError(ex); }
    }

    private void filtrar() {
        List<CasoJudicialDTO> filtrados = new ArrayList<>();
        String texto = NormalizadorBusqueda.normalizar(busqueda.getValue());
        for (CasoJudicialDTO caso : datos) {
            if (!"Todos".equals(estado.getValue()) && !estado.getValue().equals(caso.getEstado())) { continue; }
            String valor = switch (criterio.getValue()) {
                case "Código" -> caso.getCodigo();
                case "Asalto" -> caso.getAsaltoCodigo();
                case "Juez" -> caso.getJuezCodigo();
                default -> "";
            };
            if ("Todas".equals(criterio.getValue()) || NormalizadorBusqueda.contiene(valor, texto)) { filtrados.add(caso); }
        }
        paginador.setItems(filtrados);
    }

    private void abrirPruebas(String codigo) {
        try {
            CasoJudicialDTO caso = client.consultarCasoFiscalia(codigo);
            new PruebasCulpabilidadDialog(pruebasClient, permisos, codigo,
                    Boolean.TRUE.equals(caso.getActivo()) && !"CERRADO".equals(caso.getEstado())).open();
        } catch (RestClientResponseException | ResourceAccessException ex) { mostrarError(ex); }
    }

    private void abrirCaso(String codigo) {
        try {
            CasoJudicialDTO caso = client.consultarCasoFiscalia(codigo);
            Dialog dialogo = new Dialog(); dialogo.setHeaderTitle("Caso " + caso.getCodigo());
            dialogo.setWidth("1050px"); dialogo.setMaxWidth("95vw");
            dialogo.setMaxHeight("90vh");
            dialogo.add(new Paragraph("Estado: " + caso.getEstado() + " · Asalto: " + caso.getAsaltoCodigo()));
            if (permisos.puedeLeerPropios("ASALTANTE")) {
                Grid<AsaltanteDTO> participantes = new Grid<>(AsaltanteDTO.class, false);
                participantes.addColumn(AsaltanteDTO::getCodigo).setHeader("Asaltante");
                participantes.addColumn(AsaltanteDTO::getNombre).setHeader("Nombre");
                participantes.addColumn(a -> Boolean.TRUE.equals(a.getActivo()) ? "Activo" : "Inactivo").setHeader("Estado");
                if (permisos.puedeConsultarPruebas()) {
                    participantes.addComponentColumn(a -> new Button("Pruebas de defensa", e ->
                            new PruebasDefensaDialog(pruebasClient, permisos, a.getCodigo(), codigo, false).open()));
                }
                participantes.setItems(client.listarAsaltantesFiscalia(codigo));
                for (Grid.Column<AsaltanteDTO> columna : participantes.getColumns()) {
                    columna.setAutoWidth(true);
                }
                participantes.setHeight("260px"); participantes.setWidthFull(); dialogo.add(participantes);
            }
            if (permisos.puedeLeerPropios("SENTENCIA_ASALTANTE")) {
                Grid<SentenciaAsaltanteDTO> sentencias = new Grid<>(SentenciaAsaltanteDTO.class, false);
                sentencias.addColumn(SentenciaAsaltanteDTO::getAsaltanteCodigo).setHeader("Asaltante");
                sentencias.addColumn(SentenciaAsaltanteDTO::getEstado).setHeader("Situación individual");
                sentencias.addColumn(s -> !Boolean.TRUE.equals(s.getSentenciado()) ? "Sin sentencia"
                        : Boolean.TRUE.equals(s.getCondenado()) ? "Condenado · " + s.getTiempoCarcel() + " meses" : "No condenado")
                        .setHeader("Sentencia");
                sentencias.setItems(client.listarSentenciasFiscalia(codigo));
                for (Grid.Column<SentenciaAsaltanteDTO> columna : sentencias.getColumns()) {
                    columna.setAutoWidth(true);
                }
                sentencias.setHeight("260px"); sentencias.setWidthFull(); dialogo.add(sentencias);
            }
            dialogo.getFooter().add(new Button("Cerrar", e -> dialogo.close())); dialogo.open();
        } catch (RestClientResponseException | ResourceAccessException ex) { mostrarError(ex); }
    }

    private void mostrarError(RuntimeException ex) {
        NotificacionUtils.mostrarAdvertencia(ex instanceof RestClientResponseException
                ? ErrorBackendUtils.obtenerMensaje((RestClientResponseException) ex) : "No se puede conectar con el backend.");
    }

    @Override
    public void beforeEnter(BeforeEnterEvent evento) {
        if (!permisos.puedeConsultarFiscalia()) { evento.rerouteTo(InicioView.class); return; }
        cargar();
    }
}
