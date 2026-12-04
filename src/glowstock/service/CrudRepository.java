package glowstock.service;

import java.util.List;

// Generics & Abstraksi: kontrak repository CRUD generik untuk berbagai tipe model data
public interface CrudRepository<T> {

    void tambah(T item);

    void ubah(int index, T item);

    void hapus(int index);

    List<T> ambilSemua();

    List<T> cari(String keyword);
}
