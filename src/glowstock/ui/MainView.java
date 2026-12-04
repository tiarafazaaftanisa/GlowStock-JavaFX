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
import java.util.function.Consumer;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

// JavaFX GUI: tampilan utama GlowStock dibangun murni dengan kode Java (tanpa FXML)
public class MainView {

    public static final String PATH_KATALOG = "data/katalog_supplier.csv";
    public static final String PATH_PESANAN = "data/pesanan_restock.csv";
    private static final Locale LOCALE_ID = Locale.of("id", "ID");

    // Lapisan service (logika bisnis & File I/O dari Tahap 2)
    private final OrderManager orderManager = new OrderManager();
    private final CsvService csvService = new CsvService();

    // Collections ObservableList: sumber data reaktif untuk TableView & ComboBox
    private final ObservableList<ProdukOrder> dataTabel = FXCollections.observableArrayList();
    private final ObservableList<KatalogItem> dataKatalog = FXCollections.observableArrayList();
    private final ObservableList<String> dataFilterSupplier = FXCollections.observableArrayList();

    private final Stage stage;
    private final BorderPane root = new BorderPane();

    // Komponen header
    private final Label lblJumlahItem = new Label("0 item");
    private final Label lblTotalEstimasi = new Label("Rp 0");

    // Komponen form
    private final ComboBox<KatalogItem> cbKatalog = new ComboBox<>(dataKatalog);
    private final TextField txtSku = new TextField();
    private final TextField txtNama = new TextField();
    private final TextField txtSupplier = new TextField();
    private final ComboBox<KategoriProduk> cbKategori = new ComboBox<>();
    private final TextField txtHarga = new TextField();
    private final TextField txtJumlah = new TextField();
    private final ToggleGroup tgTipe = new ToggleGroup();
    private final RadioButton rbReguler = new RadioButton("🍓 Reguler");
    private final RadioButton rbBundling = new RadioButton("🍌 Bundling (Min. 6, Diskon 10%)");

    // Komponen tabel & filter
    private final TextField txtCari = new TextField();
    private final ComboBox<String> cbFilterSupplier = new ComboBox<>(dataFilterSupplier);
    private final TableView<ProdukOrder> tabel = new TableView<>(dataTabel);

    // Komponen status bar
    private final Label lblStatus = new Label("Siap ✨");
    private final ProgressIndicator progressIndicator = new ProgressIndicator();
    private int jumlahTaskAktif = 0;

    public MainView(Stage stage) {
        this.stage = stage;
        root.getStyleClass().add("main-container");
        root.setTop(buatHeader());
        root.setLeft(buatPanelForm());
        root.setCenter(buatPanelTabel());
        root.setBottom(buatStatusBar());

        refreshFilterSupplier();
        refreshTabel();
        muatDataAwal();
    }

    public BorderPane getRoot() {
        return root;
    }

    // ===================================================================
    // JavaFX GUI: HEADER BANNER
    // ===================================================================
    private HBox buatHeader() {
        Label judul = new Label("🎀 GlowStock — Supplier Restock Manager");
        judul.getStyleClass().add("header-title");
        Label subjudul =
                new Label("🍓 Kelola pesanan restock skincare, bodycare & beauty tools dengan manis dan rapi 🍌");
        subjudul.getStyleClass().add("header-subtitle");
        VBox boxJudul = new VBox(4, judul, subjudul);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Summary badge yang diperbarui real-time
        Label capItem = new Label("🛍️ Item Pesanan");
        capItem.getStyleClass().add("badge-caption");
        lblJumlahItem.getStyleClass().add("badge-value");
        VBox boxItem = new VBox(2, capItem, lblJumlahItem);

        Region garis = new Region();
        garis.getStyleClass().add("badge-separator");

        Label capTotal = new Label("✨ Total Estimasi Biaya");
        capTotal.getStyleClass().add("badge-caption");
        lblTotalEstimasi.getStyleClass().add("badge-total");
        VBox boxTotal = new VBox(2, capTotal, lblTotalEstimasi);

        HBox badge = new HBox(16, boxItem, garis, boxTotal);
        badge.setAlignment(Pos.CENTER_LEFT);
        badge.getStyleClass().add("summary-badge");

        HBox header = new HBox(20, boxJudul, spacer, badge);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("header-banner");
        return header;
    }

    // ===================================================================
    // JavaFX GUI: PANEL FORM ORDER (KIRI)
    // ===================================================================
    private ScrollPane buatPanelForm() {
        Label judul = new Label("🍓 Form Order Restock");
        judul.getStyleClass().add("card-title");
        Label subjudul = new Label("Pilih dari katalog atau isi manual ya ✨");
        subjudul.getStyleClass().add("card-subtitle");

        // Pilih cepat dari katalog
        Label lblKatalog = new Label("🍌 Pilih Cepat dari Katalog");
        lblKatalog.getStyleClass().add("section-label");
        cbKatalog.setPromptText("Memuat katalog...");
        cbKatalog.setMaxWidth(Double.MAX_VALUE);
        cbKatalog.setVisibleRowCount(12);
        cbKatalog.valueProperty().addListener((obs, lama, baru) -> {
            if (baru != null) {
                isiFormDariKatalog(baru);
            }
        });
        VBox boxKatalog = new VBox(6, lblKatalog, cbKatalog);
        boxKatalog.getStyleClass().add("quick-pick-box");

        // Input fields
        txtSku.setPromptText("contoh: SKN-001");
        txtNama.setPromptText("contoh: Facial Wash Gentle 100ml");
        txtSupplier.setPromptText("contoh: PT Glow Nusantara");
        cbKategori.getItems().setAll(KategoriProduk.values());
        cbKategori.setPromptText("Pilih kategori");
        cbKategori.setMaxWidth(Double.MAX_VALUE);
        txtHarga.setPromptText("contoh: 45000");
        txtJumlah.setPromptText("contoh: 6");

        rbReguler.setToggleGroup(tgTipe);
        rbBundling.setToggleGroup(tgTipe);
        rbReguler.setSelected(true);
        VBox boxTipe = new VBox(8, rbReguler, rbBundling);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        int baris = 0;
        baris = tambahBarisForm(grid, baris, "SKU", txtSku);
        baris = tambahBarisForm(grid, baris, "Nama Produk", txtNama);
        baris = tambahBarisForm(grid, baris, "Supplier", txtSupplier);
        baris = tambahBarisForm(grid, baris, "Kategori", cbKategori);
        baris = tambahBarisForm(grid, baris, "Harga Satuan (Rp)", txtHarga);
        baris = tambahBarisForm(grid, baris, "Jumlah (Qty)", txtJumlah);
        tambahBarisForm(grid, baris, "Tipe Order", boxTipe);

        // Tombol CRUD
        Button btnTambah = buatTombol("➕ Tambah", "btn-primary");
        Button btnUbah = buatTombol("✏️ Ubah", "btn-secondary");
        Button btnHapus = buatTombol("🗑️ Hapus", "btn-danger");
        Button btnReset = buatTombol("🔄 Reset Form", "btn-ghost");
        btnTambah.setOnAction(e -> aksiTambah());
        btnUbah.setOnAction(e -> aksiUbah());
        btnHapus.setOnAction(e -> aksiHapus());
        btnReset.setOnAction(e -> resetForm());

        GridPane gridTombol = new GridPane();
        gridTombol.setHgap(10);
        gridTombol.setVgap(10);
        gridTombol.add(btnTambah, 0, 0);
        gridTombol.add(btnUbah, 1, 0);
        gridTombol.add(btnHapus, 0, 1);
        gridTombol.add(btnReset, 1, 1);
        for (Button b : List.of(btnTambah, btnUbah, btnHapus, btnReset)) {
            b.setMaxWidth(Double.MAX_VALUE);
            GridPane.setHgrow(b, Priority.ALWAYS);
        }

        VBox card =
                new VBox(
                        12,
                        new VBox(2, judul, subjudul),
                        boxKatalog,
                        new Separator(),
                        grid,
                        new Separator(),
                        gridTombol);
        card.getStyleClass().add("card");

        VBox wrapper = new VBox(card);
        wrapper.setPadding(new Insets(16, 8, 16, 18));

        ScrollPane scroll = new ScrollPane(wrapper);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setPrefWidth(360);
        scroll.setMinWidth(320);
        scroll.getStyleClass().add("form-scroll");
        return scroll;
    }

    private int tambahBarisForm(GridPane grid, int baris, String label, javafx.scene.Node input) {
        Label lbl = new Label(label);
        lbl.getStyleClass().add("field-label");
        if (input instanceof Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
        }
        grid.add(lbl, 0, baris);
        grid.add(input, 0, baris + 1);
        GridPane.setHgrow(input, Priority.ALWAYS);
        return baris + 2;
    }

    private Button buatTombol(String teks, String styleClass) {
        Button b = new Button(teks);
        b.getStyleClass().add(styleClass);
        return b;
    }

    // ===================================================================
    // JavaFX GUI: PANEL TABEL & FILTER (TENGAH)
    // ===================================================================
    private VBox buatPanelTabel() {
        Label judul = new Label("🧺 Daftar Pesanan Restock");
        judul.getStyleClass().add("card-title");

        // Toolbar atas: live search + filter supplier
        txtCari.setPromptText("🔍 Cari produk / SKU / supplier...");
        txtCari.getStyleClass().add("search-field");
        txtCari.textProperty().addListener((obs, lama, baru) -> refreshTabel());
        HBox.setHgrow(txtCari, Priority.ALWAYS);

        cbFilterSupplier.setPrefWidth(240);
        cbFilterSupplier.valueProperty().addListener((obs, lama, baru) -> refreshTabel());

        Label lblFilter = new Label("Filter Supplier:");
        lblFilter.getStyleClass().add("field-label");
        HBox toolbarAtas = new HBox(10, txtCari, lblFilter, cbFilterSupplier);
        toolbarAtas.setAlignment(Pos.CENTER_LEFT);

        konfigurasiTabel();
        VBox.setVgrow(tabel, Priority.ALWAYS);

        // Toolbar aksi bawah
        Button btnSimpan = buatTombol("💾 Simpan ke CSV", "btn-primary");
        Button btnMuat = buatTombol("📂 Muat Ulang CSV", "btn-secondary");
        Button btnWa = buatTombol("✨ Generate Teks WA", "btn-wa");
        btnSimpan.setOnAction(e -> aksiSimpanCsv());
        btnMuat.setOnAction(e -> aksiMuatPesanan(true));
        btnWa.setOnAction(e -> tampilkanDialogWhatsApp());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label hint = new Label("Klik baris tabel untuk mengedit 🎀");
        hint.getStyleClass().add("status-hint");
        for (Button b : List.of(btnSimpan, btnMuat, btnWa)) {
            b.setMinWidth(Region.USE_PREF_SIZE);
        }
        hint.setMinWidth(0);
        HBox toolbarBawah = new HBox(10, hint, spacer, btnSimpan, btnMuat, btnWa);
        toolbarBawah.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(12, judul, toolbarAtas, tabel, toolbarBawah);
        card.getStyleClass().add("card");
        VBox.setVgrow(card, Priority.ALWAYS);

        VBox wrapper = new VBox(card);
        wrapper.setPadding(new Insets(16, 18, 16, 8));
        return wrapper;
    }

    // JavaFX GUI: kolom TableView memakai lambda SimpleStringProperty (tanpa PropertyValueFactory)
    private void konfigurasiTabel() {
        TableColumn<ProdukOrder, String> colSku = buatKolom("SKU", 85);
        colSku.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSku()));

        TableColumn<ProdukOrder, String> colNama = buatKolom("Nama Produk", 250);
        colNama.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNamaProduk()));

        TableColumn<ProdukOrder, String> colSupplier = buatKolom("Supplier", 190);
        colSupplier.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSupplier()));

        TableColumn<ProdukOrder, String> colKategori = buatKolom("Kategori", 105);
        colKategori.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().getKategori().getLabel()));

        TableColumn<ProdukOrder, String> colTipe = buatKolom("Tipe", 85);
        colTipe.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTipeOrder()));

        TableColumn<ProdukOrder, String> colHarga = buatKolom("Harga", 100);
        colHarga.setCellValueFactory(
                c -> new SimpleStringProperty(formatRupiah(c.getValue().getHargaSatuan())));
        colHarga.setStyle("-fx-alignment: CENTER-RIGHT;");

        TableColumn<ProdukOrder, String> colQty = buatKolom("Qty", 55);
        colQty.setCellValueFactory(
                c -> new SimpleStringProperty(String.valueOf(c.getValue().getJumlah())));
        colQty.setStyle("-fx-alignment: CENTER;");

        TableColumn<ProdukOrder, String> colSubtotal = buatKolom("Subtotal", 115);
        colSubtotal.setCellValueFactory(
                c -> new SimpleStringProperty(formatRupiah(c.getValue().getSubtotal())));
        colSubtotal.setStyle("-fx-alignment: CENTER-RIGHT;");

        TableColumn<ProdukOrder, String> colKet = buatKolom("Keterangan", 190);
        colKet.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getKeterangan()));

        tabel.getColumns().setAll(
                List.of(colSku, colNama, colSupplier, colKategori, colTipe, colHarga, colQty,
                        colSubtotal, colKet));
        // Kolom memakai lebar ideal; scrollbar horizontal muncul otomatis di jendela sempit agar teks tidak terpotong
        tabel.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        tabel.setPlaceholder(new Label("🎀 Belum ada pesanan. Yuk tambahkan dari form di kiri!"));

        // Klik baris -> isi kembali form untuk Update/Delete
        tabel.getSelectionModel().selectedItemProperty().addListener((obs, lama, baru) -> {
            if (baru != null) {
                isiFormDariOrder(baru);
            }
        });
    }

    private TableColumn<ProdukOrder, String> buatKolom(String judul, double lebar) {
        TableColumn<ProdukOrder, String> kolom = new TableColumn<>(judul);
        kolom.setPrefWidth(lebar);
        kolom.setMinWidth(Math.round(lebar * 0.8));
        return kolom;
    }

    // ===================================================================
    // JavaFX GUI: STATUS BAR (BAWAH)
    // ===================================================================
    private HBox buatStatusBar() {
        lblStatus.getStyleClass().add("status-label");
        progressIndicator.setPrefSize(18, 18);
        progressIndicator.setMaxSize(18, 18);
        progressIndicator.setVisible(false);
        progressIndicator.setManaged(false);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label credit = new Label("🍓 Strawberry Banana Coquette Edition 🍌");
        credit.getStyleClass().add("status-hint");

        HBox bar = new HBox(10, progressIndicator, lblStatus, spacer, credit);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("status-bar");
        return bar;
    }

    // ===================================================================
    // Multithreading: helper menjalankan Task di background thread (daemon)
    // ===================================================================
    private <T> void jalankanTask(
            Task<T> task, String pesanMulai, Consumer<T> onSukses, String judulGagal) {
        mulaiProses(pesanMulai);

        // Dipanggil di JavaFX Application Thread setelah Task selesai
        task.setOnSucceeded(e -> {
            selesaiProses();
            onSukses.accept(task.getValue());
        });

        // Exception Handling: error IOException dari background thread ditangani di sini
        task.setOnFailed(e -> {
            selesaiProses();
            Throwable err = task.getException();
            String pesan = err != null && err.getMessage() != null ? err.getMessage() : "Kesalahan tidak diketahui.";
            lblStatus.setText("⚠️ " + judulGagal);
            tampilkanAlert(Alert.AlertType.ERROR, judulGagal, pesan);
        });

        Thread thread = new Thread(task, "GlowStock-Worker");
        thread.setDaemon(true);
        thread.start();
    }

    private void mulaiProses(String pesan) {
        jumlahTaskAktif++;
        lblStatus.setText(pesan);
        progressIndicator.setVisible(true);
        progressIndicator.setManaged(true);
    }

    private void selesaiProses() {
        jumlahTaskAktif = Math.max(0, jumlahTaskAktif - 1);
        if (jumlahTaskAktif == 0) {
            progressIndicator.setVisible(false);
            progressIndicator.setManaged(false);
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
                "Memuat katalog supplier...",
                hasil -> {
                    dataKatalog.setAll(hasil);
                    cbKatalog.setPromptText("Pilih produk katalog (" + hasil.size() + " item)");
                    lblStatus.setText("✨ " + hasil.size() + " produk katalog dimuat");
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
                "Memuat pesanan dari CSV...",
                hasil -> {
                    orderManager.setDaftarPesanan(hasil);
                    refreshFilterSupplier();
                    refreshTabel();
                    lblStatus.setText("📂 " + hasil.size() + " pesanan dimuat dari " + PATH_PESANAN);
                    if (tampilkanInfo) {
                        tampilkanAlert(
                                Alert.AlertType.INFORMATION,
                                "Muat Ulang Berhasil",
                                hasil.size() + " pesanan berhasil dimuat dari " + PATH_PESANAN + " 🍓");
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
                "Menyimpan ke CSV...",
                jumlah -> {
                    lblStatus.setText("💾 " + jumlah + " pesanan tersimpan ke " + PATH_PESANAN);
                    tampilkanAlert(
                            Alert.AlertType.INFORMATION,
                            "Simpan Berhasil",
                            jumlah + " pesanan berhasil disimpan ke " + PATH_PESANAN + " 🎀");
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
        // String Operation: buang prefix "Rp", spasi, dan titik pemisah ribuan
        double harga = Double.parseDouble(
                teksHarga.replaceAll("(?i)rp", "").replace(" ", "").replace(".", "").replace(',', '.'));
        int jumlah = Integer.parseInt(teksJumlah);

        String sku = txtSku.getText();
        String nama = txtNama.getText();
        String supplier = txtSupplier.getText();
        KategoriProduk kategori = cbKategori.getValue();

        // Polimorfisme: objek dibuat sesuai tipe order yang dipilih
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
            lblStatus.setText("➕ " + order.getNamaProduk() + " ditambahkan ke daftar pesanan");
            resetForm();
        } catch (InvalidOrderException e) {
            // Exception Handling: validasi model (custom checked exception)
            tampilkanAlert(Alert.AlertType.WARNING, "Data Order Belum Valid 🍓", e.getMessage());
        } catch (NumberFormatException e) {
            // Exception Handling: input angka tidak valid
            tampilkanAlert(
                    Alert.AlertType.WARNING,
                    "Format Angka Tidak Valid 🍌",
                    "Harga Satuan dan Jumlah harus berupa angka yang valid.\n"
                            + "Contoh harga: 45000 dan jumlah: 6.");
        }
    }

    private void aksiUbah() {
        ProdukOrder terpilih = tabel.getSelectionModel().getSelectedItem();
        if (terpilih == null) {
            tampilkanAlert(
                    Alert.AlertType.INFORMATION,
                    "Pilih Data Dulu",
                    "Klik salah satu baris di tabel yang ingin diubah ya 🎀");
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
            lblStatus.setText("✏️ Pesanan " + orderBaru.getSku() + " berhasil diubah");
        } catch (InvalidOrderException e) {
            tampilkanAlert(Alert.AlertType.WARNING, "Data Order Belum Valid 🍓", e.getMessage());
        } catch (NumberFormatException e) {
            tampilkanAlert(
                    Alert.AlertType.WARNING,
                    "Format Angka Tidak Valid 🍌",
                    "Harga Satuan dan Jumlah harus berupa angka yang valid.\n"
                            + "Contoh harga: 45000 dan jumlah: 6.");
        }
    }

    private void aksiHapus() {
        ProdukOrder terpilih = tabel.getSelectionModel().getSelectedItem();
        if (terpilih == null) {
            tampilkanAlert(
                    Alert.AlertType.INFORMATION,
                    "Pilih Data Dulu",
                    "Klik salah satu baris di tabel yang ingin dihapus ya 🎀");
            return;
        }
        // Konfirmasi sebelum menghapus data
        Alert konfirmasi = buatAlert(
                Alert.AlertType.CONFIRMATION,
                "Hapus Pesanan?",
                "Yakin ingin menghapus pesanan [" + terpilih.getSku() + "] "
                        + terpilih.getNamaProduk() + "?");
        konfirmasi.showAndWait().ifPresent(jawaban -> {
            if (jawaban == ButtonType.OK) {
                int index = orderManager.ambilSemua().indexOf(terpilih);
                if (index >= 0) {
                    orderManager.hapus(index);
                    refreshFilterSupplier();
                    refreshTabel();
                    resetForm();
                    lblStatus.setText("🗑️ Pesanan " + terpilih.getSku() + " dihapus");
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
    // Collections ObservableList: sinkronisasi tabel, filter & ringkasan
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

    private void perbaruiRingkasan() {
        List<ProdukOrder> semua = orderManager.ambilSemua();
        lblJumlahItem.setText(semua.size() + " item");
        lblTotalEstimasi.setText(formatRupiah(orderManager.hitungTotalEstimasi(semua)));
    }

    private String formatRupiah(double nilai) {
        return String.format(LOCALE_ID, "Rp %,.0f", nilai);
    }

    // ===================================================================
    // JavaFX GUI: Dialog Teks WhatsApp
    // ===================================================================
    private void tampilkanDialogWhatsApp() {
        String filter = cbFilterSupplier.getValue();
        String teks = orderManager.generateFormatWhatsApp(filter);

        Label judul = new Label("✨ Teks Pesanan WhatsApp");
        judul.getStyleClass().add("card-title");
        Label sub = new Label("Filter: " + (filter == null ? OrderManager.SEMUA_SUPPLIER : filter)
                + " — tinggal salin & tempel ke WhatsApp 🍓");
        sub.getStyleClass().add("card-subtitle");

        TextArea area = new TextArea(teks);
        area.setWrapText(true);
        area.setEditable(true);
        area.getStyleClass().add("wa-text-area");
        VBox.setVgrow(area, Priority.ALWAYS);

        Stage dialog = new Stage();
        Button btnSalin = buatTombol("📋 Salin ke Clipboard", "btn-primary");
        Button btnTutup = buatTombol("Tutup", "btn-secondary");
        btnSalin.setOnAction(e -> {
            ClipboardContent konten = new ClipboardContent();
            konten.putString(area.getText());
            Clipboard.getSystemClipboard().setContent(konten);
            btnSalin.setText("✅ Tersalin!");
            lblStatus.setText("📋 Teks WhatsApp disalin ke clipboard");
        });
        btnTutup.setOnAction(e -> dialog.close());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox barTombol = new HBox(10, spacer, btnSalin, btnTutup);

        VBox isi = new VBox(12, new VBox(2, judul, sub), area, barTombol);
        isi.getStyleClass().add("wa-window");

        Scene scene = new Scene(isi, 680, 560);
        if (root.getScene() != null) {
            scene.getStylesheets().addAll(root.getScene().getStylesheets());
        }
        dialog.setScene(scene);
        dialog.setTitle("🎀 GlowStock — Format Pesanan WhatsApp");
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.initOwner(stage);
        dialog.show();
    }

    // ===================================================================
    // Helper Alert bertema coquette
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
