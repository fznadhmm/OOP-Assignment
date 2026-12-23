package gui;

import dao.BukuDAO;
import model.Buku;
import model.Catatan;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;

public class ReadingTracker {

    //Palet warna
    private static final Color UMBER = new Color(0x8C6046);
    private static final Color PARCHMENT = new Color(0xF1E4CC);
    private static final Color ROSEWOOD = new Color(0x96584E);
    private static final Color SAGE = new Color(0x798165);
    private static final Color INK = new Color(0x2C2725);
    private static final Color KARTU = new Color(0xFBF6EC);

    private static final Font FONT = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font FONT_TEBAL = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font FONT_JUDUL = new Font("Georgia", Font.ITALIC, 18);

    //Komponen GUI
    private JFrame frame;
    private JTextField judulField, totalField, dariField, sampaiField;
    private JButton simpanButton, ubahButton, hapusBukuButton, catatButton, hapusCatatanButton;
    private JLabel infoLabel, progressLabel, statusLabel;
    private JTextArea riwayatArea;
    private JProgressBar progressBar;

    private JButton bukuBaruButton;
    private final DefaultListModel<Buku> rakModel = new DefaultListModel<>();
    private final JList<Buku> rak = new JList<>(rakModel);
    private volatile int idAktif = 0;   //0 = buku terbaru, -1 = form buku baru
    private boolean sedangMemuat = false;

    //Data
    private final BukuDAO dao = new BukuDAO();
    private Buku buku;              //null kalau belum ada buku
    private int jumlahCatatan = 0;

    //Pekerjaan database yang dijalankan di thread
    private interface TugasDB {
        void run() throws Exception;
    }

    public ReadingTracker() {
        frame = new JFrame("Reading Tracker");

        judulField = buatField(20);
        totalField = buatField(8);
        dariField = buatField(6);
        sampaiField = buatField(6);

        simpanButton = new Tombol("Simpan Buku", SAGE);
        ubahButton = new Tombol("Ubah Buku", UMBER);
        hapusBukuButton = new Tombol("Hapus Buku", ROSEWOOD);
        catatButton = new Tombol("Catat Bacaan", SAGE);
        hapusCatatanButton = new Tombol("Hapus Catatan Terakhir", ROSEWOOD);

        bukuBaruButton = new Tombol("+ Buku Baru", UMBER);
        rak.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        rak.setFixedCellHeight(52);
        rak.setBackground(Color.WHITE);
        rak.setCellRenderer(new RakRenderer());

        infoLabel = buatLabel(" ", FONT, UMBER);
        progressLabel = buatLabel(" ", FONT_TEBAL, INK);
        statusLabel = buatLabel(" ", FONT, PARCHMENT);

        riwayatArea = new JTextArea(6, 30);
        riwayatArea.setEditable(false);
        riwayatArea.setFont(FONT);
        riwayatArea.setForeground(INK);
        riwayatArea.setBackground(Color.WHITE);
        riwayatArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        progressBar = new JProgressBar(0, 100);
        progressBar.setUI(new javax.swing.plaf.basic.BasicProgressBarUI() {
            @Override protected Color getSelectionForeground() { return Color.WHITE; }
            @Override protected Color getSelectionBackground() { return INK; }
        });
        progressBar.setStringPainted(true);
        progressBar.setFont(FONT_TEBAL);
        progressBar.setForeground(SAGE);
        progressBar.setBackground(PARCHMENT);
        progressBar.setBorderPainted(false);
        progressBar.setPreferredSize(new Dimension(100, 22));
    }

    //Nyusun frame sm layout
    public void launchFrame() {
        //bagian kepala
        JPanel kepala = new JPanel(new GridLayout(2, 1, 0, 2));
        kepala.setBackground(INK);
        kepala.setBorder(BorderFactory.createEmptyBorder(14, 22, 14, 22));
        kepala.add(buatLabel("Reading Tracker", FONT_JUDUL.deriveFont(28f), PARCHMENT));
        kepala.add(buatLabel("Simpan bukumu, catat halaman, lihat progresmu.", FONT, PARCHMENT));

        //langkah 1: data buku
        JPanel isian = new JPanel(new GridBagLayout());
        isian.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 4, 10);
        c.gridx = 0; c.gridy = 0; c.weightx = 1;
        isian.add(buatLabel("Judul buku", FONT_TEBAL, INK), c);
        c.gridy = 1;
        isian.add(judulField, c);
        c.gridx = 1; c.gridy = 0; c.weightx = 0; c.insets = new Insets(0, 0, 4, 0);
        isian.add(buatLabel("Total halaman", FONT_TEBAL, INK), c);
        c.gridy = 1;
        isian.add(totalField, c);

        JPanel kartuBuku = buatKartu("1. Data Buku");
        kartuBuku.add(isian, BorderLayout.CENTER);
        kartuBuku.add(barisTombol(simpanButton, ubahButton, hapusBukuButton), BorderLayout.SOUTH);

        //langkah 2: catat bacaan
        JPanel input = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        input.setOpaque(false);
        input.add(buatLabel("Dari halaman  ", FONT_TEBAL, INK));
        input.add(dariField);
        input.add(buatLabel("   sampai  ", FONT_TEBAL, INK));
        input.add(sampaiField);
        input.add(Box.createHorizontalStrut(14));
        input.add(catatButton);

        JPanel progres = new JPanel(new GridLayout(2, 1, 0, 4));
        progres.setOpaque(false);
        progres.add(progressLabel);
        progres.add(progressBar);

        JPanel kartuCatat = buatKartu("2. Catat Bacaan");
        kartuCatat.add(infoLabel, BorderLayout.NORTH);
        kartuCatat.add(input, BorderLayout.CENTER);
        kartuCatat.add(progres, BorderLayout.SOUTH);

        //riwayat
        JScrollPane scroll = new JScrollPane(riwayatArea);
        scroll.setBorder(BorderFactory.createLineBorder(PARCHMENT, 2));

        JPanel kartuRiwayat = buatKartu("Riwayat Bacaan");
        kartuRiwayat.add(scroll, BorderLayout.CENTER);
        kartuRiwayat.add(barisTombol(hapusCatatanButton), BorderLayout.SOUTH);

        JPanel atas = new JPanel(new BorderLayout(0, 12));
        atas.setOpaque(false);
        atas.add(kartuBuku, BorderLayout.NORTH);
        atas.add(kartuCatat, BorderLayout.SOUTH);

        //rak buku
        JScrollPane scrollRak = new JScrollPane(rak);
        scrollRak.setBorder(BorderFactory.createLineBorder(PARCHMENT, 2));
        scrollRak.setPreferredSize(new Dimension(210, 100));

        JPanel kartuRak = buatKartu("Rak Buku");
        kartuRak.add(scrollRak, BorderLayout.CENTER);
        kartuRak.add(barisTombol(bukuBaruButton), BorderLayout.SOUTH);

        JPanel isi = new JPanel(new BorderLayout(12, 12));
        isi.setBackground(PARCHMENT);
        isi.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JPanel kanan = new JPanel(new BorderLayout(0, 12));
        kanan.setOpaque(false);
        kanan.add(atas, BorderLayout.NORTH);
        kanan.add(kartuRiwayat, BorderLayout.CENTER);

        isi.add(kartuRak, BorderLayout.WEST);
        isi.add(kanan, BorderLayout.CENTER);

        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.LEFT, 22, 6));
        bawah.setBackground(INK);
        bawah.add(statusLabel);

        frame.add(kepala, BorderLayout.NORTH);
        frame.add(isi, BorderLayout.CENTER);
        frame.add(bawah, BorderLayout.SOUTH);

        //Daftarkan listener
        simpanButton.addActionListener(new SimpanHandler());
        ubahButton.addActionListener(new UbahHandler());
        hapusBukuButton.addActionListener(new HapusBukuHandler());
        CatatHandler catatHandler = new CatatHandler();
        catatButton.addActionListener(catatHandler);
        sampaiField.addActionListener(catatHandler);    //tekan Enter juga bisa
        hapusCatatanButton.addActionListener(new HapusCatatanHandler());

        bukuBaruButton.addActionListener(e -> {
            idAktif = -1;
            prosesDB("Loading...", null);
        });
        //klik buku di rak untuk melanjutkan bacaan
        rak.addListSelectionListener(e -> {
            Buku dipilih = rak.getSelectedValue();
            if (!sedangMemuat && !e.getValueIsAdjusting() && dipilih != null) {
                idAktif = dipilih.getId();
                prosesDB("Loading...", null);
            }
        });

        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.pack();
        frame.setMinimumSize(frame.getSize());
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        prosesDB("Loading...", null);   //ambil data tersimpan
    }

    private JLabel buatLabel(String teks, Font font, Color warna) {
        JLabel label = new JLabel(teks);
        label.setFont(font);
        label.setForeground(warna);
        return label;
    }

    private JTextField buatField(int kolom) {
        JTextField field = new JTextField(kolom);
        field.setFont(FONT);
        field.setForeground(INK);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UMBER),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        return field;
    }

    private JPanel buatKartu(String judul) {
        JPanel kartu = new JPanel(new BorderLayout(0, 8));
        kartu.setBackground(KARTU);
        javax.swing.border.TitledBorder garis = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(UMBER, 1, true), " " + judul + " ");
        garis.setTitleFont(FONT_JUDUL);
        garis.setTitleColor(UMBER);
        kartu.setBorder(BorderFactory.createCompoundBorder(garis,
                BorderFactory.createEmptyBorder(6, 12, 10, 12)));
        return kartu;
    }

    private JPanel barisTombol(JButton... tombol) {
        JPanel baris = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        baris.setOpaque(false);
        for (JButton b : tombol) {
            baris.add(b);
        }
        return baris;
    }

    //Tombol sudut membulat, warnanya pudar kalau nonaktif
    private static class Tombol extends JButton {
        private final Color warna;

        Tombol(String teks, Color warna) {
            super(teks);
            this.warna = warna;
            setFont(FONT_TEBAL);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color latar = warna;
            if (!isEnabled()) {
                latar = new Color(0xD8CDBA);
            } else if (getModel().isRollover()) {
                latar = warna.darker();
            }
            g2.setColor(latar);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
            g2.setColor(isEnabled() ? Color.WHITE : new Color(0x6F655A));
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                    (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    //Tampilan satu buku di rak
    private static class RakRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                boolean dipilih, boolean fokus) {
            super.getListCellRendererComponent(list, value, index, dipilih, fokus);
            Buku b = (Buku) value;
            boolean selesai = b.getHalamanTerakhir() >= b.getTotalHalaman();
            String status = selesai ? "Selesai"
                    : b.getHalamanTerakhir() + " / " + b.getTotalHalaman() + " halaman";
            //judul ditaruh di label biasa, jadi aman walaupun berisi karakter apa saja
            JPanel baris = new JPanel(new GridLayout(2, 1));
            baris.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
            baris.setBackground(dipilih ? UMBER : Color.WHITE);
            JLabel judul = new JLabel(b.getJudul());
            judul.setFont(FONT_TEBAL);
            judul.setForeground(dipilih ? Color.WHITE : INK);
            JLabel info = new JLabel(status);
            info.setFont(FONT.deriveFont(12f));
            info.setForeground(dipilih ? PARCHMENT : SAGE);
            baris.add(judul);
            baris.add(info);
            return baris;
        }
    }

    //Event handling
    private class SimpanHandler implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (!cekDataBuku()) return;
            String judul = judulField.getText().trim();
            int total = ambilAngka(totalField.getText());
            prosesDB("Saving...", () -> idAktif = dao.tambahBuku(judul, total));
        }
    }

    private class UbahHandler implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (!cekDataBuku()) return;
            String judul = judulField.getText().trim();
            int total = ambilAngka(totalField.getText());
            if (total < buku.getHalamanTerakhir()) {
                pesanError("Total halaman tidak boleh kurang dari halaman yang sudah dibaca!");
                return;
            }
            int id = buku.getId();
            prosesDB("Saving...", () -> dao.ubahBuku(id, judul, total));
        }
    }

    private class HapusBukuHandler implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            int pilih = JOptionPane.showConfirmDialog(frame, "Hapus buku beserta riwayatnya?",
                    "Konfirmasi", JOptionPane.YES_NO_OPTION);
            if (pilih != JOptionPane.YES_OPTION) return;
            int id = buku.getId();
            prosesDB("Deleting...", () -> {
                dao.hapusBuku(id);
                idAktif = 0;
            });
        }
    }

    private class CatatHandler implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (!catatButton.isEnabled()) return;
            int dari = ambilAngka(dariField.getText());
            int sampai = ambilAngka(sampaiField.getText());

            if (dari < 1 || sampai < 1) {
                pesanError("Halaman harus berupa angka lebih dari 0!");
            } else if (sampai < dari) {
                pesanError("Halaman akhir tidak boleh lebih kecil dari halaman awal!");
            } else if (sampai > buku.getTotalHalaman()) {
                pesanError("Halaman akhir melebihi total halaman buku!");
            } else {
                int id = buku.getId();
                prosesDB("Saving...", () -> dao.catatBacaan(id, dari, sampai));
            }
        }
    }

    private class HapusCatatanHandler implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            int id = buku.getId();
            prosesDB("Deleting...", () -> dao.hapusCatatanTerakhir(id));
        }
    }

    //click -> disable button -> label -> DB di thread -> invokeLater -> update GUI
    private void prosesDB(String pesan, TugasDB tugas) {
        matikanTombol();
        statusLabel.setText(pesan);

        new Thread(() -> {
            String error = null;
            try {
                if (tugas != null) {
                    Thread.sleep(3000);     //jeda simulasi biar status kelihatan
                    tugas.run();
                }
            } catch (Exception e) {
                error = e.getMessage();
            }

            //baca ulang data
            List<Buku> daftar = new ArrayList<>();
            Buku data = null;
            List<Catatan> riwayat = new ArrayList<>();
            boolean terbaca = false;
            try {
                daftar = dao.getSemuaBuku();
                for (Buku b : daftar) {
                    if (idAktif == 0 || b.getId() == idAktif) {
                        data = b;
                        break;
                    }
                }
                if (data != null) {
                    idAktif = data.getId();
                    riwayat = dao.getRiwayat(data.getId());
                }
                terbaca = true;
            } catch (Exception e) {
                error = e.getMessage();
            }

            List<Buku> hasilDaftar = daftar;
            Buku hasilBuku = data;
            List<Catatan> hasilRiwayat = riwayat;
            boolean berhasilBaca = terbaca;
            String pesanGagal = error;

            SwingUtilities.invokeLater(() -> {
                if (berhasilBaca) {
                    isiRak(hasilDaftar, hasilBuku);
                    tampilkan(hasilBuku, hasilRiwayat);
                }
                rak.setEnabled(true);
                bukuBaruButton.setEnabled(true);
                statusLabel.setText(pesanGagal == null ? "Selesai" : "Gagal");
                if (pesanGagal != null) {
                    pesanError(pesanGagal);
                }
            });
        }).start();
    }

    //dipanggil di EDT
    private void isiRak(List<Buku> daftar, Buku aktif) {
        sedangMemuat = true;
        rakModel.clear();
        for (Buku b : daftar) {
            rakModel.addElement(b);
            if (aktif != null && b.getId() == aktif.getId()) {
                rak.setSelectedIndex(rakModel.size() - 1);
            }
        }
        sedangMemuat = false;
    }

    //dipanggil di EDT
    private void tampilkan(Buku data, List<Catatan> riwayat) {
        buku = data;
        jumlahCatatan = riwayat.size();
        boolean ada = buku != null;
        boolean selesai = ada && buku.getHalamanTerakhir() >= buku.getTotalHalaman();

        simpanButton.setEnabled(!ada);
        ubahButton.setEnabled(ada);
        hapusBukuButton.setEnabled(ada);
        dariField.setEnabled(ada && !selesai);
        sampaiField.setEnabled(ada && !selesai);
        catatButton.setEnabled(ada && !selesai);
        hapusCatatanButton.setEnabled(jumlahCatatan > 0);

        riwayatArea.setText(jumlahCatatan == 0 ? "Belum ada catatan bacaan.\n" : "");
        int nomor = 1;
        for (Catatan c : riwayat) {
            int jumlah = c.getSampai() - c.getDari() + 1;
            riwayatArea.append("Catatan " + nomor + ": halaman " + c.getDari()
                    + " - " + c.getSampai() + " (" + jumlah + " halaman)\n");
            nomor++;
        }

        sampaiField.setText("");
        if (!ada) {
            judulField.setText("");
            totalField.setText("");
            dariField.setText("");
            infoLabel.setText("Isi data di langkah 1, lalu klik Simpan Buku.");
            progressBar.setValue(0);
            progressLabel.setText("Belum ada buku yang disimpan.");
            return;
        }

        int terakhir = buku.getHalamanTerakhir();
        int persen = terakhir * 100 / buku.getTotalHalaman();
        judulField.setText(buku.getJudul());
        totalField.setText(String.valueOf(buku.getTotalHalaman()));
        dariField.setText(selesai ? "" : String.valueOf(terakhir + 1));
        infoLabel.setText("Sedang dibaca: " + buku.getJudul());
        progressBar.setValue(persen);
        progressLabel.setText("Progress: " + terakhir + " / " + buku.getTotalHalaman()
                + " halaman" + (selesai ? " - Selesai dibaca!" : ""));
    }

    private void matikanTombol() {
        rak.setEnabled(false);
        bukuBaruButton.setEnabled(false);
        simpanButton.setEnabled(false);
        ubahButton.setEnabled(false);
        hapusBukuButton.setEnabled(false);
        catatButton.setEnabled(false);
        hapusCatatanButton.setEnabled(false);
    }

    private boolean cekDataBuku() {
        if (judulField.getText().trim().isEmpty()) {
            pesanError("Judul buku belum diisi!");
            return false;
        }
        if (ambilAngka(totalField.getText()) <= 0) {
            pesanError("Total halaman harus lebih dari 0!");
            return false;
        }
        return true;
    }

    private void pesanError(String pesan) {
        JOptionPane.showMessageDialog(frame, pesan, "Error", JOptionPane.ERROR_MESSAGE);
    }

    //ubah teks jd angka, kalau bukan angka hasilnya -1
    private int ambilAngka(String teks) {
        try {
            return Integer.parseInt(teks.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ReadingTracker().launchFrame());
    }
}