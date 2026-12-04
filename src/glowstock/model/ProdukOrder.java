package glowstock.model;

import glowstock.exception.InvalidOrderException;
import java.util.Locale;

// Abstraksi (Abstract Class) & Enkapsulasi: kerangka dasar seluruh jenis order produk supplier
public abstract class ProdukOrder implements CsvConvertible {

    // Java Variables (Konstanta): batas validasi standar untuk data order
    public static final int MIN_PANJANG_SKU = 3;
    public static final double MIN_HARGA_SATUAN = 0.0;
    public static final int MIN_JUMLAH_ORDER = 1;
    public static final double MIN_DISKON_PERSEN = 0.0;
    public static final double MAX_DISKON_PERSEN = 100.0;

    // Enkapsulasi: seluruh atribut dibuat private dan diakses melalui getter/setter tervalidasi
    private String sku;
    private String namaProduk;
    private String supplier;
    private KategoriProduk kategori;
    private double hargaSatuan;
    private int jumlah;

    // Constructor: memvalidasi seluruh input sebelum membentuk objek order
    public ProdukOrder(
            String sku,
            String namaProduk,
            String supplier,
            KategoriProduk kategori,
            double hargaSatuan,
            int jumlah) throws InvalidOrderException {
        this.sku = validasiSku(sku);
        this.namaProduk = validasiTeks(namaProduk, "Nama produk");
        this.supplier = validasiTeks(supplier, "Nama supplier");
        this.kategori = validasiKategori(kategori);
        this.hargaSatuan = validasiHargaSatuan(hargaSatuan);
        this.jumlah = validasiJumlah(jumlah);
    }

    // Operasi String & Validasi: membersihkan spasi, mengubah ke huruf kapital, dan memeriksa format SKU
    private static String validasiSku(String sku) throws InvalidOrderException {
        if (sku == null) {
            throw new InvalidOrderException("SKU produk tidak boleh kosong.");
        }
        String skuBersih = sku.trim().toUpperCase();
        if (skuBersih.isEmpty()) {
            throw new InvalidOrderException("SKU produk tidak boleh kosong.");
        }
        if (skuBersih.length() < MIN_PANJANG_SKU) {
            throw new InvalidOrderException(
                    "SKU produk minimal harus terdiri dari " + MIN_PANJANG_SKU + " karakter.");
        }
        if (skuBersih.contains(",") || skuBersih.contains("\n") || skuBersih.contains("\r")) {
            throw new InvalidOrderException(
                    "SKU produk tidak boleh mengandung tanda koma (,) atau baris baru.");
        }
        return skuBersih;
    }

    // Operasi String & Validasi: membersihkan spasi serta mencegah karakter pemisah/baris baru CSV
    private static String validasiTeks(String nilai, String namaField) throws InvalidOrderException {
        if (nilai == null) {
            throw new InvalidOrderException(namaField + " tidak boleh kosong.");
        }
        String nilaiBersih = nilai.trim();
        if (nilaiBersih.isEmpty()) {
            throw new InvalidOrderException(namaField + " tidak boleh kosong.");
        }
        if (nilaiBersih.contains(",") || nilaiBersih.contains("\n") || nilaiBersih.contains("\r")) {
            throw new InvalidOrderException(
                    namaField + " tidak boleh mengandung tanda koma (,) atau baris baru.");
        }
        return nilaiBersih;
    }

    private static KategoriProduk validasiKategori(KategoriProduk kategori)
            throws InvalidOrderException {
        if (kategori == null) {
            throw new InvalidOrderException("Kategori produk harus dipilih.");
        }
        return kategori;
    }

    private static double validasiHargaSatuan(double hargaSatuan) throws InvalidOrderException {
        if (Double.isNaN(hargaSatuan)
                || Double.isInfinite(hargaSatuan)
                || hargaSatuan <= MIN_HARGA_SATUAN) {
            throw new InvalidOrderException("Harga satuan harus lebih besar dari 0.");
        }
        return hargaSatuan;
    }

    private static int validasiJumlah(int jumlah) throws InvalidOrderException {
        if (jumlah < MIN_JUMLAH_ORDER) {
            throw new InvalidOrderException(
                    "Jumlah order minimal harus " + MIN_JUMLAH_ORDER + " unit.");
        }
        return jumlah;
    }

    // Enkapsulasi: getter berstandar JavaBean agar kompatibel dengan PropertyValueFactory JavaFX
    public String getSku() {
        return sku;
    }

    public void setSku(String sku) throws InvalidOrderException {
        this.sku = validasiSku(sku);
    }

    public String getNamaProduk() {
        return namaProduk;
    }

    public void setNamaProduk(String namaProduk) throws InvalidOrderException {
        this.namaProduk = validasiTeks(namaProduk, "Nama produk");
    }

    public String getSupplier() {
        return supplier;
    }

    public void setSupplier(String supplier) throws InvalidOrderException {
        this.supplier = validasiTeks(supplier, "Nama supplier");
    }

    public KategoriProduk getKategori() {
        return kategori;
    }

    public void setKategori(KategoriProduk kategori) throws InvalidOrderException {
        this.kategori = validasiKategori(kategori);
    }

    public double getHargaSatuan() {
        return hargaSatuan;
    }

    public void setHargaSatuan(double hargaSatuan) throws InvalidOrderException {
        this.hargaSatuan = validasiHargaSatuan(hargaSatuan);
    }

    public int getJumlah() {
        return jumlah;
    }

    public void setJumlah(int jumlah) throws InvalidOrderException {
        this.jumlah = validasiJumlah(jumlah);
    }

    // Getter JavaBean untuk kolom subtotal di JavaFX TableView
    public double getSubtotal() {
        return hitungSubtotal();
    }

    // Abstraksi & Polimorfisme Dinamis: method abstrak wajib diimplementasikan oleh setiap subclass
    public abstract double hitungSubtotal();

    public abstract String getTipeOrder();

    public abstract String getKeterangan();

    // Polimorfisme Statis (Overloading) & Assertions: menghitung subtotal dengan diskon tambahan 0-100%
    public double hitungSubtotal(double diskonTambahanPersen) {
        if (Double.isNaN(diskonTambahanPersen)
                || diskonTambahanPersen < MIN_DISKON_PERSEN
                || diskonTambahanPersen > MAX_DISKON_PERSEN) {
            throw new IllegalArgumentException(
                    "Diskon tambahan harus berada di antara 0% hingga 100%.");
        }
        double subtotal = hitungSubtotal() * (1.0 - (diskonTambahanPersen / 100.0));
        // Assertions: memastikan hasil perhitungan subtotal akhir tidak pernah bernilai negatif
        assert subtotal >= 0 : "Subtotal setelah diskon tambahan tidak boleh negatif";
        return subtotal;
    }

    // Polimorfisme Overriding: implementasi kontrak CsvConvertible dengan Locale.US agar desimal memakai titik
    @Override
    public String toCsvRow() {
        return String.format(
                Locale.US,
                "%s,%s,%s,%s,%s,%.2f,%d,%.2f,%s",
                getTipeOrder(),
                sku,
                namaProduk,
                supplier,
                kategori.getLabel(),
                hargaSatuan,
                jumlah,
                getSubtotal(),
                getKeterangan());
    }
}
