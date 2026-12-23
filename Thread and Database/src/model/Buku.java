package model;

public class Buku {
    private int id;
    private String judul;
    private int totalHalaman;
    private int halamanTerakhir;

    public Buku(int id, String judul, int totalHalaman, int halamanTerakhir) {
        this.id = id;
        this.judul = judul;
        this.totalHalaman = totalHalaman;
        this.halamanTerakhir = halamanTerakhir;
    }

    public int getId() { return id; }
    public String getJudul() { return judul; }
    public int getTotalHalaman() { return totalHalaman; }
    public int getHalamanTerakhir() { return halamanTerakhir; }
}
