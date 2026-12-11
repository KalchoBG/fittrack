package com.fittrack.ui;

import com.fittrack.model.ClientStats;
import com.fittrack.model.PlanType;
import com.fittrack.model.Subscription;
import com.fittrack.model.VisitRecord;
import com.fittrack.repository.DatabaseManager;
import com.fittrack.repository.SubscriptionRepository;
import com.fittrack.service.SubscriptionService;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Главен изглед на FitTrack — dashboard в тъмна тема с навигация между секции:
 * Абонаменти (dashboard), Посещения, Клиенти, Отчети, Настройки.
 */
public class MainView {

    private static final String[] AVATAR_COLORS = {"#22C55E", "#38BDF8", "#F59E0B", "#A78BFA", "#F472B6", "#34D399"};
    private static final String[] WEEKDAYS = {"Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд"};

    private final SubscriptionService service;
    private final SubscriptionRepository repository;
    private final BorderPane root = new BorderPane();

    private final TableView<Subscription> table = new TableView<>();
    private final ObservableList<Subscription> data = FXCollections.observableArrayList();
    private List<Subscription> allSubscriptions = List.of();

    private final Label activeCountVal = new Label();
    private final Label activeCountBadge = new Label();
    private final Label visitsTodayVal = new Label();
    private final Label visitsTodayBadge = new Label();
    private final Label revenueVal = new Label();
    private final Label revenueBadge = new Label();
    private final Label expiringVal = new Label();
    private final Label expiringBadge = new Label();

    private final PieChart planDonut = new PieChart();
    private final Label donutTotal = new Label();
    private final BarChart<String, Number> weekBar = new BarChart<>(new CategoryAxis(), new NumberAxis());
    private final AreaChart<String, Number> monthLine = new AreaChart<>(new CategoryAxis(), new NumberAxis());

    // навигация между секции
    private final StackPane contentStack = new StackPane();
    private final VBox toastLayer = new VBox(8);
    private final Map<String, javafx.scene.Node> views = new HashMap<>();
    private final Map<String, HBox> navItems = new HashMap<>();
    private String currentView = "Абонаменти";
    private TextField searchField;
    private int rangeDays = 30;

    private static final String[] PIE_COLORS = {"#22C55E", "#38BDF8", "#F59E0B"};
    private static final Map<String, String> NAV_ICONS = Map.of(
            "Абонаменти", "M4 5h16a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1zm1 4v2h14V9H5zm0 5v2h9v-2H5z",
            "Посещения", "M13 3a9 9 0 1 0 8 12.7l-2.1-2.1A6 6 0 1 1 13 6v3l5-4-5-4v2z",
            "Клиенти", "M8 11a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7zm8 0a3 3 0 1 0 0-6M2 20c0-3.3 2.7-6 6-6s6 2.7 6 6v1H2v-1zm13.5-4.6c2 .7 4.5 2.4 4.5 5.6v1h-5v-1c0-2-.6-3.9-1.7-5.3l2.2-.3z",
            "Отчети", "M4 20V10h3v10H4zm6.5 0V4h3v16h-3zM17 20v-7h3v7h-3z",
            "Настройки", "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8zm9 4a7.9 7.9 0 0 0-.1-1.2l2-1.6-2-3.4-2.4 1a8 8 0 0 0-2-1.2L16 3h-4l-.4 2.6a8 8 0 0 0-2 1.2l-2.5-1-2 3.4 2 1.6a8 8 0 0 0 0 2.4l-2 1.6 2 3.4 2.4-1a8 8 0 0 0 2-1.2L12 21h4l.4-2.6a8 8 0 0 0 2-1.2l2.5 1 2-3.4-2-1.6c.1-.4.1-.8.1-1.2z");

    public MainView(SubscriptionService service) {
        this.service = service;
        this.repository = new SubscriptionRepository(new DatabaseManager());
        buildLayout();
        refresh();
    }

    public BorderPane getRoot() {
        return root;
    }

    // ==================== LAYOUT ====================

    private void buildLayout() {
        root.setTop(buildHeader());
        root.setLeft(buildSidebar());
        toastLayer.setAlignment(Pos.BOTTOM_RIGHT);
        toastLayer.setPadding(new Insets(0, 0, 24, 0));
        toastLayer.setMouseTransparent(true);
        StackPane overlay = new StackPane(contentStack, toastLayer);
        StackPane.setAlignment(toastLayer, Pos.BOTTOM_RIGHT);
        root.setCenter(overlay);
        root.setPadding(new Insets(0));

        views.put("Абонаменти", buildDashboard());
        views.put("Посещения", buildVisitsView());
        views.put("Клиенти", buildClientsView());
        views.put("Отчети", buildReportsView());
        views.put("Настройки", buildSettingsView());
        contentStack.getChildren().addAll(views.values());
        showView("Абонаменти");

        // клавиатурни шорткåти
        root.setOnKeyPressed(e -> {
            if (e.isControlDown() && e.getCode() == javafx.scene.input.KeyCode.N) {
                showAddDialog();
                e.consume();
            } else if (e.isControlDown() && e.getCode() == javafx.scene.input.KeyCode.F) {
                if (searchField != null) {
                    searchField.requestFocus();
                    searchField.selectAll();
                }
                e.consume();
            } else if (e.getCode() == javafx.scene.input.KeyCode.ENTER && "Абонаменти".equals(currentView)) {
                onVisit();
                e.consume();
            } else if (e.getCode() == javafx.scene.input.KeyCode.DELETE && "Абонаменти".equals(currentView)) {
                onDelete();
                e.consume();
            }
        });
    }

    private void showView(String name) {
        currentView = name;
        // loading индикатор при превключване
        javafx.scene.control.ProgressIndicator spinner = new javafx.scene.control.ProgressIndicator();
        spinner.setPrefSize(48, 48);
        contentStack.getChildren().add(spinner);
        views.values().forEach(v -> v.setVisible(false));
        views.get(name).setVisible(true);
        javafx.animation.PauseTransition hide = new javafx.animation.PauseTransition(javafx.util.Duration.millis(450));
        hide.setOnFinished(e -> contentStack.getChildren().remove(spinner));
        hide.play();
        navItems.forEach((label, item) -> {
            item.getStyleClass().remove("nav-item-active");
            item.getStyleClass().add("nav-item");
            Label l = (Label) item.getChildren().get(1);
            l.getStyleClass().remove("nav-label-active");
            l.getStyleClass().add("nav-label");
            javafx.scene.shape.SVGPath ic = (javafx.scene.shape.SVGPath) item.getChildren().get(0);
            ic.getStyleClass().remove("nav-svg-active");
            ic.getStyleClass().add("nav-svg");
        });
        HBox active = navItems.get(name);
        if (active != null) {
            active.getStyleClass().remove("nav-item");
            active.getStyleClass().add("nav-item-active");
            Label l = (Label) active.getChildren().get(1);
            l.getStyleClass().remove("nav-label");
            l.getStyleClass().add("nav-label-active");
            javafx.scene.shape.SVGPath ic = (javafx.scene.shape.SVGPath) active.getChildren().get(0);
            ic.getStyleClass().remove("nav-svg");
            ic.getStyleClass().add("nav-svg-active");
        }
        if ("Посещения".equals(name)) {
            refreshVisits();
        } else if ("Клиенти".equals(name)) {
            refreshClients();
        } else if ("Отчети".equals(name)) {
            refreshReports();
        } else if ("Абонаменти".equals(name)) {
            refresh();
        }
    }

    private HBox buildHeader() {
        StackPane logoBox = new StackPane();
        logoBox.getStyleClass().add("logo-box");
        javafx.scene.shape.SVGPath logoIcon = new javafx.scene.shape.SVGPath();
        logoIcon.setContent("M1 10h2v4H1zM21 10h2v4h-2zM4 8h2v8H4zM18 8h2v8h-2zM6.5 11h11v2h-11z");
        logoIcon.getStyleClass().add("logo-svg");
        logoBox.getChildren().add(logoIcon);

        Label wordmark = new Label("FITTRACK");
        wordmark.getStyleClass().add("wordmark");
        Label dot = new Label("●");
        dot.getStyleClass().add("wordmark-dot");
        HBox brand = new HBox(10, logoBox, wordmark, dot);
        brand.setAlignment(Pos.CENTER_LEFT);

        TextField search = new TextField();
        search.setPromptText("Търси клиент...  (Ctrl+F)");
        search.getStyleClass().add("search-bar");
        search.textProperty().addListener((obs, old, val) -> applyFilter(val));
        HBox.setHgrow(search, Priority.ALWAYS);
        search.setMaxWidth(420);
        this.searchField = search;

        Label bell = new Label("●");
        bell.getStyleClass().add("header-icon");
        Label dbDot = new Label("●");
        dbDot.getStyleClass().add(dbOnline() ? "db-dot-ok" : "db-dot-bad");
        dbDot.setTooltip(new javafx.scene.control.Tooltip(
                dbOnline() ? "MySQL връзката е активна" : "Няма връзка с MySQL — стартирай start.bat"));
        StackPane avatar = new StackPane();
        avatar.getStyleClass().add("avatar");
        Label avatarText = new Label("ИП");
        avatarText.getStyleClass().add("avatar-text");
        avatar.getChildren().add(avatarText);
        Label onlineDot = new Label("●");
        onlineDot.getStyleClass().add("online-dot");
        StackPane avatarWrap = new StackPane(avatar, onlineDot);
        StackPane.setAlignment(onlineDot, Pos.BOTTOM_RIGHT);

        HBox header = new HBox(24, brand, search, new Region(), dbDot, bell, avatarWrap);
        header.getStyleClass().add("header-bar");
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(14, 24, 14, 24));
        HBox.setHgrow(header.getChildren().get(3), Priority.ALWAYS);
        return header;
    }

    private VBox buildSidebar() {
        VBox nav = new VBox(6);
        nav.getStyleClass().add("sidebar");
        nav.setPrefWidth(230);
        nav.setPadding(new Insets(20, 14, 20, 14));

        for (String item : new String[]{"Абонаменти", "Посещения", "Клиенти", "Отчети", "Настройки"}) {
            HBox navItem = navItem(item, "Абонаменти".equals(item));
            navItems.put(item, navItem);
            nav.getChildren().add(navItem);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Button addBtn = new Button("+  Нов абонамент");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setMaxWidth(Double.MAX_VALUE);
        addBtn.setOnAction(e -> showAddDialog());

        nav.getChildren().addAll(spacer, addBtn);
        return nav;
    }

    private HBox navItem(String text, boolean active) {
        javafx.scene.shape.SVGPath icon = new javafx.scene.shape.SVGPath();
        icon.setContent(NAV_ICONS.getOrDefault(text, "M4 4h16v16H4z"));
        icon.getStyleClass().add(active ? "nav-svg-active" : "nav-svg");
        Label label = new Label(text);
        label.getStyleClass().add(active ? "nav-label-active" : "nav-label");
        HBox item = new HBox(12, icon, label);
        item.setAlignment(Pos.CENTER_LEFT);
        item.setPadding(new Insets(10, 14, 10, 14));
        item.getStyleClass().add(active ? "nav-item-active" : "nav-item");
        item.setOnMouseClicked(e -> showView(text));
        hoverLift(item);
        return item;
    }

    // ==================== DASHBOARD ====================

    private VBox buildDashboard() {
        VBox main = new VBox(18);
        main.setPadding(new Insets(20, 24, 20, 24));

        Label greeting = new Label("Здравей, Иван");
        greeting.getStyleClass().add("greeting");
        Label subtitle = new Label("Ето преглед на залата днес");
        subtitle.getStyleClass().add("subtitle");
        VBox greetingBox = new VBox(2, greeting, subtitle);
        ComboBox<String> rangeBox = new ComboBox<>(FXCollections.observableArrayList("Последни 7 дни", "Последни 30 дни", "Последни 90 дни"));
        rangeBox.getSelectionModel().select(1);
        rangeBox.getStyleClass().add("range-pill");
        rangeBox.setOnAction(e -> {
            String sel = rangeBox.getValue();
            rangeDays = sel.contains("7") ? 7 : sel.contains("90") ? 90 : 30;
            refreshCharts();
        });
        HBox greetingRow = new HBox(20, greetingBox, new Region(), rangeBox);
        HBox.setHgrow(greetingRow.getChildren().get(1), Priority.ALWAYS);
        greetingRow.setAlignment(Pos.CENTER_LEFT);

        HBox kpis = new HBox(16,
                kpiCard("Активни абонаменти", activeCountVal, activeCountBadge, "kpi-green"),
                kpiCard("Посещения днес", visitsTodayVal, visitsTodayBadge, "kpi-blue"),
                kpiCard("Приходи (активни)", revenueVal, revenueBadge, "kpi-green"),
                kpiCard("Изтичащи скоро", expiringVal, expiringBadge, "kpi-amber"));
        kpis.getStyleClass().add("kpi-row");

        VBox tablePanel = buildTablePanel();
        VBox rightCol = buildRightColumn();
        HBox centerRow = new HBox(16, tablePanel, rightCol);
        HBox.setHgrow(tablePanel, Priority.ALWAYS);

        VBox bottomPanel = new VBox(8);
        bottomPanel.getStyleClass().add("panel");
        Label bottomTitle = new Label("Посещения през последните " + rangeDays + " дни");
        bottomTitle.getStyleClass().add("panel-title");
        this.bottomTitle = bottomTitle;
        monthLine.setPrefHeight(190);
        monthLine.setLegendVisible(false);
        bottomPanel.getChildren().addAll(bottomTitle, monthLine);
        VBox.setVgrow(monthLine, Priority.ALWAYS);

        main.getChildren().addAll(greetingRow, kpis, centerRow, bottomPanel);
        VBox.setVgrow(centerRow, Priority.ALWAYS);
        return main;
    }

    /** Hover „издигане“ с анимация (JavaFX CSS няма transitions). */
    private static void hoverLift(javafx.scene.Node node) {
        node.setOnMouseEntered(e -> {
            javafx.animation.ScaleTransition st = new javafx.animation.ScaleTransition(javafx.util.Duration.millis(120), node);
            st.setToX(1.03);
            st.setToY(1.03);
            st.play();
        });
        node.setOnMouseExited(e -> {
            javafx.animation.ScaleTransition st = new javafx.animation.ScaleTransition(javafx.util.Duration.millis(120), node);
            st.setToX(1.0);
            st.setToY(1.0);
            st.play();
        });
    }

    private VBox kpiCard(String title, Label value, Label badge, String accentClass) {
        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("kpi-title");
        value.getStyleClass().add("kpi-value");
        badge.getStyleClass().add("kpi-badge");
        Label icon = new Label("▪");
        icon.getStyleClass().add("kpi-icon-" + accentClass.substring(4));
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().add("kpi-icon-box-" + accentClass.substring(4));
        VBox text = new VBox(4, titleLbl, new HBox(10, value, badge));
        HBox card = new HBox(12, text, new Region(), iconBox);
        HBox.setHgrow(card.getChildren().get(1), Priority.ALWAYS);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("kpi-card");
        card.setPrefWidth(272);
        card.setMinWidth(240);
        hoverLift(card);
        return new VBox(card);
    }

    private VBox buildTablePanel() {
        VBox panel = new VBox(10);
        panel.getStyleClass().add("panel");

        Label title = new Label("Абонаменти");
        title.getStyleClass().add("panel-title");
        Label seeAll = new Label("Виж всички →");
        seeAll.getStyleClass().add("link");
        HBox header = new HBox(10, title, new Region(), seeAll);
        HBox.setHgrow(header.getChildren().get(1), Priority.ALWAYS);
        header.setAlignment(Pos.CENTER_LEFT);

        table.setItems(data);
        table.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        table.getStyleClass().add("data-table");
        Label empty = new Label("Няма намерени абонаменти");
        empty.getStyleClass().add("empty-label");
        table.setPlaceholder(empty);

        TableColumn<Subscription, Subscription> clientCol = new TableColumn<>("КЛИЕНТ");
        clientCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue()));
        clientCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Subscription s, boolean empty) {
                super.updateItem(s, empty);
                if (empty || s == null) {
                    setGraphic(null);
                } else {
                    StackPane avatar = new StackPane();
                    avatar.getStyleClass().add("avatar");
                    Label init = new Label(initials(s.getMemberName()));
                    init.getStyleClass().add("avatar-text");
                    avatar.getChildren().add(init);
                    avatar.setStyle("-fx-background-color: " + avatarColor(s.getMemberName()) + ";");
                    Label name = new Label(s.getMemberName());
                    name.getStyleClass().add("cell-name");
                    VBox box = new VBox(2, name);
                    HBox row = new HBox(12, avatar, box);
                    row.setAlignment(Pos.CENTER_LEFT);
                    setGraphic(row);
                }
            }
        });
        clientCol.setPrefWidth(190);

        TableColumn<Subscription, PlanType> planCol = new TableColumn<>("ПЛАН");
        planCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getPlanType()));
        planCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(PlanType plan, boolean empty) {
                super.updateItem(plan, empty);
                if (empty || plan == null) {
                    setGraphic(null);
                } else {
                    Label pill = new Label(plan.name());
                    pill.getStyleClass().add("plan-pill-" + plan.name());
                    setGraphic(pill);
                }
            }
        });
        planCol.setPrefWidth(110);

        TableColumn<Subscription, Double> priceCol = new TableColumn<>("ЦЕНА");
        priceCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getPrice()));
        priceCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double price, boolean empty) {
                super.updateItem(price, empty);
                setAlignment(Pos.CENTER_RIGHT);
                setText(empty || price == null ? null : String.format("%.2f лв.", price));
                getStyleClass().add("cell-price");
            }
        });
        priceCol.setPrefWidth(100);

        TableColumn<Subscription, Integer> visitsCol = new TableColumn<>("ОСТАВАЩИ ПОСЕЩЕНИЯ");
        visitsCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getRemainingVisits()));
        visitsCol.setCellFactory(col -> new TableCell<>() {
            private final ProgressBar bar = new ProgressBar();
            private final Label num = new Label();
            private final HBox box = new HBox(8, num, bar);
            {
                bar.setPrefWidth(90);
                bar.getStyleClass().add("visits-bar");
                num.getStyleClass().add("cell-name");
                box.setAlignment(Pos.CENTER_LEFT);
            }
            @Override
            protected void updateItem(Integer visits, boolean empty) {
                super.updateItem(visits, empty);
                setAlignment(Pos.CENTER_RIGHT);
                if (empty || visits == null) {
                    setGraphic(null);
                } else {
                    num.setText(String.valueOf(visits));
                    bar.setProgress(Math.min(1.0, visits / 50.0));
                    setGraphic(box);
                }
            }
        });
        visitsCol.setPrefWidth(170);

        TableColumn<Subscription, Boolean> statusCol = new TableColumn<>("СТАТУС");
        statusCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().isActive()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Boolean active, boolean empty) {
                super.updateItem(active, empty);
                if (empty || active == null) {
                    setGraphic(null);
                } else {
                    Label pill = new Label(active ? "● Активен" : "● Неактивен");
                    pill.getStyleClass().add(active ? "status-active" : "status-inactive");
                    setGraphic(pill);
                }
            }
        });
        statusCol.setPrefWidth(120);

        TableColumn<Subscription, Subscription> actionsCol = new TableColumn<>("ДЕЙСТВИЯ");
        actionsCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue()));
        actionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button dots = new Button("⋯");
            {
                dots.getStyleClass().add("dots-btn");
            }
            @Override
            protected void updateItem(Subscription s, boolean empty) {
                super.updateItem(s, empty);
                if (empty || s == null) {
                    setGraphic(null);
                } else {
                    ContextMenu menu = new ContextMenu();
                    MenuItem visit = new MenuItem("Регистрирай посещение");
                    MenuItem edit = new MenuItem("Редактирай");
                    MenuItem discount = new MenuItem("Отстъпка...");
                    MenuItem delete = new MenuItem("Изтрий");
                    visit.setOnAction(e -> { table.getSelectionModel().select(s); onVisit(); });
                    edit.setOnAction(e -> { table.getSelectionModel().select(s); showEditDialog(s); });
                    discount.setOnAction(e -> { table.getSelectionModel().select(s); onDiscount(); });
                    delete.setOnAction(e -> { table.getSelectionModel().select(s); onDelete(); });
                    menu.getItems().addAll(visit, edit, discount, delete);
                    dots.setOnAction(e -> menu.show(dots, javafx.geometry.Side.BOTTOM, 0, 0));
                    setGraphic(dots);
                }
            }
        });
        actionsCol.setPrefWidth(90);

        table.getColumns().addAll(clientCol, planCol, priceCol, visitsCol, statusCol, actionsCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        table.setRowFactory(tv -> {
            TableRow<Subscription> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (!row.isEmpty() && e.getClickCount() == 2) {
                    onVisit();
                }
            });
            return row;
        });

        panel.getChildren().addAll(header, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        return panel;
    }

    private VBox buildRightColumn() {
        VBox col = new VBox(16);
        col.setPrefWidth(330);

        VBox donutPanel = new VBox(8);
        donutPanel.getStyleClass().add("panel");
        Label donutTitle = new Label("Абонаменти по план");
        donutTitle.getStyleClass().add("panel-title");
        StackPane donutStack = new StackPane();
        planDonut.setPrefSize(180, 180);
        planDonut.setLabelsVisible(false);
        planDonut.setLegendSide(javafx.geometry.Side.BOTTOM);
        donutTotal.getStyleClass().add("donut-total");
        donutStack.getChildren().addAll(planDonut, donutTotal);
        donutPanel.getChildren().addAll(donutTitle, donutStack);

        VBox barPanel = new VBox(8);
        barPanel.getStyleClass().add("panel");
        Label barTitle = new Label("Посещения по дни");
        barTitle.getStyleClass().add("panel-title");
        weekBar.setPrefHeight(170);
        weekBar.setLegendVisible(false);
        barPanel.getChildren().addAll(barTitle, weekBar);

        col.getChildren().addAll(donutPanel, barPanel);
        return col;
    }

    // ==================== ПОСЕЩЕНИЯ ====================

    private final TableView<VisitRecord> visitsTable = new TableView<>();
    private final ObservableList<VisitRecord> visitsData = FXCollections.observableArrayList();

    private VBox buildVisitsView() {
        VBox panel = new VBox(10);
        panel.getStyleClass().add("panel");
        panel.setPadding(new Insets(20, 24, 20, 24));

        Label title = new Label("История на посещенията");
        title.getStyleClass().add("panel-title");
        Label count = new Label();
        count.getStyleClass().add("subtitle");
        visitsTable.setItems(visitsData);
        visitsTable.getStyleClass().add("data-table");

        TableColumn<VisitRecord, Integer> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getId()));
        idCol.setPrefWidth(60);
        TableColumn<VisitRecord, String> whoCol = new TableColumn<>("КЛИЕНТ");
        whoCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getMemberName()));
        whoCol.setPrefWidth(200);
        TableColumn<VisitRecord, PlanType> planCol = new TableColumn<>("ПЛАН");
        planCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getPlanType()));
        planCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(PlanType plan, boolean empty) {
                super.updateItem(plan, empty);
                if (empty || plan == null) {
                    setGraphic(null);
                } else {
                    Label pill = new Label(plan.name());
                    pill.getStyleClass().add("plan-pill-" + plan.name());
                    setGraphic(pill);
                }
            }
        });
        planCol.setPrefWidth(120);
        TableColumn<VisitRecord, String> whenCol = new TableColumn<>("ДАТА / ЧАС");
        whenCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(
                c.getValue().getVisitedAt().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))));
        whenCol.setPrefWidth(160);

        visitsTable.getColumns().addAll(idCol, whoCol, planCol, whenCol);
        visitsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        panel.getChildren().addAll(title, count, visitsTable);
        VBox.setVgrow(visitsTable, Priority.ALWAYS);
        this.visitsCountLabel = count;
        return panel;
    }

    private Label visitsCountLabel;
    private Label bottomTitle;

    private void refreshVisits() {
        List<VisitRecord> visits = service.findAllVisits();
        visitsData.setAll(visits);
        if (visitsCountLabel != null) {
            visitsCountLabel.setText("Общо " + visits.size() + " регистрирани посещения");
        }
    }

    // ==================== КЛИЕНТИ ====================

    private final TableView<ClientStats> clientsTable = new TableView<>();
    private final ObservableList<ClientStats> clientsData = FXCollections.observableArrayList();

    private VBox buildClientsView() {
        VBox panel = new VBox(10);
        panel.getStyleClass().add("panel");
        panel.setPadding(new Insets(20, 24, 20, 24));

        Label title = new Label("Клиенти");
        title.getStyleClass().add("panel-title");
        clientsTable.setItems(clientsData);
        clientsTable.getStyleClass().add("data-table");

        TableColumn<ClientStats, String> nameCol = new TableColumn<>("КЛИЕНТ");
        nameCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getMemberName()));
        nameCol.setPrefWidth(220);
        TableColumn<ClientStats, Integer> subsCol = new TableColumn<>("АБОНАМЕНТИ");
        subsCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getSubscriptionCount()));
        subsCol.setPrefWidth(120);
        TableColumn<ClientStats, Integer> remCol = new TableColumn<>("ОСТАВАЩИ ПОСЕЩЕНИЯ");
        remCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getTotalRemainingVisits()));
        remCol.setPrefWidth(170);
        TableColumn<ClientStats, Long> visitsCol = new TableColumn<>("ОБЩО ПОСЕЩЕНИЯ");
        visitsCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getTotalVisits()));
        visitsCol.setPrefWidth(150);

        clientsTable.getColumns().addAll(nameCol, subsCol, remCol, visitsCol);
        clientsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        panel.getChildren().addAll(title, clientsTable);
        VBox.setVgrow(clientsTable, Priority.ALWAYS);
        return panel;
    }

    private void refreshClients() {
        clientsData.setAll(service.clientStats());
    }

    // ==================== ОТЧЕТИ ====================

    private final BarChart<String, Number> monthBar = new BarChart<>(new CategoryAxis(), new NumberAxis());
    private final Label repTotalSubs = new Label();
    private final Label repTotalVisits = new Label();
    private final Label repRevenue = new Label();
    private final Label repActive = new Label();

    private VBox buildReportsView() {
        VBox main = new VBox(18);
        main.setPadding(new Insets(20, 24, 20, 24));

        Label title = new Label("Отчети");
        title.getStyleClass().add("greeting");
        main.getChildren().add(title);

        HBox kpis = new HBox(16,
                kpiCard("Всички абонаменти", repTotalSubs, new Label("общо"), "kpi-blue"),
                kpiCard("Всички посещения", repTotalVisits, new Label("история"), "kpi-green"),
                kpiCard("Приходи (активни)", repRevenue, new Label("лв."), "kpi-green"),
                kpiCard("Активни сега", repActive, new Label("абонамента"), "kpi-amber"));

        VBox chartPanel = new VBox(8);
        chartPanel.getStyleClass().add("panel");
        Label chartTitle = new Label("Посещения по месеци");
        chartTitle.getStyleClass().add("panel-title");
        monthBar.setPrefHeight(320);
        monthBar.setLegendVisible(false);
        chartPanel.getChildren().addAll(chartTitle, monthBar);

        main.getChildren().addAll(kpis, chartPanel);
        VBox.setVgrow(chartPanel, Priority.ALWAYS);
        return main;
    }

    private void refreshReports() {
        try {
            repTotalSubs.setText(String.valueOf(allSubscriptions.size()));
            repTotalVisits.setText(String.valueOf(repository.findAllVisits().size()));
            repRevenue.setText(String.format("%,.0f", repository.sumActiveRevenue()).replace(',', ' '));
            repActive.setText(String.valueOf(repository.countActive()));

            monthBar.getData().clear();
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            service.visitsPerMonth().forEach((m, cnt) -> series.getData().add(new XYChart.Data<>(m, cnt)));
            monthBar.getData().add(series);
        } catch (SQLException e) {
            errorToast("Грешка при зареждане на отчетите", e.getMessage());
        }
    }

    // ==================== НАСТРОЙКИ ====================

    private VBox buildSettingsView() {
        VBox panel = new VBox(14);
        panel.getStyleClass().add("panel");
        panel.setPadding(new Insets(24));
        panel.setMaxWidth(560);

        Label title = new Label("Настройки");
        title.getStyleClass().add("panel-title");
        Label dbInfo = new Label("База данни: " + repositoryUrl());
        dbInfo.getStyleClass().add("subtitle");
        Label appInfo = new Label("FitTrack v1.4.0 — Java 21 + JavaFX + MySQL 8");
        appInfo.getStyleClass().add("subtitle");
        Button testConn = new Button("Тествай връзката с базата");
        testConn.setOnAction(e -> {
            try {
                repository.findAll();
                showInfo("Връзката е OK", "MySQL отговаря на " + repositoryUrl());
            } catch (Exception ex) {
                errorToast("Грешка при връзка", ex.getMessage());
            }
        });
        javafx.scene.control.CheckBox lightTheme = new javafx.scene.control.CheckBox("Светла тема");
        lightTheme.getStyleClass().add("theme-toggle");
        lightTheme.setSelected(root.getStyleClass().contains("light"));
        lightTheme.setOnAction(e -> {
            if (lightTheme.isSelected()) {
                root.getStyleClass().add("light");
            } else {
                root.getStyleClass().remove("light");
            }
        });
        panel.getChildren().addAll(title, dbInfo, appInfo, lightTheme, testConn);
        return panel;
    }

    private String repositoryUrl() {
        return new DatabaseManager().getUrl();
    }

    // ==================== ДАННИ И ДИАГРАМИ ====================

    private void applyFilter(String query) {
        if (!"Абонаменти".equals(currentView)) {
            showView("Абонаменти");
        }
        if (query == null || query.isBlank()) {
            data.setAll(allSubscriptions);
        } else {
            String q = query.toLowerCase();
            data.setAll(allSubscriptions.stream()
                    .filter(s -> s.getMemberName().toLowerCase().contains(q))
                    .toList());
        }
    }

    private void refresh() {
        allSubscriptions = service.findAll();
        data.setAll(allSubscriptions);
        refreshKpis();
        refreshCharts();
    }

    private void refreshKpis() {
        try {
            long active = repository.countActive();
            long total = allSubscriptions.size();
            long today = repository.countVisitsToday();
            double revenue = repository.sumActiveRevenue();
            long expiring = repository.countExpiringSoon(3);

            long yesterday = repository.countVisitsOn(LocalDate.now().minusDays(1));
            long delta = today - yesterday;

            activeCountVal.setText(String.valueOf(active));
            activeCountBadge.setText(total > 0 ? Math.round(active * 100.0 / total) + "% от всички" : "—");
            visitsTodayVal.setText(String.valueOf(today));
            visitsTodayBadge.setText((delta >= 0 ? "+" : "") + delta + " спрямо вчера");
            revenueVal.setText(String.format("%,.0f лв.", revenue).replace(',', ' '));
            revenueBadge.setText("активни");
            expiringVal.setText(String.valueOf(expiring));
            expiringBadge.setText("≤ 3 посещения");
        } catch (SQLException e) {
            errorToast("Грешка при зареждане на статистиките", e.getMessage());
        }
    }

    private void refreshCharts() {
        try {
            planDonut.setData(FXCollections.observableArrayList());
            long total = allSubscriptions.size();
            donutTotal.setText(String.valueOf(total));
            int[] pieIdx = {0};
            repository.planDistribution().forEach((plan, count) -> {
                String pct = total > 0 ? String.format("%.0f%%", count * 100.0 / total) : "0%";
                planDonut.getData().add(new PieChart.Data(plan.name() + "  " + pct, count));
            });

            weekBar.getData().clear();
            XYChart.Series<String, Number> weekSeries = new XYChart.Series<>();
            Map<Integer, Long> perDay = repository.visitsPerWeekday();
            int todayIdx = LocalDate.now().getDayOfWeek().getValue() - 1;
            for (int i = 0; i < 7; i++) {
                weekSeries.getData().add(new XYChart.Data<>(WEEKDAYS[i], perDay.getOrDefault(i, 0L)));
            }
            weekBar.getData().add(weekSeries);

            monthLine.getData().clear();
            if (bottomTitle != null) {
                bottomTitle.setText("Посещения през последните " + rangeDays + " дни");
            }
            XYChart.Series<String, Number> lineSeries = new XYChart.Series<>();
            DateTimeFormatter dayFmt = DateTimeFormatter.ofPattern("dd.MM");
            repository.visitsPerDay(LocalDate.now().minusDays(rangeDays - 1L)).forEach((day, count) ->
                    lineSeries.getData().add(new XYChart.Data<>(day.format(dayFmt), count)));
            monthLine.getData().add(lineSeries);

            // програмно оцветяване + tooltips (след layout, стабилно при refresh)
            javafx.animation.PauseTransition paintDelay = new javafx.animation.PauseTransition(javafx.util.Duration.millis(350));
            paintDelay.setOnFinished(ev -> Platform.runLater(() -> {
                int i = 0;
                for (PieChart.Data d : planDonut.getData()) {
                    String color = PIE_COLORS[i++ % PIE_COLORS.length];
                    if (d.getNode() != null) {
                        d.getNode().setStyle("-fx-pie-color: " + color + ";");
                    }
                    javafx.scene.control.Tooltip.install(d.getNode(),
                            new javafx.scene.control.Tooltip(d.getName() + ": " + (long) d.getPieValue()));
                }
                weekBar.lookupAll(".chart-bar").forEach(n -> n.setStyle("-fx-bar-fill: #475569;"));
                if (todayIdx >= 0 && todayIdx < weekSeries.getData().size()) {
                    XYChart.Data<String, Number> today = weekSeries.getData().get(todayIdx);
                    if (today.getNode() != null) {
                        today.getNode().setStyle("-fx-bar-fill: #22C55E;");
                    }
                }
                weekSeries.getData().forEach(d -> {
                    if (d.getNode() != null) {
                        javafx.scene.control.Tooltip.install(d.getNode(),
                                new javafx.scene.control.Tooltip(d.getXValue() + ": " + d.getYValue() + " посещения"));
                    }
                });
                lineSeries.getData().forEach(d -> {
                    if (d.getNode() != null) {
                        javafx.scene.control.Tooltip.install(d.getNode(),
                                new javafx.scene.control.Tooltip(d.getXValue() + ": " + d.getYValue() + " посещения"));
                    }
                });
                monthLine.lookupAll(".chart-series-area-fill")
                        .forEach(n -> n.setStyle("-fx-fill: rgba(34,197,94,0.18);"));
                monthLine.lookupAll(".chart-series-area-line")
                        .forEach(n -> n.setStyle("-fx-stroke: #22C55E; -fx-stroke-width: 2.5px;"));
                if (lineSeries.getNode() != null) {
                    lineSeries.getNode().setStyle("-fx-stroke: #22C55E;");
                }
                monthLine.lookupAll(".chart-line-symbol")
                        .forEach(n -> n.setStyle("-fx-background-color: #22C55E, #0B0F19;"));
            }));
            paintDelay.play();
        } catch (SQLException e) {
            toast("Грешка при зареждане на диаграмите: " + e.getMessage(), true);
        }
    }

    // ==================== ДИАЛОЗИ И ДЕЙСТВИЯ ====================

    private void showAddDialog() {
        Dialog<Subscription> dialog = new Dialog<>();
        dialog.setTitle("Нов абонамент");
        dialog.setHeaderText("Създаване на нов абонамент");
        dialog.getDialogPane().getStyleClass().add("dialog-pane");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        SubscriptionForm form = new SubscriptionForm(null);
        dialog.getDialogPane().setContent(form.grid);
        hookValidation(dialog, form);

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                return service.createSubscription(form.nameField.getText(), form.planBox.getValue(),
                        form.price(), form.visitsSpinner.getValue());
            }
            return null;
        });

        try {
            Optional<Subscription> result = dialog.showAndWait();
            result.ifPresent(created -> {
                refresh();
                showInfo("Абонаментът е записан", "№" + created.getId() + " — " + created.getMemberName());
            });
        } catch (RuntimeException e) {
            errorToast("Невалидни данни", e.getMessage());
        }
    }

    /** Блокира OK при невалидни полета и показва inline грешки. */
    private void hookValidation(Dialog<?> dialog, SubscriptionForm form) {
        javafx.scene.control.Button okBtn =
                (javafx.scene.control.Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            if (!form.validate()) {
                e.consume();
            }
        });
    }

    private void showEditDialog(Subscription sub) {
        Dialog<Subscription> dialog = new Dialog<>();
        dialog.setTitle("Редактирай абонамент №" + sub.getId());
        dialog.setHeaderText("Редакция на " + sub.getMemberName());
        dialog.getDialogPane().getStyleClass().add("dialog-pane");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        SubscriptionForm form = new SubscriptionForm(sub);
        dialog.getDialogPane().setContent(form.grid);
        hookValidation(dialog, form);

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                return service.updateSubscription(sub.getId(), form.nameField.getText(),
                        form.planBox.getValue(), form.price());
            }
            return null;
        });

        try {
            Optional<Subscription> result = dialog.showAndWait();
            result.ifPresent(updated -> {
                refresh();
                showInfo("Запазено", "Абонамент №" + updated.getId() + " е обновен.");
            });
        } catch (RuntimeException e) {
            errorToast("Невалидни данни", e.getMessage());
        }
    }

    /** Форма за създаване/редакция на абонамент с inline валидация. */
    private static class SubscriptionForm {
        final GridPane grid = new GridPane();
        final TextField nameField = new TextField();
        final ComboBox<PlanType> planBox = new ComboBox<>(FXCollections.observableArrayList(PlanType.values()));
        final TextField priceField = new TextField();
        final Spinner<Integer> visitsSpinner = new Spinner<>(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 1000, 12));
        final Label errName = new Label();
        final Label errPlan = new Label();
        final Label errPrice = new Label();

        SubscriptionForm(Subscription sub) {
            nameField.setPromptText("Име на клиента");
            planBox.setPromptText("План");
            planBox.setMaxWidth(Double.MAX_VALUE);
            priceField.setPromptText("Цена (лв.)");
            visitsSpinner.setEditable(true);
            for (Label err : new Label[]{errName, errPlan, errPrice}) {
                err.getStyleClass().add("field-error");
            }
            if (sub != null) {
                nameField.setText(sub.getMemberName());
                planBox.setValue(sub.getPlanType());
                priceField.setText(String.format("%.2f", sub.getPrice()));
                visitsSpinner.getValueFactory().setValue(sub.getRemainingVisits());
            }
            grid.setHgap(10);
            grid.setVgap(4);
            grid.setPadding(new Insets(16));
            grid.add(new Label("Клиент"), 0, 0);
            grid.add(nameField, 1, 0);
            grid.add(errName, 1, 1);
            grid.add(new Label("План"), 0, 2);
            grid.add(planBox, 1, 2);
            grid.add(errPlan, 1, 3);
            grid.add(new Label("Цена"), 0, 4);
            grid.add(priceField, 1, 4);
            grid.add(errPrice, 1, 5);
            if (sub == null) {
                grid.add(new Label("Посещения"), 0, 6);
                grid.add(visitsSpinner, 1, 6);
            }
        }

        double price() {
            return Double.parseDouble(priceField.getText().trim().replace(',', '.'));
        }

        /** Валидация с inline съобщения; връща true при успех. */
        boolean validate() {
            boolean ok = true;
            if (nameField.getText() == null || nameField.getText().isBlank()) {
                errName.setText("Името е задължително");
                ok = false;
            } else {
                errName.setText("");
            }
            if (planBox.getValue() == null) {
                errPlan.setText("Избери план");
                ok = false;
            } else {
                errPlan.setText("");
            }
            try {
                double p = price();
                if (p <= 0) {
                    errPrice.setText("Цената трябва да е > 0");
                    ok = false;
                } else {
                    errPrice.setText("");
                }
            } catch (NumberFormatException ex) {
                errPrice.setText("Невалидно число");
                ok = false;
            }
            return ok;
        }
    }

    private void onVisit() {
        Subscription selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            errorToast("Няма избран запис", "Моля, избери абонамент от таблицата.");
            return;
        }
        try {
            Subscription updated = service.registerVisit(selected.getId());
            refresh();
            showInfo("Посещението е регистрирано",
                    updated.getMemberName() + " — остават " + updated.getRemainingVisits() + " посещения"
                            + (updated.isActive() ? "." : "; абонаментът е изчерпан."));
        } catch (RuntimeException e) {
            errorToast("Посещението не може да се регистрира", e.getMessage());
            refresh();
        }
    }

    private void onDiscount() {
        Subscription selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            errorToast("Няма избран запис", "Моля, избери абонамент от таблицата.");
            return;
        }
        TextInputDialog dialog = new TextInputDialog("20");
        dialog.setTitle("Отстъпка");
        dialog.setHeaderText("Отстъпка за " + selected.getMemberName());
        dialog.setContentText("Процент отстъпка (0–50):");
        Optional<String> result = dialog.showAndWait();
        if (result.isEmpty()) {
            return;
        }
        try {
            int percent = Integer.parseInt(result.get().trim());
            double discounted = service.calculateDiscountedPrice(selected.getId(), percent);
            showInfo("Цена след отстъпка",
                    String.format("%.2f лв. → %d%% отстъпка → %.2f лв.", selected.getPrice(), percent, discounted));
        } catch (NumberFormatException e) {
            errorToast("Невалиден процент", "Въведи цяло число между 0 и 50.");
        } catch (RuntimeException e) {
            errorToast("Грешка при отстъпката", e.getMessage());
        }
    }

    private void onDelete() {
        Subscription selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            errorToast("Няма избран запис", "Моля, избери абонамент от таблицата.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Изтриване");
        confirm.setHeaderText("Изтриване на абонамент №" + selected.getId());
        confirm.setContentText("Сигурен ли си, че искаш да изтриеш " + selected.getMemberName() + "?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                service.deleteById(selected.getId());
                refresh();
                showInfo("Изтрит", "Абонамент №" + selected.getId() + " е изтрит.");
            } catch (RuntimeException e) {
                errorToast("Грешка при изтриване", e.getMessage());
            }
        }
    }

    // ==================== ПОМОЩНИ ====================

    private static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        String a = parts.length > 0 ? parts[0].substring(0, 1) : "?";
        String b = parts.length > 1 ? parts[1].substring(0, 1) : "";
        return (a + b).toUpperCase();
    }

    private static String avatarColor(String name) {
        return AVATAR_COLORS[Math.abs(name.hashCode()) % AVATAR_COLORS.length];
    }

    /** Runtime грешки → toast. */
    private void errorToast(String header, String message) {
        toast(header + ": " + message, true);
    }

    /** Неблокиращ toast (snackbar) в долния десен ъгъл. */
    private void toast(String message, boolean error) {
        Label t = new Label(message);
        t.getStyleClass().add(error ? "toast-error" : "toast");
        t.setWrapText(true);
        t.setMaxWidth(380);
        toastLayer.getChildren().add(t);
        javafx.animation.PauseTransition delay = new javafx.animation.PauseTransition(javafx.util.Duration.seconds(4));
        delay.setOnFinished(e -> {
            javafx.animation.FadeTransition fade = new javafx.animation.FadeTransition(javafx.util.Duration.millis(400), t);
            fade.setFromValue(1.0);
            fade.setToValue(0.0);
            fade.setOnFinished(ev -> toastLayer.getChildren().remove(t));
            fade.play();
        });
        delay.play();
    }

    private boolean dbOnline() {
        try {
            repository.findAll();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void showError(String header, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("FitTrack — грешка");
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String header, String message) {
        toast(header + " — " + message, false);
    }
}
