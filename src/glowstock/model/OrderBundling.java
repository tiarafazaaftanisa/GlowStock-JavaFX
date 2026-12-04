package glowstock.model;

import glowstock.exception.InvalidOrderException;

// Inheritance: OrderBundling mewarisi ProdukOrder dengan aturan minimal order dan diskon khusus
public class OrderBundling extends ProdukOrder {

    // Java Variables (Konstanta): aturan minimal kuantitas, diskon bundling, dan batas bonus tester
    public static final int MIN_QTY_BUNDLING = 6;
    public static final double DISKON_BUNDLING = 0.10;
    public static final int MIN_QTY_BONUS_TESTER = 12;

    // Enkapsulasi: status bonus tester yang otomatis aktif bila jumlah >= 12
    private boolean bonusTester;

    public OrderBundling(
            String sku,
            String namaProduk,
            String supplier,
            KategoriProduk kategori,
            double hargaSatuan,
            int jumlah) throws InvalidOrderException {
        super(sku, namaProduk, supplier, kategori, hargaSatuan, jumlah);
        validasiJumlahBundling(jumlah);
        this.bonusTester = jumlah >= MIN_QTY_BONUS_TESTER;
    }

    private void validasiJumlahBundling(int jumlah) throws InvalidOrderException {
        if (jumlah < MIN_QTY_BUNDLING) {
            throw new InvalidOrderException(
                    "Order bundling minimal harus " + MIN_QTY_BUNDLING + " unit.");
        }
    }

    public boolean isBonusTester() {
        return bonusTester;
    }

    // Polimorfisme Overriding: memvalidasi ulang minimal bundling dan memperbarui status bonusTester
    @Override
    public void setJumlah(int jumlah) throws InvalidOrderException {
        validasiJumlahBundling(jumlah);
        super.setJumlah(jumlah);
        this.bonusTester = jumlah >= MIN_QTY_BONUS_TESTER;
    }

    // Polimorfisme Overriding & Assertions: menghitung subtotal setelah potongan diskon bundling 10%
    @Override
    public double hitungSubtotal() {
        double subtotal = (getHargaSatuan() * getJumlah()) * (1.0 - DISKON_BUNDLING);
        assert subtotal >= 0 : "Subtotal order bundling tidak boleh negatif";
        return subtotal;
    }

    // Polimorfisme Overriding: identitas tipe order bundling
    @Override
    public String getTipeOrder() {
        return "Bundling";
    }

    // Polimorfisme Overriding: info diskon 10% dan status bonus tester tanpa koma agar aman untuk CSV
    @Override
    public String getKeterangan() {
        if (bonusTester) {
            return "Diskon 10% + Bonus Tester";
        }
        return "Diskon 10%";
    }
}
