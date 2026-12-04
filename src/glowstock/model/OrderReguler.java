package glowstock.model;

import glowstock.exception.InvalidOrderException;

// Inheritance: OrderReguler mewarisi struktur dan validasi dasar dari ProdukOrder
public class OrderReguler extends ProdukOrder {

    public OrderReguler(
            String sku,
            String namaProduk,
            String supplier,
            KategoriProduk kategori,
            double hargaSatuan,
            int jumlah) throws InvalidOrderException {
        super(sku, namaProduk, supplier, kategori, hargaSatuan, jumlah);
    }

    // Polimorfisme Overriding & Assertions: perhitungan subtotal harga normal (harga x jumlah)
    @Override
    public double hitungSubtotal() {
        double subtotal = getHargaSatuan() * getJumlah();
        assert subtotal >= 0 : "Subtotal order reguler tidak boleh negatif";
        return subtotal;
    }

    // Polimorfisme Overriding: identitas tipe order reguler
    @Override
    public String getTipeOrder() {
        return "Reguler";
    }

    // Polimorfisme Overriding: keterangan standar untuk order reguler
    @Override
    public String getKeterangan() {
        return "Order satuan standar";
    }
}
