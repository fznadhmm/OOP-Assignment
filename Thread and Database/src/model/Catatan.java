package model;

public class Catatan {
    private int dari;
    private int sampai;

    public Catatan(int dari, int sampai) {
        this.dari = dari;
        this.sampai = sampai;
    }

    public int getDari() { return dari; }
    public int getSampai() { return sampai; }
}
