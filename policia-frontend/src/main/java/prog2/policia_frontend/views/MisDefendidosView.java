package prog2.policia_frontend.views;

import java.util.List;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import prog2.policia_frontend.clients.CasoJudicialClient;
import prog2.policia_frontend.clients.PruebasClient;
import prog2.policia_frontend.components.PaginadorGrid;
import prog2.policia_frontend.components.PruebasDefensaDialog;
import prog2.policia_frontend.components.PruebasCulpabilidadDialog;
import prog2.policia_frontend.dtos.CasoDefensaDTO;
import prog2.policia_frontend.dtos.DefendidoDTO;
import prog2.policia_frontend.layouts.MainLayout;
import prog2.policia_frontend.security.PermisosInterfaz;
import prog2.policia_frontend.utils.NormalizadorBusqueda;
import prog2.policia_frontend.utils.ErrorBackendUtils;
import prog2.policia_frontend.utils.NotificacionUtils;

@Route(value = "mis-defendidos", layout = MainLayout.class)
@PageTitle("Mis defendidos | Sistema Policial")
public class MisDefendidosView extends VerticalLayout implements BeforeEnterObserver {
    private final Select<String> criterioBusqueda = new Select<>();
    private final com.vaadin.flow.component.textfield.TextField valorBusqueda = new com.vaadin.flow.component.textfield.TextField("Buscar");
    private List<DefendidoDTO> datosBusqueda = List.of();
    private final Select<String> filtroEstado = new Select<>();

    private final CasoJudicialClient client;
    private final PruebasClient pruebas;
    private final PermisosInterfaz permisos;
    private final Grid<DefendidoDTO> tabla = new Grid<>(DefendidoDTO.class, false);
    private final PaginadorGrid<DefendidoDTO> paginador = new PaginadorGrid<>(tabla, 10);

    public MisDefendidosView(CasoJudicialClient client, PruebasClient pruebas, PermisosInterfaz permisos) {
        this.client = client; this.pruebas = pruebas; this.permisos = permisos;
        tabla.addColumn(d -> d.getCodigo()).setHeader("Código");
        tabla.addColumn(d -> d.getNombre()).setHeader("Nombre");
        tabla.addColumn(d -> Boolean.TRUE.equals(d.getActivo()) ? "Activo" : "Inactivo").setHeader("Estado");
        tabla.addComponentColumn(d -> {
            return new Button("Datos y casos", evento -> { abrirDefendido(d.getCodigo()); });
        }).setHeader("Consulta");
        Button actualizar = new Button("Actualizar", evento -> { cargar(); });
        configurarBusqueda();
        setSizeFull(); add(new H2("Mis defendidos"), actualizar, crearBarraBusqueda(), tabla, paginador.getControles()); expand(tabla);
    }

    private void cargar() {
        if (!permisos.puedeConsultarDefensa()) { return; }
        datosBusqueda = List.of();
        aplicarFiltros();
        try { datosBusqueda = client.listarDefendidos(); aplicarFiltros(); }
        catch (RestClientResponseException | ResourceAccessException ex) { paginador.setItems(java.util.List.of()); mostrarError(ex); }
    }

    private void abrirDefendido(String codigo) {
        try {
            DefendidoDTO d = client.consultarDefendido(codigo);
            Dialog dialogo = new Dialog(); dialogo.setHeaderTitle(d.getCodigo() + " · " + d.getNombre());
            dialogo.setWidth("1050px"); dialogo.setMaxWidth("95vw");
            Grid<CasoDefensaDTO> casos = new Grid<>(CasoDefensaDTO.class, false);
            casos.addColumn(c -> c.getCodigo()).setHeader("Caso");
            casos.addColumn(c -> c.getEstado()).setHeader("Estado del caso");
            casos.addColumn(c -> c.getSituacionJudicial()).setHeader("Situación individual");
            casos.addColumn(c -> {
                if (!Boolean.TRUE.equals(c.getSentenciado())) { return "Sin sentencia"; }
                return Boolean.TRUE.equals(c.getCondenado()) ? "Condenado · " + c.getTiempoCarcel() + " meses" : "No condenado";
            }).setHeader("Sentencia individual");
            casos.addComponentColumn(c -> {
                Button boton = new Button("Pruebas de defensa", evento -> {
                    try {
                        CasoDefensaDTO actual = client.consultarCasoDefensa(codigo, c.getCodigo());
                        new PruebasDefensaDialog(pruebas, permisos, codigo, actual.getCodigo(),
                                Boolean.TRUE.equals(actual.getActivo()) && !"CERRADO".equals(actual.getEstado())).open();
                    } catch (RestClientResponseException | ResourceAccessException ex) { mostrarError(ex); }
                });
                boton.setVisible(permisos.puedeConsultarPruebas()); return boton;
            }).setHeader("Pruebas");
            if (permisos.puedeConsultarPruebasCulpabilidad()) {
                casos.addComponentColumn(c -> new Button("Pruebas de culpabilidad", e -> {
                    try {
                        CasoDefensaDTO actual = client.consultarCasoDefensa(codigo, c.getCodigo());
                        new PruebasCulpabilidadDialog(pruebas, permisos, actual.getCodigo(), false).open();
                    } catch (RestClientResponseException | ResourceAccessException ex) { mostrarError(ex); }
                })).setHeader("Culpabilidad");
            }
            casos.setItems(client.listarCasosDefensa(codigo)); casos.setHeight("330px"); casos.setWidthFull();
            Button cerrar = new Button("Cerrar", evento -> { dialogo.close(); });
            dialogo.add(new Paragraph("Estado: " + (Boolean.TRUE.equals(d.getActivo()) ? "Activo" : "Inactivo")
                    + (d.getMotivoBaja() == null ? "" : " · Motivo: " + d.getMotivoBaja())), casos);
            dialogo.getFooter().add(cerrar); dialogo.open();
        } catch (RestClientResponseException | ResourceAccessException ex) { mostrarError(ex); }
    }

    private void mostrarError(RuntimeException ex) {
        NotificacionUtils.mostrarAdvertencia(ex instanceof RestClientResponseException
                ? ErrorBackendUtils.obtenerMensaje((RestClientResponseException) ex) : "No se puede conectar con el backend.");
    }

    @Override public void beforeEnter(BeforeEnterEvent evento) {
        if (!permisos.puedeConsultarDefensa()) { evento.rerouteTo(InicioView.class); return; }
        cargar();
    }

    private void configurarBusqueda() {
        criterioBusqueda.setLabel("Criterio de búsqueda");
        criterioBusqueda.setItems("Todas", "Código", "Nombre", "Motivo de baja");
        criterioBusqueda.setValue("Todas");
        valorBusqueda.setClearButtonVisible(true);
        valorBusqueda.setPlaceholder("Ingrese una coincidencia");
        valorBusqueda.setVisible(false);
        criterioBusqueda.addValueChangeListener(evento -> {
            valorBusqueda.clear();
            valorBusqueda.setVisible(!"Todas".equals(evento.getValue()));
            valorBusqueda.setLabel(evento.getValue());
        });
        filtroEstado.setLabel("Estado");
        filtroEstado.setItems("Todos", "Activos", "Inactivos");
        filtroEstado.setValue("Todos");
    }

    private HorizontalLayout crearBarraBusqueda() {
        Button buscar = new Button("Buscar", evento -> { aplicarFiltros(); });
        Button limpiar = new Button("Limpiar", evento -> {
            criterioBusqueda.setValue("Todas");
            valorBusqueda.clear();
            filtroEstado.setValue("Todos");
            aplicarFiltros();
        });
        HorizontalLayout barra = new HorizontalLayout(criterioBusqueda, valorBusqueda, filtroEstado, buscar, limpiar);
        barra.setAlignItems(HorizontalLayout.Alignment.END);
        return barra;
    }

    private void aplicarFiltros() {
        String criterio = criterioBusqueda.getValue();
        String texto = NormalizadorBusqueda.normalizar(valorBusqueda.getValue());
        List<DefendidoDTO> filtrados = new java.util.ArrayList<>();
        for (DefendidoDTO dato : datosBusqueda) {
            if ("Activos".equals(filtroEstado.getValue()) && !Boolean.TRUE.equals(dato.getActivo())) { continue; }
            if ("Inactivos".equals(filtroEstado.getValue()) && !Boolean.FALSE.equals(dato.getActivo())) { continue; }
            if (coincideCriterio(dato, criterio, texto)) { filtrados.add(dato); }
        }
        paginador.setItems(filtrados);
    }

    private boolean coincideCriterio(DefendidoDTO dato, String criterio, String texto) {
        if ("Código".equals(criterio)) { return NormalizadorBusqueda.contiene(dato.getCodigo(), texto); }
        if ("Nombre".equals(criterio)) { return NormalizadorBusqueda.contiene(dato.getNombre(), texto); }
        if ("Motivo de baja".equals(criterio)) { return NormalizadorBusqueda.contiene(dato.getMotivoBaja(), texto); }
        return true;
    }

}
