package glowstock.model;

import java.util.Locale;

// Enkapsulasi: merepresentasikan satu baris item katalog supplier secara immutable
public class KatalogItem {

    private static final Locale LOCALE_ID = Locale.of("id", "ID");

    // Enkapsulasi: seluruh atribut bersifat private final
    private final String sku;
    private final String namaProduk;
    private final String supplier;
    private final KategoriProduk kategori;
    private final double hargaSatuan;

    public KatalogItem(
            String sku,
            String namaProduk,
            String supplier,
            KategoriProduk kategori,
            double hargaSatuan) {
        this.sku = validasiTeks(sku, "SKU katalog").toUpperCase();
        this.namaProduk = validasiTeks(namaProduk, "Nama produk katalog");
        this.supplier = validasiTeks(supplier, "Nama supplier katalog");
        if (kategori == null) {
            throw new IllegalArgumentException("Kategori produk katalog tidak boleh null.");
        }
        if (Double.isNaN(hargaSatuan) || Double.isInfinite(hargaSatuan) || hargaSatuan <= 0) {
            throw new IllegalArgumentException("Harga satuan katalog harus lebih besar dari 0.");
        }
        this.kategori = kategori;
        this.hargaSatuan = hargaSatuan;
    }

    // String Operation: membersihkan spasi tepi dan memastikan nilai tidak kosong
    private static String validasiTeks(String nilai, String namaField) {
        if (nilai == null || nilai.trim().isEmpty()) {
            throw new IllegalArgumentException(namaField + " tidak boleh kosong.");
        }
        return nilai.trim();
    }

    public String getSku() {
        return sku;
    }

    public String getNamaProduk() {
        return namaProduk;
    }

    public String getSupplier() {
        return supplier;
    }

    public KategoriProduk getKategori() {
        return kategori;
    }

    public double getHargaSatuan() {
        return hargaSatuan;
    }

    // Polimorfisme Overriding & String Operation: format tampilan item katalog untuk ComboBox
    @Override
    public String toString() {
        return String.format(
                LOCALE_ID,
                "[%s] %s — %s (Rp %,.0f)",
                sku,
                namaProduk,
                supplier,
                hargaSatuan);
    }
}
