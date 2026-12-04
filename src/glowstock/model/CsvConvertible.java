package glowstock.model;

// Abstraksi (Interface): kontrak perilaku untuk objek yang dapat dikonversi menjadi baris CSV
public interface CsvConvertible {
    String toCsvRow();
}
