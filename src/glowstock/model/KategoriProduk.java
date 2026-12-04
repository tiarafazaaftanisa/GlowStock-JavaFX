package glowstock.model;

// Enum & Enkapsulasi: merepresentasikan kategori produk yang tersedia secara tetap (type-safe)
public enum KategoriProduk {
    SKINCARE("Skincare"),
    BODYCARE("Bodycare"),
    BEAUTY_TOOLS("Beauty Tools");

    // Enkapsulasi: atribut label bersifat private final agar tidak dapat diubah
    private final String label;

    // Constructor enum untuk menginisialisasi label tampilan setiap kategori
    KategoriProduk(String label) {
        this.label = label;
    }

    // Getter untuk mengambil label kategori
    public String getLabel() {
        return label;
    }

    // Polimorfisme Overriding: mengubah representasi teks default enum menjadi label yang rapi
    @Override
    public String toString() {
        return label;
    }
}
