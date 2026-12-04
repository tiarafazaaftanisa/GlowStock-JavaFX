package glowstock.service;

import glowstock.model.ProdukOrder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

// Collections, CRUD, Filter, Grouping & String Operation: pengelola daftar pesanan supplier
public class OrderManager implements CrudRepository<ProdukOrder> {

    public static final String SEMUA_SUPPLIER = "Semua Supplier";
    private static final Locale LOCALE_ID = Locale.of("id", "ID");

    // Collections (List/ArrayList): menyimpan objek ProdukOrder secara polimorfik
    private final List<ProdukOrder> daftarPesanan = new ArrayList<>();

    // CRUD - Create: menambah item pesanan baru
    @Override
    public void tambah(ProdukOrder item) {
        if (item == null) {
            throw new IllegalArgumentException("Item pesanan tidak boleh null.");
        }
        daftarPesanan.add(item);
    }

    // CRUD - Update: memperbarui item pesanan pada indeks tertentu
    @Override
    public void ubah(int index, ProdukOrder item) {
        if (item == null) {
            throw new IllegalArgumentException("Item pesanan tidak boleh null.");
        }
        validasiIndex(index);
        daftarPesanan.set(index, item);
    }

    // CRUD - Delete: menghapus item pesanan berdasarkan indeks
    @Override
    public void hapus(int index) {
        validasiIndex(index);
        daftarPesanan.remove(index);
    }

    private void validasiIndex(int index) {
        if (index < 0 || index >= daftarPesanan.size()) {
            throw new IndexOutOfBoundsException("Indeks pesanan di luar jangkauan: " + index);
        }
    }

    // CRUD - Read: mengembalikan salinan list agar enkapsulasi list internal tetap terjaga
    @Override
    public List<ProdukOrder> ambilSemua() {
        return new ArrayList<>(daftarPesanan);
    }

    // Memuat ulang daftar pesanan (misalnya hasil pembacaan dari file CSV)
    public void setDaftarPesanan(List<ProdukOrder> daftar) {
        daftarPesanan.clear();
        if (daftar != null) {
            for (ProdukOrder item : daftar) {
                if (item != null) {
                    daftarPesanan.add(item);
                }
            }
        }
    }

    // String Operation: pencarian case-insensitive pada SKU, nama produk, atau supplier
    @Override
    public List<ProdukOrder> cari(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return ambilSemua();
        }
        String kataKunci = keyword.trim().toLowerCase();
        List<ProdukOrder> hasil = new ArrayList<>();
        for (ProdukOrder order : daftarPesanan) {
            if (order.getSku().toLowerCase().contains(kataKunci)
                    || order.getNamaProduk().toLowerCase().contains(kataKunci)
                    || order.getSupplier().toLowerCase().contains(kataKunci)) {
                hasil.add(order);
            }
        }
        return hasil;
    }

    // Filter data berdasarkan nama supplier (case-insensitive)
    public List<ProdukOrder> filterBySupplier(String supplier) {
        if (supplier == null
                || supplier.trim().isEmpty()
                || supplier.trim().equalsIgnoreCase(SEMUA_SUPPLIER)) {
            return ambilSemua();
        }
        String targetSupplier = supplier.trim();
        List<ProdukOrder> hasil = new ArrayList<>();
        for (ProdukOrder order : daftarPesanan) {
            if (order.getSupplier().equalsIgnoreCase(targetSupplier)) {
                hasil.add(order);
            }
        }
        return hasil;
    }

    // Collections (Set/TreeSet): mengambil daftar supplier unik yang terurut abjad
    public Set<String> ambilDaftarSupplier() {
        Set<String> supplierSet = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (ProdukOrder order : daftarPesanan) {
            supplierSet.add(order.getSupplier());
        }
        return supplierSet;
    }

    // Collections (Map/LinkedHashMap): mengelompokkan pesanan berdasarkan supplier
    public Map<String, List<ProdukOrder>> kelompokkanPerSupplier() {
        return kelompokkan(daftarPesanan);
    }

    private Map<String, List<ProdukOrder>> kelompokkan(List<ProdukOrder> sumber) {
        Map<String, List<ProdukOrder>> peta = new LinkedHashMap<>();
        for (ProdukOrder order : sumber) {
            peta.computeIfAbsent(order.getSupplier(), k -> new ArrayList<>()).add(order);
        }
        return peta;
    }

    // Menghitung total estimasi biaya dari daftar pesanan secara polimorfik
    public double hitungTotalEstimasi(List<ProdukOrder> daftar) {
        if (daftar == null || daftar.isEmpty()) {
            return 0.0;
        }
        double total = 0.0;
        for (ProdukOrder order : daftar) {
            if (order != null) {
                total += order.hitungSubtotal();
            }
        }
        return total;
    }

    // String Operation (StringBuilder & String.format): menyusun pesan pesanan siap kirim via WhatsApp
    public String generateFormatWhatsApp(String supplierFilter) {
        List<ProdukOrder> hasilFilter = filterBySupplier(supplierFilter);
        if (hasilFilter.isEmpty()) {
            return "Belum ada data pesanan untuk ditampilkan.";
        }

        Map<String, List<ProdukOrder>> perSupplier = kelompokkan(hasilFilter);
        StringBuilder sb = new StringBuilder();
        sb.append("*PESANAN RESTOCK GLOWSTOCK*\n");
        sb.append("================================\n\n");

        for (Map.Entry<String, List<ProdukOrder>> entry : perSupplier.entrySet()) {
            String namaSupplier = entry.getKey();
            List<ProdukOrder> items = entry.getValue();

            sb.append("Kepada Yth. *").append(namaSupplier).append("*\n");
            sb.append("Berikut daftar pemesanan restock barang kami:\n");

            int nomor = 1;
            for (ProdukOrder order : items) {
                sb.append(
                        String.format(
                                LOCALE_ID,
                                "%d. [%s] %s — %d pcs (%s @ Rp %,.0f) | Subtotal: Rp %,.0f (%s)\n",
                                nomor++,
                                order.getSku(),
                                order.getNamaProduk(),
                                order.getJumlah(),
                                order.getTipeOrder(),
                                order.getHargaSatuan(),
                                order.hitungSubtotal(),
                                order.getKeterangan()));
            }

            double totalSupplier = hitungTotalEstimasi(items);
            sb.append(
                    String.format(
                            LOCALE_ID,
                            "*Total Estimasi (%s): Rp %,.0f*\n\n",
                            namaSupplier,
                            totalSupplier));
        }

        if (perSupplier.size() > 1) {
            double grandTotal = hitungTotalEstimasi(hasilFilter);
            sb.append(String.format(LOCALE_ID, "*Grand Total Estimasi: Rp %,.0f*\n\n", grandTotal));
        }

        sb.append("Mohon konfirmasi ketersediaan stok dan estimasi pengirimannya. Terima kasih.");
        return sb.toString();
    }
}
