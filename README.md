# GlowStock — Skincare Supplier Restock Manager

**GlowStock** adalah aplikasi desktop berbasis **Java 21** dan **JavaFX** yang dirancang untuk mempermudah admin toko *skincare* dan *personal care* dalam mengelola daftar pemesanan dan *restock* barang per supplier (operasi CRUD, tampilan tabel interaktif, filter supplier, penyimpanan ke CSV, dan generator format teks pesanan WhatsApp) sebagai pengganti pencatatan manual yang rawan salah hitung di chat WhatsApp.

---

## Identitas Mahasiswa

- **Nama:** Tiara Faza Aftanisa
- **NIM:** L0125116
- **Kelas:** C

---

## Fitur Utama Program

1. **Manajemen Pesanan CRUD Interaktif (`TableView`)**
   - Menambah (`Tambah Pesanan`), mengubah (`Ubah`), menghapus (`Hapus` dengan konfirmasi), dan mereset form input pesanan secara langsung.
   - Mendukung fitur **Pilih Cepat dari Katalog** (`ComboBox`) yang otomatis mengisi SKU, Nama Produk, Supplier, Kategori, dan Harga Satuan, sekaligus tetap fleksibel untuk input manual.
   - Mengklik baris pada tabel langsung memuat data order ke form sebelah kiri untuk memudahkan proses pembaruan atau penghapusan.
2. **Integrasi Katalog & Persistensi File CSV**
   - Memuat otomatis **60 produk katalog** dari 6 supplier berbeda (`Skincare`, `Bodycare`, `Beauty Tools`) pada `data/katalog_supplier.csv`.
   - Menyimpan dan memuat ulang daftar pesanan ke/dari `data/pesanan_restock.csv` di latar belakang (*background thread*) agar antarmuka tetap responsif.
3. **Pencarian Real-Time, Filter Supplier & Bento Summary Cards**
   - Pencarian langsung (*live search*) berdasarkan SKU, nama produk, atau supplier, serta filter dropdown per supplier.
   - Kartu ringkasan otomatis menampilkan jumlah item pesanan, total estimasi biaya sesuai filter aktif, serta jumlah katalog & supplier terdaftar.
4. **Perhitungan Otomatis Order Reguler & Bundling**
   - Order **Reguler** menghitung subtotal standar (`harga satuan × jumlah`).
   - Order **Bundling** mewajibkan minimal **6 unit**, otomatis memberikan **diskon 10%**, dan otomatis mengaktifkan keterangan **Bonus Tester** apabila jumlah pembelian **≥ 12 unit**.
5. **Generator Format Teks WhatsApp**
   - Menyusun rekap pesanan yang rapi per supplier lengkap dengan SKU, nama produk, kuantitas, tipe order, harga satuan, subtotal, keterangan/bonus, total per supplier, dan *grand total* — siap disalin ke *clipboard* dengan satu klik.

---

## Penerapan Materi Praktikum PBO

| No | Materi Praktikum | Penerapan di Kode Sumber | File / Class Terkait |
|---:|---|---|---|
| 1 | **OOP Introduction** | Pemisahan tanggung jawab berbasis objek ke dalam paket `model`, `exception`, `service`, dan `ui` | Seluruh paket di `src/glowstock/` |
| 2 | **Class & Object** | Pemodelan entitas katalog, order produk, pengelola pesanan, dan layanan CSV menjadi kelas dan instansiasi objek | `ProdukOrder`, `OrderReguler`, `OrderBundling`, `KatalogItem`, `OrderManager`, `CsvService` |
| 3 | **Java Variables** | Penggunaan konstanta `public static final` untuk aturan domain (batas SKU, minimal harga/qty, minimal bundling 6 unit, diskon 10%, bonus tester 12 unit) dan tipe data primitif/referensi | `ProdukOrder`, `OrderBundling`, `OrderManager`, `CsvService` |
| 4 | **Encapsulation** | Seluruh atribut bertipe `private` / `private final` dengan validasi di constructor & setter serta getter berstandar JavaBean | `ProdukOrder`, `OrderBundling`, `KatalogItem`, `KategoriProduk`, `OrderManager` |
| 5 | **Inheritance** | Pewarisan sifat & validasi dasar dari `ProdukOrder` ke `OrderReguler` dan `OrderBundling`, serta `InvalidOrderException` dari `Exception` | `OrderReguler`, `OrderBundling`, `InvalidOrderException` |
| 6 | **Polymorphism** | *Overriding* (`hitungSubtotal()`, `getTipeOrder()`, `getKeterangan()`, `toString()`, `toCsvRow()`), *overloading* (`hitungSubtotal(double diskonTambahanPersen)`), serta penyimpanan polimorfik dalam `List<ProdukOrder>` | `ProdukOrder`, `OrderReguler`, `OrderBundling`, `KategoriProduk`, `KatalogItem`, `OrderManager` |
| 7 | **Abstraction** | *Abstract class* `ProdukOrder` dengan method abstrak serta *interface* `CsvConvertible` dan `CrudRepository<T>` sebagai kontrak perilaku | `ProdukOrder`, `CsvConvertible`, `CrudRepository` |
| 8 | **Enum** | Tipe kategori produk yang *type-safe* (`SKINCARE`, `BODYCARE`, `BEAUTY_TOOLS`) lengkap dengan atribut `label` | `KategoriProduk` |
| 9 | **String Operation** | Normalisasi & validasi input (`.trim()`, `.toUpperCase()`, `.toLowerCase()`, `.contains(",")`), parsing CSV `.split(",")`, pencarian keyword, serta `StringBuilder` dan `String.format` untuk format Rupiah & teks WhatsApp | `ProdukOrder`, `KatalogItem`, `OrderManager`, `CsvService`, `MainView` |
| 10 | **Generics & Collections** | Kontrak generik `CrudRepository<T>`, `List`/`ArrayList` untuk daftar pesanan, `TreeSet` untuk daftar supplier unik terurut abjad, `LinkedHashMap` untuk pengelompokan per supplier, serta `ObservableList` JavaFX | `CrudRepository`, `OrderManager`, `CsvService`, `MainView` |
| 11 | **Exceptions & Assertions** | *Checked custom exception* `InvalidOrderException`, `assert subtotal >= 0` pada kalkulasi subtotal, serta `try-catch` di GUI (`Alert`) dan parser CSV (`NumberFormatException`, `InvalidOrderException`) | `InvalidOrderException`, `ProdukOrder`, `OrderReguler`, `OrderBundling`, `CsvService`, `MainView` |
| 12 | **Java I/O** | Pembacaan & penulisan file CSV menggunakan `BufferedReader`/`FileReader` dan `BufferedWriter`/`FileWriter` dengan `try-with-resources` serta pembuatan direktori otomatis (`mkdirs()`) | `CsvService` |
| 13 | **JavaFX GUI** | Antarmuka murni Java (*tanpa FXML*) menggunakan `BorderPane`, `GridPane`, `ScrollPane`, `TableView` dengan `SimpleStringProperty` & custom `TableCell` pill badge, `SVGPath`, `Alert`, `Clipboard`, serta styling eksternal `style.css` | `Main`, `MainView`, `style.css` |
| 14 | **Multithreading** | Eksekusi proses baca katalog, muat CSV, dan simpan CSV menggunakan `javafx.concurrent.Task` pada *daemon* `Thread` terpisah lengkap dengan `ProgressIndicator` serta callback `setOnSucceeded` dan `setOnFailed` | `MainView` |

---

## Struktur Direktori Proyek

```text
GlowStock-JavaFX/
├── .gitignore
├── README.md
├── data/
│   └── katalog_supplier.csv
├── screenshots/
│   ├── dashboard-order.png
│   ├── format-whatsapp.png
│   └── validasi-input.png
└── src/
    └── glowstock/
        ├── Main.java
        ├── exception/
        │   └── InvalidOrderException.java
        ├── model/
        │   ├── CsvConvertible.java
        │   ├── KatalogItem.java
        │   ├── KategoriProduk.java
        │   ├── OrderBundling.java
        │   ├── OrderReguler.java
        │   └── ProdukOrder.java
        ├── service/
        │   ├── CrudRepository.java
        │   ├── CsvService.java
        │   └── OrderManager.java
        └── ui/
            ├── MainView.java
            └── style.css
```

---

## Cara Menjalankan Program

### Prasyarat
- **JDK 21** (`java` dan `javac` versi 21)
- **JavaFX SDK 21** (dapat diunduh dari situs resmi Gluon OpenJFX)

> **Catatan:** Jalankan perintah dari **root direktori proyek** (`GlowStock-JavaFX/`) agar aplikasi dapat membaca dataset pada path relatif `data/katalog_supplier.csv`.

### 1. Linux / macOS

```bash
# Kompilasi seluruh source code dan salin stylesheet ke folder bin/
javac --module-path /path/to/javafx-sdk-21/lib --add-modules javafx.controls -d bin $(find src -name "*.java")
cp src/glowstock/ui/style.css bin/glowstock/ui/

# Jalankan aplikasi (sertakan -ea untuk mengaktifkan Java Assertions)
java -ea --module-path /path/to/javafx-sdk-21/lib --add-modules javafx.controls -cp bin glowstock.Main
```

### 2. Windows (PowerShell)

```powershell
# Kompilasi seluruh source code
javac --module-path "C:\javafx-sdk-21\lib" --add-modules javafx.controls -d bin (Get-ChildItem -Recurse src -Filter *.java).FullName
Copy-Item src\glowstock\ui\style.css bin\glowstock\ui\

# Jalankan aplikasi
java -ea --module-path "C:\javafx-sdk-21\lib" --add-modules javafx.controls -cp bin glowstock.Main
```

---

## Tampilan Antarmuka (Screenshots)

### 1. Dashboard Utama & Manajemen Pesanan
![Dashboard Utama GlowStock](screenshots/dashboard-order.png)

### 2. Dialog Generator Format Pesanan WhatsApp
![Generator Format Pesanan WhatsApp](screenshots/format-whatsapp.png)

### 3. Validasi Input & Custom Exception (`InvalidOrderException`)
![Validasi Input Order](screenshots/validasi-input.png)
