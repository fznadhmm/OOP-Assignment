package dao;

import model.Buku;
import model.Catatan;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BukuDAO {

    // READ: semua buku di rak, yang terbaru di atas
    public List<Buku> getSemuaBuku() throws SQLException {
        List<Buku> list = new ArrayList<>();
        String sql = "SELECT * FROM buku ORDER BY id DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Buku(rs.getInt("id"), rs.getString("judul"),
                        rs.getInt("total_halaman"), rs.getInt("halaman_terakhir")));
            }
        }
        return list;
    }

    // READ: riwayat bacaan
    public List<Catatan> getRiwayat(int bukuId) throws SQLException {
        List<Catatan> list = new ArrayList<>();
        String sql = "SELECT dari, sampai FROM catatan WHERE buku_id = ? ORDER BY id";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bukuId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Catatan(rs.getInt("dari"), rs.getInt("sampai")));
                }
            }
        }
        return list;
    }

    // CREATE: mengembalikan id buku baru supaya langsung dipilih
    public int tambahBuku(String judul, int total) throws SQLException {
        String sql = "INSERT INTO buku(judul, total_halaman) VALUES (?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, judul);
            ps.setInt(2, total);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    // UPDATE
    public void ubahBuku(int id, String judul, int total) throws SQLException {
        String sql = "UPDATE buku SET judul = ?, total_halaman = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, judul);
            ps.setInt(2, total);
            ps.setInt(3, id);
            ps.executeUpdate();
        }
    }

    // CREATE + transaction: simpan catatan dan perbarui progress
    public void catatBacaan(int bukuId, int dari, int sampai) throws SQLException {
        transaksi(
                conn -> update(conn, "INSERT INTO catatan(buku_id, dari, sampai) VALUES (?, ?, ?)",
                        bukuId, dari, sampai),
                conn -> hitungProgress(conn, bukuId));
    }

    // DELETE + transaction: hapus catatan terakhir dan hitung ulang progress
    public void hapusCatatanTerakhir(int bukuId) throws SQLException {
        transaksi(
                conn -> update(conn, "DELETE FROM catatan WHERE buku_id = ? ORDER BY id DESC LIMIT 1",
                        bukuId),
                conn -> hitungProgress(conn, bukuId));
    }

    // DELETE + transaction: catatan dihapus dulu, baru bukunya
    public void hapusBuku(int bukuId) throws SQLException {
        transaksi(
                conn -> update(conn, "DELETE FROM catatan WHERE buku_id = ?", bukuId),
                conn -> update(conn, "DELETE FROM buku WHERE id = ?", bukuId));
    }

    private void hitungProgress(Connection conn, int bukuId) throws SQLException {
        update(conn, "UPDATE buku SET halaman_terakhir = "
                + "(SELECT COALESCE(MAX(sampai), 0) FROM catatan WHERE buku_id = ?) WHERE id = ?",
                bukuId, bukuId);
    }

    private void update(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            ps.executeUpdate();
        }
    }

    private interface Langkah {
        void jalankan(Connection conn) throws SQLException;
    }

    // Semua langkah berhasil -> commit, ada yang gagal -> rollback
    private void transaksi(Langkah... daftar) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (Langkah langkah : daftar) {
                    langkah.jalankan(conn);
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }
}