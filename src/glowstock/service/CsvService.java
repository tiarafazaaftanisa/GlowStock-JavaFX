package glowstock.service;

import glowstock.exception.InvalidOrderException;
import glowstock.model.KatalogItem;
import glowstock.model.KategoriProduk;
import glowstock.model.OrderBundling;
import glowstock.model.OrderReguler;
import glowstock.model.ProdukOrder;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

// File I/O, String Operation & Exception Handling: layanan baca/tulis file CSV katalog dan pesanan
public class CsvService {

    // Header kolom yang persis cocok dengan urutan output ProdukOrder.toCsvRow()
    public static final String HEADER_PESANAN =
            "TipeOrder,SKU,NamaProduk,Supplier,Kategori,HargaSatuan,Jumlah,Subtotal,Keterangan";

    // Memetakan teks nama konstanta enum maupun label KategoriProduk secara case-insensitive
    private KategoriProduk parseKategori(String nilai) {
        if (nilai == null || nilai.trim().isEmpty()) {
            throw new IllegalArgumentException("Nilai kategori kosong.");
        }
        String teks = nilai.trim();
        for (KategoriProduk kategori : KategoriProduk.values()) {
            if (kategori.name().equalsIgnoreCase(teks)
                    || kategori.getLabel().equalsIgnoreCase(teks)) {
                return kategori;
            }
        }
        throw new IllegalArgumentException("Kategori tidak dikenali: " + teks);
    }

    // File I/O (BufferedReader + try-with-resources) & String Operation (.split() + .trim())
    public List<KatalogItem> muatKatalog(String filePath) throws IOException {
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new IOException("Path file katalog tidak boleh kosong.");
        }
        List<KatalogItem> daftarKatalog = new ArrayList<>();

        try (BufferedReader reader =
                new BufferedReader(new FileReader(filePath, StandardCharsets.UTF_8))) {
            // Lewati baris header pertama
            String header = reader.readLine();
            if (header == null) {
                return daftarKatalog;
            }

            String baris;
            int nomorBaris = 1;
            while ((baris = reader.readLine()) != null) {
                nomorBaris++;
                if (baris.trim().isEmpty()) {
                    continue;
                }
                String[] kolom = baris.split(",", -1);
                if (kolom.length < 5) {
                    System.err.println(
                            "Peringatan katalog baris "
                                    + nomorBaris
                                    + ": jumlah kolom kurang dari 5.");
                    continue;
                }

                // Exception Handling: abaikan baris yang format angkanya atau kategorinya tidak valid
                try {
                    String sku = kolom[0].trim();
                    String namaProduk = kolom[1].trim();
                    String supplier = kolom[2].trim();
                    KategoriProduk kategori = parseKategori(kolom[3].trim());
                    double hargaSatuan = Double.parseDouble(kolom[4].trim());

                    daftarKatalog.add(
                            new KatalogItem(sku, namaProduk, supplier, kategori, hargaSatuan));
                } catch (NumberFormatException e) {
                    System.err.println(
                            "Peringatan katalog baris "
                                    + nomorBaris
                                    + ": format harga tidak valid ("
                                    + e.getMessage()
                                    + ").");
                } catch (IllegalArgumentException e) {
                    System.err.println(
                            "Peringatan katalog baris "
                                    + nomorBaris
                                    + ": data tidak valid ("
                                    + e.getMessage()
                                    + ").");
                }
            }
        }

        return daftarKatalog;
    }

    // File I/O (BufferedWriter + FileWriter + try-with-resources): simpan daftar pesanan ke CSV
    public void simpanPesanan(List<ProdukOrder> daftarPesanan, String filePath) throws IOException {
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new IOException("Path file tujuan simpan tidak boleh kosong.");
        }
        File file = new File(filePath);
        File parentDir = file.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs();
        }

        try (BufferedWriter writer =
                new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
            writer.write(HEADER_PESANAN);
            writer.newLine();

            if (daftarPesanan != null) {
                for (ProdukOrder item : daftarPesanan) {
                    if (item != null) {
                        writer.write(item.toCsvRow());
                        writer.newLine();
                    }
                }
            }
        }
    }

    // File I/O, Polimorfisme & Exception Handling: membaca ulang CSV pesanan menjadi objek OrderReguler/OrderBundling
    public List<ProdukOrder> muatPesanan(String filePath) throws IOException {
        List<ProdukOrder> hasil = new ArrayList<>();
        if (filePath == null || filePath.trim().isEmpty()) {
            return hasil;
        }
        File file = new File(filePath);
        if (!file.exists() || !file.isFile()) {
            return hasil;
        }

        try (BufferedReader reader =
                new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
            // Lewati baris header pertama
            String header = reader.readLine();
            if (header == null) {
                return hasil;
            }

            String baris;
            int nomorBaris = 1;
            while ((baris = reader.readLine()) != null) {
                nomorBaris++;
                if (baris.trim().isEmpty()) {
                    continue;
                }
                String[] kolom = baris.split(",", -1);
                if (kolom.length < 7) {
                    System.err.println(
                            "Peringatan pesanan baris "
                                    + nomorBaris
                                    + ": jumlah kolom minimal 7 tidak terpenuhi.");
                    continue;
                }

                // Exception Handling: baris rusak ditangani per baris agar aplikasi tidak crash
                try {
                    String tipeOrder = kolom[0].trim();
                    String sku = kolom[1].trim();
                    String namaProduk = kolom[2].trim();
                    String supplier = kolom[3].trim();
                    KategoriProduk kategori = parseKategori(kolom[4].trim());
                    double hargaSatuan = Double.parseDouble(kolom[5].trim());
                    int jumlah = Integer.parseInt(kolom[6].trim());

                    ProdukOrder order;
                    if ("Reguler".equalsIgnoreCase(tipeOrder)) {
                        order =
                                new OrderReguler(
                                        sku, namaProduk, supplier, kategori, hargaSatuan, jumlah);
                    } else if ("Bundling".equalsIgnoreCase(tipeOrder)) {
                        order =
                                new OrderBundling(
                                        sku, namaProduk, supplier, kategori, hargaSatuan, jumlah);
                    } else {
                        System.err.println(
                                "Peringatan pesanan baris "
                                        + nomorBaris
                                        + ": tipe order '"
                                        + tipeOrder
                                        + "' tidak dikenal.");
                        continue;
                    }

                    hasil.add(order);
                } catch (InvalidOrderException e) {
                    System.err.println(
                            "Peringatan pesanan baris "
                                    + nomorBaris
                                    + ": order tidak valid ("
                                    + e.getMessage()
                                    + ").");
                } catch (NumberFormatException e) {
                    System.err.println(
                            "Peringatan pesanan baris "
                                    + nomorBaris
                                    + ": format angka tidak valid ("
                                    + e.getMessage()
                                    + ").");
                } catch (IllegalArgumentException e) {
                    System.err.println(
                            "Peringatan pesanan baris "
                                    + nomorBaris
                                    + ": data kategori/atribut tidak valid ("
                                    + e.getMessage()
                                    + ").");
                }
            }
        }

        return hasil;
    }
}
