package com.fittrack.ui;

import com.fittrack.model.PlanType;
import com.fittrack.model.Subscription;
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
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Главен изглед на FitTrack — dashboard в тъмна тема:
 * header с търсене, странична навигация, KPI карти, таблица с абонаменти
 * и три диаграми (donut по план, bar по дни от седмицата, area за 30 дни).
 */
public class MainView {

    private static final String[] PLAN_COLORS = {"#22C55E", "#38BDF8", "#F59E0B"};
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
        root.setCenter(buildMainArea());
        root.setPadding(new Insets(0));
    }

    private HBox buildHeader() {
        // лого
        StackPane logoBox = new StackPane();
        logoBox.getStyleClass().add("logo-box");
        Label logoIcon = new Label("F");
        logoIcon.getStyleClass().add("logo-icon");
        logoBox.getChildren().add(logoIcon);

        Label wordmark = new Label("FITTRACK");
        wordmark.getStyleClass().add("wordmark");
        Label dot = new Label("●");
        dot.getStyleClass().add("wordmark-dot");
        HBox brand = new HBox(10, logoBox, wordmark, dot);
        brand.setAlignment(Pos.CENTER_LEFT);

        // търсене
        TextField search = new TextField();
        search.setPromptText("Търси клиент...");
        search.getStyleClass().add("search-bar");
        search.textProperty().addListener((obs, old, val) -> applyFilter(val));
        HBox.setHgrow(search, Priority.ALWAYS);
        search.setMaxWidth(420);

        Label bell = new Label("●");
        bell.getStyleClass().add("header-icon");
        StackPane avatar = new StackPane();
        avatar.getStyleClass().add("avatar");
        Label avatarText = new Label("ИП");
        avatarText.getStyleClass().add("avatar-text");
        avatar.getChildren().add(avatarText);
        Label onlineDot = new Label("●");
        onlineDot.getStyleClass().add("online-dot");
        StackPane avatarWrap = new StackPane(avatar, onlineDot);
        StackPane.setAlignment(onlineDot, Pos.BOTTOM_RIGHT);

        HBox header = new HBox(24, brand, search, new Region(), bell, avatarWrap);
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

        nav.getChildren().add(navItem("Абонаменти", true));
        nav.getChildren().add(navItem("Посещения", false));
        nav.getChildren().add(navItem("Клиенти", false));
        nav.getChildren().add(navItem("Отчети", false));
        nav.getChildren().add(navItem("Настройки", false));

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
        Label icon = new Label("▪");
        icon.getStyleClass().add(active ? "nav-icon-active" : "nav-icon");
        Label label = new Label(text);
        label.getStyleClass().add(active ? "nav-label-active" : "nav-label");
        HBox item = new HBox(12, icon, label);
        item.setAlignment(Pos.CENTER_LEFT);
        item.setPadding(new Insets(10, 14, 10, 14));
        if (active) {
            item.getStyleClass().add("nav-item-active");
        } else {
            item.getStyleClass().add("nav-item");
            item.setOnMouseClicked(e -> showInfo("FitTrack", "„" + text + "“ е в разработка."));
        }
        return item;
    }

    private VBox buildMainArea() {
        VBox main = new VBox(18);
        main.setPadding(new Insets(20, 24, 20, 24));

        // greeting
        Label greeting = new Label("Здравей, Иван");
        greeting.getStyleClass().add("greeting");
        Label subtitle = new Label("Ето преглед на залата днес");
        subtitle.getStyleClass().add("subtitle");
        VBox greetingBox = new VBox(2, greeting, subtitle);
        Label rangePill = new Label("Последни 30 дни ▾");
        rangePill.getStyleClass().add("range-pill");
        HBox greetingRow = new HBox(20, greetingBox, new Region(), rangePill);
        HBox.setHgrow(greetingRow.getChildren().get(1), Priority.ALWAYS);
        greetingRow.setAlignment(Pos.CENTER_LEFT);

        // KPI карти
        HBox kpis = new HBox(16,
                kpiCard("Активни абонаменти", activeCountVal, activeCountBadge, "kpi-green"),
                kpiCard("Посещения днес", visitsTodayVal, visitsTodayBadge, "kpi-blue"),
                kpiCard("Приходи (активни)", revenueVal, revenueBadge, "kpi-green"),
                kpiCard("Изтичащи скоро", expiringVal, expiringBadge, "kpi-amber"));
        kpis.getStyleClass().add("kpi-row");

        // централна част: таблица + дясна колона
        VBox tablePanel = buildTablePanel();
        VBox rightCol = buildRightColumn();
        HBox centerRow = new HBox(16, tablePanel, rightCol);
        HBox.setHgrow(tablePanel, Priority.ALWAYS);

        // долна лента: line chart
        VBox bottomPanel = new VBox(8);
        bottomPanel.getStyleClass().add("panel");
        Label bottomTitle = new Label("Посещения през последните 30 дни");
        bottomTitle.getStyleClass().add("panel-title");
        monthLine.setPrefHeight(190);
        monthLine.setLegendVisible(false);
        bottomPanel.getChildren().addAll(bottomTitle, monthLine);
        VBox.setVgrow(monthLine, Priority.ALWAYS);

        main.getChildren().addAll(greetingRow, kpis, centerRow, bottomPanel);
        VBox.setVgrow(centerRow, Priority.ALWAYS);
        return main;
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
                    MenuItem discount = new MenuItem("Отстъпка...");
                    MenuItem delete = new MenuItem("Изтрий");
                    visit.setOnAction(e -> { table.getSelectionModel().select(s); onVisit(); });
                    discount.setOnAction(e -> { table.getSelectionModel().select(s); onDiscount(); });
                    delete.setOnAction(e -> { table.getSelectionModel().select(s); onDelete(); });
                    menu.getItems().addAll(visit, discount, delete);
                    dots.setOnAction(e -> menu.show(dots, javafx.geometry.Side.BOTTOM, 0, 0));
                    setGraphic(dots);
                }
            }
        });
        actionsCol.setPrefWidth(90);

        table.getColumns().addAll(clientCol, planCol, priceCol, visitsCol, statusCol, actionsCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        // контекстно меню и при кликване на ред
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

        // donut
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

        // bar chart по дни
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

    // ==================== ДАННИ И ДИАГРАМИ ====================

    private void applyFilter(String query) {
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

            activeCountVal.setText(String.valueOf(active));
            activeCountBadge.setText(total > 0 ? Math.round(active * 100.0 / total) + "% от всички" : "—");
            visitsTodayVal.setText(String.valueOf(today));
            visitsTodayBadge.setText("днес");
            revenueVal.setText(String.format("%,.0f лв.", revenue).replace(',', ' '));
            revenueBadge.setText("активни");
            expiringVal.setText(String.valueOf(expiring));
            expiringBadge.setText("≤ 3 посещения");
        } catch (SQLException e) {
            showError("Грешка при зареждане на статистиките", e.getMessage());
        }
    }

    private void refreshCharts() {
        try {
            // donut
            planDonut.setData(FXCollections.observableArrayList());
            long total = allSubscriptions.size();
            donutTotal.setText(String.valueOf(total));
            repository.planDistribution().forEach((plan, count) -> {
                String pct = total > 0 ? String.format("%.0f%%", count * 100.0 / total) : "0%";
                planDonut.getData().add(new PieChart.Data(plan.name() + "  " + pct, count));
            });

            // bar по дни от седмицата
            weekBar.getData().clear();
            XYChart.Series<String, Number> weekSeries = new XYChart.Series<>();
            Map<Integer, Long> perDay = repository.visitsPerWeekday();
            int todayIdx = LocalDate.now().getDayOfWeek().getValue() - 1; // Пн=0
            for (int i = 0; i < 7; i++) {
                weekSeries.getData().add(new XYChart.Data<>(WEEKDAYS[i], perDay.getOrDefault(i, 0L)));
            }
            weekBar.getData().add(weekSeries);
            // оцвети днешния ден в зелено
            Platform.runLater(() -> {
                weekBar.lookupAll(".chart-bar").forEach(n -> n.getStyleClass().add("bar-default"));
                if (todayIdx >= 0 && todayIdx < weekSeries.getData().size()) {
                    XYChart.Data<String, Number> today = weekSeries.getData().get(todayIdx);
                    Platform.runLater(() -> {
                        if (today.getNode() != null) {
                            today.getNode().setStyle("-fx-bar-fill: #22C55E;");
                        }
                    });
                }
            });

            // area chart за последните 30 дни
            monthLine.getData().clear();
            XYChart.Series<String, Number> lineSeries = new XYChart.Series<>();
            repository.visitsPerDay().forEach((day, count) ->
                    lineSeries.getData().add(new XYChart.Data<>(day.toString(), count)));
            monthLine.getData().add(lineSeries);
        } catch (SQLException e) {
            showError("Грешка при зареждане на диаграмите", e.getMessage());
        }
    }

    // ==================== ДИАЛОЗИ И ДЕЙСТВИЯ ====================

    private void showAddDialog() {
        Dialog<Subscription> dialog = new Dialog<>();
        dialog.setTitle("Нов абонамент");
        dialog.setHeaderText("Създаване на нов абонамент");
        dialog.getDialogPane().getStyleClass().add("dialog-pane");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField nameField = new TextField();
        nameField.setPromptText("Име на клиента");
        ComboBox<PlanType> planBox = new ComboBox<>(FXCollections.observableArrayList(PlanType.values()));
        planBox.setPromptText("План");
        planBox.setMaxWidth(Double.MAX_VALUE);
        TextField priceField = new TextField();
        priceField.setPromptText("Цена (лв.)");
        Spinner<Integer> visitsSpinner = new Spinner<>(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 1000, 12));
        visitsSpinner.setEditable(true);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));
        grid.add(new Label("Клиент"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("План"), 0, 1);
        grid.add(planBox, 1, 1);
        grid.add(new Label("Цена"), 0, 2);
        grid.add(priceField, 1, 2);
        grid.add(new Label("Посещения"), 0, 3);
        grid.add(visitsSpinner, 1, 3);
        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                double price = Double.parseDouble(priceField.getText().trim().replace(',', '.'));
                return service.createSubscription(nameField.getText(), planBox.getValue(), price, visitsSpinner.getValue());
            }
            return null;
        });

        Optional<Subscription> result = dialog.showAndWait();
        result.ifPresent(created -> {
            refresh();
            showInfo("Абонаментът е записан", "№" + created.getId() + " — " + created.getMemberName());
        });
        if (result.isEmpty() && dialog.getResult() == null && !nameField.getText().isBlank()) {
            // невалидни данни — сервисът хвърля, показваме грешката
        }
    }

    private void onVisit() {
        Subscription selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Няма избран запис", "Моля, избери абонамент от таблицата.");
            return;
        }
        try {
            Subscription updated = service.registerVisit(selected.getId());
            refresh();
            showInfo("Посещението е регистрирано",
                    updated.getMemberName() + " — остават " + updated.getRemainingVisits() + " посещения"
                            + (updated.isActive() ? "." : "; абонаментът е изчерпан."));
        } catch (RuntimeException e) {
            showError("Посещението не може да се регистрира", e.getMessage());
            refresh();
        }
    }

    private void onDiscount() {
        Subscription selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Няма избран запис", "Моля, избери абонамент от таблицата.");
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
            showError("Невалиден процент", "Въведи цяло число между 0 и 50.");
        } catch (RuntimeException e) {
            showError("Грешка при отстъпката", e.getMessage());
        }
    }

    private void onDelete() {
        Subscription selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Няма избран запис", "Моля, избери абонамент от таблицата.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Изтриване");
        confirm.setHeaderText("Изтриване на абонамент №" + selected.getId());
        confirm.setContentText("Сигурен ли си, че искаш да изтрiesz " + selected.getMemberName() + "?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                service.deleteById(selected.getId());
                refresh();
                showInfo("Изтрит", "Абонамент №" + selected.getId() + " е изтрит.");
            } catch (RuntimeException e) {
                showError("Грешка при изтриване", e.getMessage());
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

    public static void showError(String header, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("FitTrack — грешка");
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String header, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("FitTrack");
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
