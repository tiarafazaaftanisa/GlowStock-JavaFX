package glowstock.ui;

import glowstock.exception.InvalidOrderException;
import glowstock.model.KatalogItem;
import glowstock.model.KategoriProduk;
import glowstock.model.OrderBundling;
import glowstock.model.OrderReguler;
import glowstock.model.ProdukOrder;
import glowstock.service.CsvService;
import glowstock.service.OrderManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

// JavaFX GUI: tampilan utama GlowStock bergaya Editorial Pastel Bento murni dengan kode Java
public class MainView {

    public static final String PATH_KATALOG = "data/katalog_supplier.csv";
    public static final String PATH_PESANAN = "data/pesanan_restock.csv";
    private static final Locale LOCALE_ID = Locale.of("id", "ID");

    // Ikon vektor SVG monokrom dalam koordinat 14x14 agar tetap tajam tanpa emoji
    private static final String ICON_CROWN =
            "M 3.5 12.5 L 1.5 4.5 L 6.0 9.0 L 10.0 2.0 L 14.0 9.0 L 18.5 4.5 L 16.5 12.5 Z M 3.5 15.2 H 16.5";
    private static final String ICON_DASHBOARD =
            "M 1 1 H 6 V 6 H 1 Z M 8 1 H 13 V 6 H 8 Z M 1 8 H 6 V 13 H 1 Z M 8 8 H 13 V 13 H 8 Z";
    private static final String ICON_SAVE =
            "M 7 1 V 9 M 4 6 L 7 9 L 10 6 M 2 10 V 13 H 12 V 10";
    private static final String ICON_RELOAD =
            "M 12 4 A 5 5 0 1 0 12 10 M 12 1 V 4 H 9";
    private static final String ICON_MESSAGE =
            "M 2 2 H 12 V 10 H 6 L 3 13 V 10 H 2 Z";
    private static final String ICON_SEARCH =
            "M 6 1 A 4.5 4.5 0 1 0 6 10 A 4.5 4.5 0 1 0 6 1 M 9.5 9.5 L 13 13";

    // Lapisan service (logika bisnis & File I/O dari Tahap 2)
    private final OrderManager orderManager = new OrderManager();
    private final CsvService csvService = new CsvService();

    // Collections ObservableList: sumber data reaktif untuk TableView & ComboBox
    private final ObservableList<ProdukOrder> dataTabel = FXCollections.observableArrayList();
    private final ObservableList<KatalogItem> dataKatalog = FXCollections.observableArrayList();
    private final ObservableList<String> dataFilterSupplier = FXCollections.observableArrayList();

    private final Stage stage;
    private final BorderPane root = new BorderPane();

    // Komponen Bento Metric Cards
    private final Label lblJumlahItem = new Label("0 item");
    private final Label lblSubItem = new Label("0 baris order aktif");
    private final Label lblTotalEstimasi = new Label("Rp 0");
    private final Label lblJumlahKatalog = new Label("0 produk");
    private final Label lblSubKatalog = new Label("Memuat supplier...");

    // Komponen form
    private final ComboBox<KatalogItem> cbKatalog = new ComboBox<>(dataKatalog);
    private final TextField txtSku = new TextField();
    private final TextField txtNama = new TextField();
    private final TextField txtSupplier = new TextField();
    private final ComboBox<KategoriProduk> cbKategori = new ComboBox<>();
    private final TextField txtHarga = new TextField();
    private final TextField txtJumlah = new TextField();
    private final ToggleGroup tgTipe = new ToggleGroup();
    private final RadioButton rbReguler = new RadioButton("Reguler");
    private final RadioButton rbBundling = new RadioButton("Bundling (-10%, Min. 6)");

    // Komponen tabel & filter
    private final TextField txtCari = new TextField();
    private final ComboBox<String> cbFilterSupplier = new ComboBox<>(dataFilterSupplier);
    private final TableView<ProdukOrder> tabel = new TableView<>(dataTabel);
    private final Label lblCountPill = new Label("0 baris");

    // Komponen status di sidebar
    private final Region statusDot = new Region();
    private final Label lblStatus = new Label("Siap");
    private final ProgressIndicator progressIndicator = new ProgressIndicator();
    private int jumlahTaskAktif = 0;

    public MainView(Stage stage) {
        this.stage = stage;
        root.getStyleClass().add("main-container");
        root.setLeft(buatSidebar());
        root.setCenter(buatWorkspaceUtama());

        refreshFilterSupplier();
        refreshTabel();
        muatDataAwal();
    }

    public BorderPane getRoot() {
        return root;
    }

    // ===================================================================
    // Helper Ikon SVG Monokrom
    // ===================================================================
    private StackPane buatIkonSvg(String pathData, Color warna) {
        SVGPath svg = new SVGPath();
        svg.setContent(pathData);
        svg.setFill(Color.TRANSPARENT);
        svg.setStroke(warna);
        svg.setStrokeWidth(1.5);
        svg.setStrokeLineCap(StrokeLineCap.ROUND);
        svg.setStrokeLineJoin(StrokeLineJoin.ROUND);

        StackPane box = new StackPane(svg);
        box.setPrefSize(16, 16);
        box.setMinSize(16, 16);
        box.setMaxSize(16, 16);
        return box;
    }

    // Ikon mahkota vektor 3 puncak simetris warna Butter Yellow untuk brand logo
    private StackPane buatIkonMahkota() {
        SVGPath mahkota = new SVGPath();
        mahkota.setContent(ICON_CROWN);
        mahkota.setFill(Color.web("#F6D76B", 0.20));
        mahkota.setStroke(Color.web("#F6D76B"));
        mahkota.setStrokeWidth(1.65);
        mahkota.setStrokeLineCap(StrokeLineCap.ROUND);
        mahkota.setStrokeLineJoin(StrokeLineJoin.ROUND);

        StackPane box = new StackPane(mahkota);
        box.setPrefSize(20, 20);
        box.setMinSize(20, 20);
        box.setMaxSize(20, 20);
        return box;
    }

    // ===================================================================
    // JavaFX GUI: LEFT DARK SIDEBAR (#161618)
    // ===================================================================
    private VBox buatSidebar() {
        // Brand mark ikon mahkota vektor + identitas aplikasi
        StackPane brandMark = new StackPane(buatIkonMahkota());
        brandMark.getStyleClass().add("brand-mark");

        Label brandTitle = new Label("GlowStock");
        brandTitle.getStyleClass().add("brand-title");
        Label brandSubtitle = new Label("Supplier Restock");
        brandSubtitle.getStyleClass().add("brand-subtitle");
        VBox brandText = new VBox(1, brandTitle, brandSubtitle);

        HBox brandBox = new HBox(10, brandMark, brandText);
        brandBox.setAlignment(Pos.CENTER_LEFT);
        brandBox.setPadding(new Insets(0, 4, 14, 4));

        Label lblNav = new Label("NAVIGASI");
        lblNav.getStyleClass().add("sidebar-section-label");

        Button navDashboard =
                buatTombolNavigasi("Dashboard Order", ICON_DASHBOARD, true);
        navDashboard.setOnAction(e -> tabel.requestFocus());

        Label lblAksi = new Label("AKSI CEPAT");
        lblAksi.getStyleClass().add("sidebar-section-label");

        Button navSimpan = buatTombolNavigasi("Simpan ke CSV", ICON_SAVE, false);
        navSimpan.setOnAction(e -> aksiSimpanCsv());

        Button navMuat = buatTombolNavigasi("Muat Ulang CSV", ICON_RELOAD, false);
        navMuat.setOnAction(e -> aksiMuatPesanan(true));

        Button navWa = buatTombolNavigasi("Format WhatsApp", ICON_MESSAGE, false);
        navWa.setOnAction(e -> tampilkanDialogWhatsApp());

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        // Indikator status aplikasi di bawah sidebar
        Label statusTitle = new Label("STATUS SISTEM");
        statusTitle.getStyleClass().add("sidebar-status-title");

        statusDot.setPrefSize(8, 8);
        statusDot.setMinSize(8, 8);
        statusDot.setMaxSize(8, 8);
        statusDot.getStyleClass().add("status-dot-ready");

        progressIndicator.setPrefSize(14, 14);
        progressIndicator.setMaxSize(14, 14);
        progressIndicator.getStyleClass().add("sidebar-progress");
        progressIndicator.setVisible(false);
        progressIndicator.setManaged(false);

        lblStatus.getStyleClass().add("sidebar-status-text");
        lblStatus.setWrapText(true);

        HBox statusRow = new HBox(8, statusDot, progressIndicator, lblStatus);
        statusRow.setAlignment(Pos.CENTER_LEFT);

        VBox statusBox = new VBox(6, statusTitle, statusRow);
        statusBox.getStyleClass().add("sidebar-status-box");

        VBox sidebar =
                new VBox(
                        6,
                        brandBox,
                        lblNav,
                        navDashboard,
                        lblAksi,
                        navSimpan,
                        navMuat,
                        navWa,
                        spacer,
                        statusBox);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(212);
        sidebar.setMinWidth(200);
        sidebar.setMaxWidth(220);
        return sidebar;
    }

    private Button buatTombolNavigasi(String teks, String ikonPath, boolean aktif) {
        Color warnaIkon = aktif ? Color.web("#161618") : Color.web("#C7C7CC");
        Button btn = new Button(teks, buatIkonSvg(ikonPath, warnaIkon));
        btn.setGraphicTextGap(10);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.getStyleClass().add(aktif ? "nav-btn-active" : "nav-btn");
        return btn;
    }

    // ===================================================================
    // JavaFX GUI: MAIN WORKSPACE (#F6F5F0)
    // ===================================================================
    private VBox buatWorkspaceUtama() {
        VBox workspace =
                new VBox(
                        18,
                        buatHeaderMinimalis(),
                        buatBentoCards(),
                        buatAreaKerja());
        workspace.getStyleClass().add("workspace");
        VBox.setVgrow(workspace.getChildren().get(2), Priority.ALWAYS);
        return workspace;
    }

    private HBox buatHeaderMinimalis() {
        Label judul = new Label("Supplier Restock Overview");
        judul.getStyleClass().add("page-title");
        Label subjudul =
                new Label("Kelola daftar belanja supplier tanpa pencatatan manual");
        subjudul.getStyleClass().add("page-subtitle");
        VBox boxJudul = new VBox(2, judul, subjudul);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Kolom pencarian bergaya pill putih
        txtCari.setPromptText("Cari SKU, produk, atau supplier...");
        txtCari.getStyleClass().add("search-input");
        txtCari.textProperty().addListener((obs, lama, baru) -> refreshTabel());
        HBox.setHgrow(txtCari, Priority.ALWAYS);

        HBox searchPill = new HBox(8, buatIkonSvg(ICON_SEARCH, Color.web("#6E6C67")), txtCari);
        searchPill.setAlignment(Pos.CENTER_LEFT);
        searchPill.getStyleClass().add("search-pill");
        searchPill.setPrefWidth(275);
        txtCari.focusedProperty().addListener((obs, lama, fokus) -> {
            if (fokus) {
                if (!searchPill.getStyleClass().contains("search-pill-focused")) {
                    searchPill.getStyleClass().add("search-pill-focused");
                }
            } else {
                searchPill.getStyleClass().remove("search-pill-focused");
            }
        });

        cbFilterSupplier.setPrefWidth(210);
        cbFilterSupplier.getStyleClass().add("filter-pill");
        cbFilterSupplier.valueProperty().addListener((obs, lama, baru) -> refreshTabel());

        HBox controls = new HBox(10, searchPill, cbFilterSupplier);
        controls.setAlignment(Pos.CENTER_RIGHT);

        HBox header = new HBox(16, boxJudul, spacer, controls);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private GridPane buatBentoCards() {
        GridPane bento = new GridPane();
        bento.setHgap(16);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 3.0);
            cc.setHgrow(Priority.ALWAYS);
            bento.getColumnConstraints().add(cc);
        }

        VBox card1 = buatKartuBento("Total Pesanan", lblJumlahItem, lblSubItem, "bento-yellow");
        VBox card2 =
                buatKartuBento(
                        "Estimasi Biaya",
                        lblTotalEstimasi,
                        new Label("Akumulasi sesuai filter aktif"),
                        "bento-pink");
        VBox card3 =
                buatKartuBento("Katalog Tersedia", lblJumlahKatalog, lblSubKatalog, "bento-sage");

        bento.add(card1, 0, 0);
        bento.add(card2, 1, 0);
        bento.add(card3, 2, 0);
        return bento;
    }

    private VBox buatKartuBento(
            String labelText, Label valueLabel, Label captionLabel, String warnaClass) {
        Label lbl = new Label(labelText);
        lbl.getStyleClass().add("bento-label");
        valueLabel.getStyleClass().add("bento-value");
        captionLabel.getStyleClass().add("bento-caption");

        VBox card = new VBox(6, lbl, valueLabel, captionLabel);
        card.getStyleClass().addAll("bento-card", warnaClass);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private HBox buatAreaKerja() {
        ScrollPane panelForm = buatPanelForm();
        VBox panelTabel = buatPanelTabel();
        HBox.setHgrow(panelTabel, Priority.ALWAYS);

        HBox area = new HBox(18, panelForm, panelTabel);
        VBox.setVgrow(area, Priority.ALWAYS);
        return area;
    }

    // ===================================================================
    // JavaFX GUI: PANEL FORM INPUT PESANAN (KIRI)
    // ===================================================================
    private ScrollPane buatPanelForm() {
        Label judul = new Label("Input Pesanan");
        judul.getStyleClass().add("card-title");
        Label subjudul = new Label("Pilih katalog atau isi data manual");
        subjudul.getStyleClass().add("card-subtitle");

        // Pemilih cepat dari katalog
        cbKatalog.setPromptText("Memuat katalog...");
        cbKatalog.setMaxWidth(Double.MAX_VALUE);
        cbKatalog.setVisibleRowCount(12);
        cbKatalog.getStyleClass().add("form-combo");
        cbKatalog.valueProperty().addListener((obs, lama, baru) -> {
            if (baru != null) {
                isiFormDariKatalog(baru);
            }
        });
        VBox boxKatalog = buatGrupField("Pilih Cepat dari Katalog", cbKatalog);

        // Input fields
        txtSku.setPromptText("SKN-001");
        txtSku.getStyleClass().add("form-field");

        cbKategori.getItems().setAll(KategoriProduk.values());
        cbKategori.setPromptText("Pilih kategori");
        cbKategori.setMaxWidth(Double.MAX_VALUE);
        cbKategori.getStyleClass().add("form-combo");

        txtNama.setPromptText("Facial Wash Gentle 100ml");
        txtNama.getStyleClass().add("form-field");

        txtSupplier.setPromptText("PT Glow Nusantara");
        txtSupplier.getStyleClass().add("form-field");

        txtHarga.setPromptText("45000");
        txtHarga.getStyleClass().add("form-field");

        txtJumlah.setPromptText("6");
        txtJumlah.getStyleClass().add("form-field");

        // Baris 2 kolom: SKU & Kategori
        GridPane rowSkuKat = buatGridDuaKolom(42, 58);
        rowSkuKat.add(buatGrupField("SKU", txtSku), 0, 0);
        rowSkuKat.add(buatGrupField("Kategori", cbKategori), 1, 0);

        // Baris 2 kolom: Harga Satuan & Jumlah (Qty)
        GridPane rowHargaQty = buatGridDuaKolom(58, 42);
        rowHargaQty.add(buatGrupField("Harga Satuan (Rp)", txtHarga), 0, 0);
        rowHargaQty.add(buatGrupField("Jumlah (Qty)", txtJumlah), 1, 0);

        // Pilihan Tipe Order
        rbReguler.setToggleGroup(tgTipe);
        rbBundling.setToggleGroup(tgTipe);
        rbReguler.setSelected(true);
        rbReguler.getStyleClass().add("radio-option");
        rbBundling.getStyleClass().add("radio-option");
        rbReguler.setMinWidth(Region.USE_PREF_SIZE);
        rbBundling.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(rbBundling, Priority.ALWAYS);
        HBox boxTipe = new HBox(8, rbReguler, rbBundling);
        VBox grupTipe = buatGrupField("Tipe Order", boxTipe);

        // Tombol CRUD
        Button btnTambah = buatTombol("Tambah Pesanan", "btn-primary");
        btnTambah.setMaxWidth(Double.MAX_VALUE);
        btnTambah.setOnAction(e -> aksiTambah());

        Button btnUbah = buatTombol("Ubah", "btn-secondary");
        Button btnHapus = buatTombol("Hapus", "btn-danger");
        Button btnReset = buatTombol("Reset", "btn-secondary");
        btnUbah.setOnAction(e -> aksiUbah());
        btnHapus.setOnAction(e -> aksiHapus());
        btnReset.setOnAction(e -> resetForm());

        GridPane barisSekunder = new GridPane();
        barisSekunder.setHgap(8);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 3.0);
            cc.setHgrow(Priority.ALWAYS);
            barisSekunder.getColumnConstraints().add(cc);
        }
        for (Button b : List.of(btnUbah, btnHapus, btnReset)) {
            b.setMaxWidth(Double.MAX_VALUE);
        }
        barisSekunder.add(btnUbah, 0, 0);
        barisSekunder.add(btnHapus, 1, 0);
        barisSekunder.add(btnReset, 2, 0);

        VBox boxTombol = new VBox(8, btnTambah, barisSekunder);

        VBox card =
                new VBox(
                        9,
                        new VBox(2, judul, subjudul),
                        boxKatalog,
                        new Separator(),
                        rowSkuKat,
                        buatGrupField("Nama Produk", txtNama),
                        buatGrupField("Supplier", txtSupplier),
                        rowHargaQty,
                        grupTipe,
                        new Separator(),
                        boxTombol);
        card.getStyleClass().add("card");

        ScrollPane scroll = new ScrollPane(card);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setPrefWidth(366);
        scroll.setMinWidth(350);
        scroll.setMaxWidth(382);
        scroll.getStyleClass().add("form-scroll");
        return scroll;
    }

    private GridPane buatGridDuaKolom(double persenKiri, double persenKanan) {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(persenKiri);
        c1.setHgrow(Priority.ALWAYS);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(persenKanan);
        c2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c1, c2);
        return grid;
    }

    private VBox buatGrupField(String label, Node input) {
        Label lbl = new Label(label);
        lbl.getStyleClass().add("field-label");
        if (input instanceof Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
        }
        return new VBox(5, lbl, input);
    }

    private Button buatTombol(String teks, String styleClass) {
        Button b = new Button(teks);
        b.getStyleClass().add(styleClass);
        return b;
    }

    // ===================================================================
    // JavaFX GUI: PANEL TABEL PESANAN (KANAN)
    // ===================================================================
    private VBox buatPanelTabel() {
        Label judul = new Label("Daftar Pesanan");
        judul.getStyleClass().add("card-title");
        lblCountPill.getStyleClass().add("count-pill");
        HBox kiriHeader = new HBox(10, judul, lblCountPill);
        kiriHeader.setAlignment(Pos.CENTER_LEFT);

        Region spacerHeader = new Region();
        HBox.setHgrow(spacerHeader, Priority.ALWAYS);

        Label hint = new Label("Klik baris untuk mengedit");
        hint.getStyleClass().add("hint-text");

        HBox headerCard = new HBox(12, kiriHeader, spacerHeader, hint);
        headerCard.setAlignment(Pos.CENTER_LEFT);

        konfigurasiTabel();
        VBox.setVgrow(tabel, Priority.ALWAYS);

        // Footer aksi ringkas di bawah tabel
        Label infoCsv = new Label("File aktif: " + PATH_PESANAN);
        infoCsv.getStyleClass().add("hint-text");
        infoCsv.setMinWidth(0);

        Region spacerBawah = new Region();
        HBox.setHgrow(spacerBawah, Priority.ALWAYS);

        Button btnMuat = buatTombol("Muat Ulang", "btn-secondary");
        Button btnWa = buatTombol("Generate Teks WA", "btn-secondary");
        Button btnSimpan = buatTombol("Simpan CSV", "btn-primary");
        for (Button b : List.of(btnMuat, btnWa, btnSimpan)) {
            b.setMinWidth(Region.USE_PREF_SIZE);
        }
        btnMuat.setOnAction(e -> aksiMuatPesanan(true));
        btnWa.setOnAction(e -> tampilkanDialogWhatsApp());
        btnSimpan.setOnAction(e -> aksiSimpanCsv());

        HBox footerCard = new HBox(8, infoCsv, spacerBawah, btnMuat, btnWa, btnSimpan);
        footerCard.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(14, headerCard, tabel, new Separator(), footerCard);
        card.getStyleClass().add("card");
        VBox.setVgrow(card, Priority.ALWAYS);
        return card;
    }

    // JavaFX GUI: kolom TableView memakai lambda SimpleStringProperty (tanpa PropertyValueFactory)
    private void konfigurasiTabel() {
        TableColumn<ProdukOrder, String> colSku = buatKolom("SKU", 84);
        colSku.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSku()));

        TableColumn<ProdukOrder, String> colNama = buatKolom("Nama Produk", 162);
        colNama.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNamaProduk()));

        TableColumn<ProdukOrder, String> colSupplier = buatKolom("Supplier", 126);
        colSupplier.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSupplier()));

        TableColumn<ProdukOrder, String> colKategori = buatKolom("Kategori", 118);
        colKategori.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().getKategori().getLabel()));
        colKategori.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();
            {
                setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    badge.setText(item);
                    badge.getStyleClass().setAll("badge-pill");
                    if ("Skincare".equalsIgnoreCase(item)) {
                        badge.getStyleClass().add("badge-skincare");
                    } else if ("Bodycare".equalsIgnoreCase(item)) {
                        badge.getStyleClass().add("badge-bodycare");
                    } else {
                        badge.getStyleClass().add("badge-tools");
                    }
                    setGraphic(badge);
                }
            }
        });

        TableColumn<ProdukOrder, String> colTipe = buatKolom("Tipe", 94);
        colTipe.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTipeOrder()));
        colTipe.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();
            {
                setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    badge.setText(item);
                    badge.getStyleClass().setAll("badge-pill");
                    if ("Bundling".equalsIgnoreCase(item)) {
                        badge.getStyleClass().add("badge-bundling");
                    } else {
                        badge.getStyleClass().add("badge-reguler");
                    }
                    setGraphic(badge);
                }
            }
        });

        TableColumn<ProdukOrder, String> colHarga = buatKolom("Harga", 94);
        colHarga.setCellValueFactory(
                c -> new SimpleStringProperty(formatRupiah(c.getValue().getHargaSatuan())));
        colHarga.setStyle("-fx-alignment: CENTER-RIGHT;");

        TableColumn<ProdukOrder, String> colQty = buatKolom("Qty", 50);
        colQty.setCellValueFactory(
                c -> new SimpleStringProperty(String.valueOf(c.getValue().getJumlah())));
        colQty.setStyle("-fx-alignment: CENTER;");

        TableColumn<ProdukOrder, String> colSubtotal = buatKolom("Subtotal", 104);
        colSubtotal.setCellValueFactory(
                c -> new SimpleStringProperty(formatRupiah(c.getValue().getSubtotal())));
        colSubtotal.setStyle("-fx-alignment: CENTER-RIGHT;");

        TableColumn<ProdukOrder, String> colKet = buatKolom("Keterangan", 178);
        colKet.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getKeterangan()));

        tabel.getColumns().setAll(
                List.of(colSku, colNama, colSupplier, colKategori, colTipe, colHarga, colQty,
                        colSubtotal, colKet));
        tabel.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        tabel.setPlaceholder(
                new Label("Belum ada pesanan. Tambahkan item melalui panel Input Pesanan."));

        // Klik baris untuk mengisi kembali form sebelah kiri (Update / Delete)
        tabel.getSelectionModel().selectedItemProperty().addListener((obs, lama, baru) -> {
            if (baru != null) {
                isiFormDariOrder(baru);
            }
        });
    }

    private TableColumn<ProdukOrder, String> buatKolom(String judul, double lebar) {
        TableColumn<ProdukOrder, String> kolom = new TableColumn<>(judul);
        kolom.setPrefWidth(lebar);
        kolom.setMinWidth(Math.round(lebar * 0.85));
        return kolom;
    }

    // ===================================================================
    // Multithreading: helper menjalankan Task di background thread (daemon)
    // ===================================================================
    private <T> void jalankanTask(
            Task<T> task, String pesanMulai, Consumer<T> onSukses, String judulGagal) {
        mulaiProses(pesanMulai);

        // Dipanggil di JavaFX Application Thread setelah Task selesai
        task.setOnSucceeded(e -> {
            selesaiProses(false);
            onSukses.accept(task.getValue());
        });

        // Exception Handling: error IOException dari background thread ditangani di sini
        task.setOnFailed(e -> {
            selesaiProses(true);
            Throwable err = task.getException();
            String pesan =
                    err != null && err.getMessage() != null
                            ? err.getMessage()
                            : "Terjadi kesalahan tidak terduga.";
            lblStatus.setText(judulGagal);
            tampilkanAlert(Alert.AlertType.ERROR, judulGagal, pesan);
        });

        Thread thread = new Thread(task, "GlowStock-Worker");
        thread.setDaemon(true);
        thread.start();
    }

    private void mulaiProses(String pesan) {
        jumlahTaskAktif++;
        lblStatus.setText(pesan);
        statusDot.setVisible(false);
        statusDot.setManaged(false);
        progressIndicator.setVisible(true);
        progressIndicator.setManaged(true);
    }

    private void selesaiProses(boolean gagal) {
        jumlahTaskAktif = Math.max(0, jumlahTaskAktif - 1);
        if (jumlahTaskAktif == 0) {
            progressIndicator.setVisible(false);
            progressIndicator.setManaged(false);
            statusDot.setVisible(true);
            statusDot.setManaged(true);
            statusDot.getStyleClass().setAll(gagal ? "status-dot-error" : "status-dot-ready");
        }
    }

    private void muatDataAwal() {
        aksiMuatKatalog();
        aksiMuatPesanan(false);
    }

    // Multithreading: memuat katalog supplier di background
    private void aksiMuatKatalog() {
        Task<List<KatalogItem>> task = new Task<>() {
            @Override
            protected List<KatalogItem> call() throws Exception {
                return csvService.muatKatalog(PATH_KATALOG);
            }
        };
        jalankanTask(
                task,
                "Memuat katalog...",
                hasil -> {
                    dataKatalog.setAll(hasil);
                    cbKatalog.setPromptText("Pilih produk (" + hasil.size() + " tersedia)");
                    perbaruiInfoKatalog(hasil);
                    lblStatus.setText("Siap • " + hasil.size() + " katalog");
                },
                "Gagal memuat katalog");
    }

    // Multithreading: memuat pesanan dari CSV di background
    private void aksiMuatPesanan(boolean tampilkanInfo) {
        Task<List<ProdukOrder>> task = new Task<>() {
            @Override
            protected List<ProdukOrder> call() throws Exception {
                return csvService.muatPesanan(PATH_PESANAN);
            }
        };
        jalankanTask(
                task,
                "Memuat CSV...",
                hasil -> {
                    orderManager.setDaftarPesanan(hasil);
                    refreshFilterSupplier();
                    refreshTabel();
                    lblStatus.setText(
                            hasil.size() + " pesanan dimuat • " + dataKatalog.size() + " katalog");
                    if (tampilkanInfo) {
                        tampilkanAlert(
                                Alert.AlertType.INFORMATION,
                                "Muat Ulang Berhasil",
                                hasil.size() + " pesanan berhasil dimuat dari " + PATH_PESANAN + ".");
                    }
                },
                "Gagal memuat pesanan");
    }

    // Multithreading: menyimpan pesanan ke CSV di background
    private void aksiSimpanCsv() {
        List<ProdukOrder> snapshot = orderManager.ambilSemua();
        Task<Integer> task = new Task<>() {
            @Override
            protected Integer call() throws Exception {
                csvService.simpanPesanan(snapshot, PATH_PESANAN);
                return snapshot.size();
            }
        };
        jalankanTask(
                task,
                "Menyimpan CSV...",
                jumlah -> {
                    lblStatus.setText("Tersimpan • " + jumlah + " pesanan");
                    tampilkanAlert(
                            Alert.AlertType.INFORMATION,
                            "Simpan CSV Berhasil",
                            jumlah + " pesanan berhasil disimpan ke " + PATH_PESANAN + ".");
                },
                "Gagal menyimpan CSV");
    }

    // ===================================================================
    // CRUD + Exception Handling
    // ===================================================================
    private ProdukOrder bacaOrderDariForm() throws InvalidOrderException {
        String teksHarga = txtHarga.getText() == null ? "" : txtHarga.getText().trim();
        String teksJumlah = txtJumlah.getText() == null ? "" : txtJumlah.getText().trim();
        if (teksHarga.isEmpty() || teksJumlah.isEmpty()) {
            throw new NumberFormatException("Harga Satuan dan Jumlah wajib diisi.");
        }
        // String Operation: membersihkan prefix Rp, spasi, dan pemisah ribuan
        double harga = Double.parseDouble(
                teksHarga.replaceAll("(?i)rp", "").replace(" ", "").replace(".", "").replace(',', '.'));
        int jumlah = Integer.parseInt(teksJumlah);

        String sku = txtSku.getText();
        String nama = txtNama.getText();
        String supplier = txtSupplier.getText();
        KategoriProduk kategori = cbKategori.getValue();

        // Polimorfisme: membangun OrderBundling atau OrderReguler sesuai pilihan
        if (rbBundling.isSelected()) {
            return new OrderBundling(sku, nama, supplier, kategori, harga, jumlah);
        }
        return new OrderReguler(sku, nama, supplier, kategori, harga, jumlah);
    }

    private void aksiTambah() {
        try {
            ProdukOrder order = bacaOrderDariForm();
            orderManager.tambah(order);
            refreshFilterSupplier();
            refreshTabel();
            lblStatus.setText("Ditambahkan • " + order.getSku());
            resetForm();
        } catch (InvalidOrderException e) {
            // Exception Handling: validasi aturan domain order
            tampilkanAlert(Alert.AlertType.WARNING, "Data Order Tidak Valid", e.getMessage());
        } catch (NumberFormatException e) {
            // Exception Handling: validasi format angka harga/jumlah
            tampilkanAlert(
                    Alert.AlertType.WARNING,
                    "Format Angka Tidak Valid",
                    "Harga Satuan dan Jumlah harus berupa angka yang valid.\n"
                            + "Contoh harga: 45000 dan jumlah: 6.");
        }
    }

    private void aksiUbah() {
        ProdukOrder terpilih = tabel.getSelectionModel().getSelectedItem();
        if (terpilih == null) {
            tampilkanAlert(
                    Alert.AlertType.INFORMATION,
                    "Belum Ada Baris Dipilih",
                    "Pilih salah satu baris pada Daftar Pesanan yang ingin diubah.");
            return;
        }
        int index = orderManager.ambilSemua().indexOf(terpilih);
        if (index < 0) {
            return;
        }
        try {
            ProdukOrder orderBaru = bacaOrderDariForm();
            orderManager.ubah(index, orderBaru);
            refreshFilterSupplier();
            refreshTabel();
            tabel.getSelectionModel().select(orderBaru);
            lblStatus.setText("Diperbarui • " + orderBaru.getSku());
        } catch (InvalidOrderException e) {
            tampilkanAlert(Alert.AlertType.WARNING, "Data Order Tidak Valid", e.getMessage());
        } catch (NumberFormatException e) {
            tampilkanAlert(
                    Alert.AlertType.WARNING,
                    "Format Angka Tidak Valid",
                    "Harga Satuan dan Jumlah harus berupa angka yang valid.\n"
                            + "Contoh harga: 45000 dan jumlah: 6.");
        }
    }

    private void aksiHapus() {
        ProdukOrder terpilih = tabel.getSelectionModel().getSelectedItem();
        if (terpilih == null) {
            tampilkanAlert(
                    Alert.AlertType.INFORMATION,
                    "Belum Ada Baris Dipilih",
                    "Pilih salah satu baris pada Daftar Pesanan yang ingin dihapus.");
            return;
        }
        Alert konfirmasi = buatAlert(
                Alert.AlertType.CONFIRMATION,
                "Konfirmasi Hapus Pesanan",
                "Hapus pesanan [" + terpilih.getSku() + "] " + terpilih.getNamaProduk() + "?");
        konfirmasi.showAndWait().ifPresent(jawaban -> {
            if (jawaban == ButtonType.OK) {
                int index = orderManager.ambilSemua().indexOf(terpilih);
                if (index >= 0) {
                    orderManager.hapus(index);
                    refreshFilterSupplier();
                    refreshTabel();
                    resetForm();
                    lblStatus.setText("Dihapus • " + terpilih.getSku());
                }
            }
        });
    }

    private void resetForm() {
        cbKatalog.getSelectionModel().clearSelection();
        cbKatalog.setValue(null);
        txtSku.clear();
        txtNama.clear();
        txtSupplier.clear();
        cbKategori.setValue(null);
        txtHarga.clear();
        txtJumlah.clear();
        rbReguler.setSelected(true);
        tabel.getSelectionModel().clearSelection();
    }

    private void isiFormDariKatalog(KatalogItem item) {
        txtSku.setText(item.getSku());
        txtNama.setText(item.getNamaProduk());
        txtSupplier.setText(item.getSupplier());
        cbKategori.setValue(item.getKategori());
        txtHarga.setText(String.format(Locale.US, "%.0f", item.getHargaSatuan()));
        if (txtJumlah.getText() == null || txtJumlah.getText().isBlank()) {
            txtJumlah.setText("1");
        }
        txtJumlah.requestFocus();
    }

    private void isiFormDariOrder(ProdukOrder order) {
        txtSku.setText(order.getSku());
        txtNama.setText(order.getNamaProduk());
        txtSupplier.setText(order.getSupplier());
        cbKategori.setValue(order.getKategori());
        txtHarga.setText(String.format(Locale.US, "%.0f", order.getHargaSatuan()));
        txtJumlah.setText(String.valueOf(order.getJumlah()));
        if (order instanceof OrderBundling) {
            rbBundling.setSelected(true);
        } else {
            rbReguler.setSelected(true);
        }
    }

    // ===================================================================
    // Collections ObservableList: sinkronisasi tabel, filter & Bento Cards
    // ===================================================================
    private void refreshTabel() {
        List<ProdukOrder> hasil = new ArrayList<>(orderManager.filterBySupplier(cbFilterSupplier.getValue()));
        String keyword = txtCari.getText();
        if (keyword != null && !keyword.isBlank()) {
            hasil.retainAll(orderManager.cari(keyword));
        }
        dataTabel.setAll(hasil);
        perbaruiRingkasan();
    }

    private void refreshFilterSupplier() {
        String pilihanLama = cbFilterSupplier.getValue();
        List<String> pilihan = new ArrayList<>();
        pilihan.add(OrderManager.SEMUA_SUPPLIER);
        pilihan.addAll(orderManager.ambilDaftarSupplier());
        dataFilterSupplier.setAll(pilihan);
        if (pilihanLama != null && pilihan.contains(pilihanLama)) {
            cbFilterSupplier.setValue(pilihanLama);
        } else {
            cbFilterSupplier.setValue(OrderManager.SEMUA_SUPPLIER);
        }
    }

    private void perbaruiInfoKatalog(List<KatalogItem> katalog) {
        lblJumlahKatalog.setText(katalog.size() + " produk");
        Set<String> supplierKatalog = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (KatalogItem item : katalog) {
            supplierKatalog.add(item.getSupplier());
        }
        lblSubKatalog.setText(supplierKatalog.size() + " supplier terdaftar");
    }

    private void perbaruiRingkasan() {
        List<ProdukOrder> semua = orderManager.ambilSemua();
        int totalUnit = 0;
        for (ProdukOrder order : dataTabel) {
            totalUnit += order.getJumlah();
        }
        lblJumlahItem.setText(dataTabel.size() + " item");
        lblCountPill.setText(dataTabel.size() + " baris");
        if (dataTabel.size() == semua.size()) {
            lblSubItem.setText(semua.size() + " baris order aktif (" + totalUnit + " unit)");
        } else {
            lblSubItem.setText(
                    dataTabel.size() + " dari " + semua.size() + " baris (" + totalUnit + " unit)");
        }
        lblTotalEstimasi.setText(formatRupiah(orderManager.hitungTotalEstimasi(dataTabel)));
    }

    private String formatRupiah(double nilai) {
        return String.format(LOCALE_ID, "Rp %,.0f", nilai);
    }

    // ===================================================================
    // JavaFX GUI: Dialog Format WhatsApp
    // ===================================================================
    private void tampilkanDialogWhatsApp() {
        String filter = cbFilterSupplier.getValue();
        String filterAktif = filter == null ? OrderManager.SEMUA_SUPPLIER : filter;
        String teks = orderManager.generateFormatWhatsApp(filter);

        Label judul = new Label("Format Pesanan WhatsApp");
        judul.getStyleClass().add("card-title");
        Label sub =
                new Label("Cakupan: " + filterAktif + " — siap disalin dan dikirim ke supplier");
        sub.getStyleClass().add("card-subtitle");

        TextArea area = new TextArea(teks);
        area.setWrapText(true);
        area.setEditable(true);
        area.getStyleClass().add("wa-text-area");
        VBox.setVgrow(area, Priority.ALWAYS);

        Stage dialog = new Stage();
        Button btnSalin = buatTombol("Salin ke Clipboard", "btn-primary");
        Button btnTutup = buatTombol("Tutup", "btn-secondary");
        btnSalin.setOnAction(e -> {
            ClipboardContent konten = new ClipboardContent();
            konten.putString(area.getText());
            Clipboard.getSystemClipboard().setContent(konten);
            btnSalin.setText("Tersalin ke Clipboard");
            lblStatus.setText("Teks WhatsApp disalin");
        });
        btnTutup.setOnAction(e -> dialog.close());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox barTombol = new HBox(10, spacer, btnTutup, btnSalin);

        VBox isi = new VBox(14, new VBox(2, judul, sub), area, barTombol);
        isi.getStyleClass().add("wa-window");

        Scene scene = new Scene(isi, 680, 560);
        if (root.getScene() != null) {
            scene.getStylesheets().addAll(root.getScene().getStylesheets());
        }
        dialog.setScene(scene);
        dialog.setTitle("GlowStock — Format Pesanan WhatsApp");
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.initOwner(stage);
        dialog.show();
    }

    // ===================================================================
    // Helper Alert
    // ===================================================================
    private Alert buatAlert(Alert.AlertType tipe, String header, String pesan) {
        Alert alert = new Alert(tipe);
        alert.setTitle("GlowStock");
        alert.setHeaderText(header);
        alert.setContentText(pesan);
        Window owner = root.getScene() != null ? root.getScene().getWindow() : null;
        if (owner != null) {
            alert.initOwner(owner);
        }
        if (root.getScene() != null) {
            alert.getDialogPane().getStylesheets().addAll(root.getScene().getStylesheets());
        }
        return alert;
    }

    private void tampilkanAlert(Alert.AlertType tipe, String header, String pesan) {
        buatAlert(tipe, header, pesan).showAndWait();
    }
}
