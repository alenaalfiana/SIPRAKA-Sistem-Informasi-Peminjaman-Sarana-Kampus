package view;

import dao.PengajuanDAO;
import dao.PengembalianDAO;
import model.DetailPeminjamanInventaris;
import model.DetailPeminjamanRuangan;
import model.PengajuanPeminjaman;
import model.Pengembalian;
import model.User;
import util.DateTimeUtil;
import util.Refreshable;
import util.UIStyle;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Halaman Riwayat Peminjaman, Status Pengajuan, dan Laporan Ringkas.
 */
public class RiwayatFrame extends JFrame implements Refreshable {

    private final User currentUser;
    private final boolean onlyOwnRequests;
    private final PengajuanDAO pengajuanDAO = new PengajuanDAO();
    private final PengembalianDAO pengembalianDAO = new PengembalianDAO();

    private final List<PengajuanPeminjaman> riwayatList = new ArrayList<>();
    private PengajuanPeminjaman selectedPengajuan = null;

    private JPanel mainPanel;
    private JTextField txtCari;
    private JComboBox<String> cmbStatus;
    private JLabel lblSummary;
    private JTable masterTable;
    private DefaultTableModel masterModel;

    private DefaultTableModel detailInvModel;
    private DefaultTableModel detailRoomModel;
    private JTextArea txtInfoPengembalian;
    private JButton btnBatalkan;

    public RiwayatFrame(User currentUser) {
        this(currentUser, true);
    }

    public RiwayatFrame(User currentUser, boolean standalone) {
        this.currentUser = currentUser;
        this.onlyOwnRequests = "peminjam".equalsIgnoreCase(currentUser.getRole());
        if (standalone) {
            setTitle("SIPRAKA - Riwayat & Laporan Peminjaman");
            setSize(1160, 700);
            setLocationRelativeTo(null);
            setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        }
        initContentPanel(standalone);
        if (standalone) {
            setContentPane(mainPanel);
        }
        refreshData();
    }

    public JPanel getContentPanel() {
        return mainPanel;
    }

    private void initContentPanel(boolean showBackButton) {
        mainPanel = new JPanel(new BorderLayout(12, 12));
        mainPanel.setBackground(UIStyle.BG_LIGHT);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel header = UIStyle.createPageHeader(
                onlyOwnRequests ? "Riwayat & Status Pengajuan Saya" : "Riwayat & Laporan Peminjaman",
                onlyOwnRequests
                        ? "Pantau status pengajuan, detail sarana yang dipinjam, dan riwayat pengembalian Anda."
                        : "Laporan dan riwayat lengkap seluruh pengajuan, sarana dipinjam, ruangan, serta pengembalian."
        );
        if (showBackButton) {
            JButton btnBack = UIStyle.createSecondaryButton("Kembali ke Dashboard");
            btnBack.addActionListener(e -> {
                new DashboardFrame(currentUser).setVisible(true);
                dispose();
            });
            header.add(btnBack, BorderLayout.EAST);
        }
        mainPanel.add(header, BorderLayout.NORTH);

        // Atas: Filter + Ringkasan Laporan + Tabel Riwayat
        JPanel topCard = UIStyle.createCardPanel();
        topCard.setLayout(new BorderLayout(8, 8));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterBar.setBackground(UIStyle.CARD_BG);
        txtCari = new JTextField(20);
        UIStyle.styleTextField(txtCari);
        cmbStatus = new JComboBox<>(new String[]{
                "Semua", "Diajukan", "Diproses", "Disetujui", "Dipinjam", "Dikembalikan", "Selesai", "Ditolak", "Dibatalkan"
        });
        UIStyle.styleInput(cmbStatus);
        JButton btnCari = UIStyle.createPrimaryButton("Cari / Filter");
        JButton btnReset = UIStyle.createSecondaryButton("Reset");
        btnBatalkan = UIStyle.createDangerButton("Batalkan Pengajuan");
        btnBatalkan.setVisible(onlyOwnRequests);
        btnBatalkan.setEnabled(false);

        filterBar.add(new JLabel("Cari:") {{ setFont(UIStyle.FONT_BODY_BOLD); }});
        filterBar.add(txtCari);
        filterBar.add(new JLabel("Status:") {{ setFont(UIStyle.FONT_BODY_BOLD); }});
        filterBar.add(cmbStatus);
        filterBar.add(btnCari);
        filterBar.add(btnReset);
        filterBar.add(btnBatalkan);

        lblSummary = new JLabel("Total data: 0");
        lblSummary.setFont(UIStyle.FONT_SMALL);
        lblSummary.setForeground(UIStyle.NAVY_PRIMARY);
        lblSummary.setBorder(BorderFactory.createEmptyBorder(4, 4, 2, 4));

        JPanel topControls = new JPanel(new BorderLayout());
        topControls.setBackground(UIStyle.CARD_BG);
        topControls.add(filterBar, BorderLayout.NORTH);
        topControls.add(lblSummary, BorderLayout.SOUTH);
        topCard.add(topControls, BorderLayout.NORTH);

        masterModel = new DefaultTableModel(
                new String[]{"ID", "Peminjam", "Kegiatan", "Organisasi", "Tgl Pengajuan", "Mulai", "Selesai", "Status", "Petugas"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        masterTable = new JTable(masterModel);
        UIStyle.styleTable(masterTable);
        masterTable.getColumnModel().getColumn(0).setMaxWidth(50);
        topCard.add(new JScrollPane(masterTable), BorderLayout.CENTER);

        // Bawah: Detail Inventaris, Ruangan, dan Pengembalian
        JPanel detailCard = UIStyle.createCardPanel();
        detailCard.setLayout(new GridLayout(1, 2, 12, 0));

        detailInvModel = new DefaultTableModel(
                new String[]{"Nama Inventaris", "Dipinjam", "Dikembalikan", "Kondisi Kembali"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable invTable = new JTable(detailInvModel);
        UIStyle.styleTable(invTable);

        detailRoomModel = new DefaultTableModel(
                new String[]{"Nama Ruangan", "Lokasi", "Kapasitas"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable roomTable = new JTable(detailRoomModel);
        UIStyle.styleTable(roomTable);

        JTabbedPane detailTabs = new JTabbedPane();
        detailTabs.setFont(UIStyle.FONT_BODY_BOLD);
        detailTabs.addTab("Inventaris Dipinjam", new JScrollPane(invTable));
        detailTabs.addTab("Ruangan Digunakan", new JScrollPane(roomTable));
        detailCard.add(detailTabs);

        JPanel infoPanel = new JPanel(new BorderLayout(4, 6));
        infoPanel.setBackground(UIStyle.CARD_BG);
        JLabel lblInfoTitle = new JLabel("Informasi Pengajuan & Pengembalian");
        lblInfoTitle.setFont(UIStyle.FONT_BODY_BOLD);
        lblInfoTitle.setForeground(UIStyle.NAVY_DARK);
        infoPanel.add(lblInfoTitle, BorderLayout.NORTH);

        txtInfoPengembalian = new JTextArea();
        txtInfoPengembalian.setEditable(false);
        txtInfoPengembalian.setFont(UIStyle.FONT_BODY);
        txtInfoPengembalian.setLineWrap(true);
        txtInfoPengembalian.setWrapStyleWord(true);
        txtInfoPengembalian.setBackground(UIStyle.BG_LIGHT);
        infoPanel.add(new JScrollPane(txtInfoPengembalian), BorderLayout.CENTER);
        detailCard.add(infoPanel);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, topCard, detailCard);
        splitPane.setResizeWeight(0.54);
        mainPanel.add(splitPane, BorderLayout.CENTER);

        btnCari.addActionListener(e -> loadTable());
        txtCari.addActionListener(e -> loadTable());
        cmbStatus.addActionListener(e -> loadTable());
        btnReset.addActionListener(e -> {
            txtCari.setText("");
            cmbStatus.setSelectedIndex(0);
            loadTable();
        });
        btnBatalkan.addActionListener(e -> batalkanPengajuan());

        masterTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int idx = masterTable.getSelectedRow();
                if (idx >= 0 && idx < riwayatList.size()) {
                    loadDetail(riwayatList.get(idx));
                }
            }
        });
    }

    private void loadTable() {
        try {
            riwayatList.clear();
            Integer userFilter = onlyOwnRequests ? currentUser.getIdUser() : null;
            riwayatList.addAll(pengajuanDAO.getAllPengajuan(
                    txtCari.getText(),
                    (String) cmbStatus.getSelectedItem(),
                    userFilter
            ));

            masterModel.setRowCount(0);
            int menunggu = 0;
            int aktif = 0;
            int selesai = 0;
            int ditolakBatal = 0;

            for (PengajuanPeminjaman p : riwayatList) {
                masterModel.addRow(new Object[]{
                        p.getIdPengajuan(),
                        p.getNamaPeminjam(),
                        p.getNamaKegiatan(),
                        p.getNamaOrganisasi(),
                        DateTimeUtil.format(p.getTanggalPengajuan()),
                        DateTimeUtil.format(p.getTanggalMulai()),
                        DateTimeUtil.format(p.getTanggalSelesai()),
                        p.getStatus(),
                        p.getNamaPetugas() == null ? "-" : p.getNamaPetugas()
                });
                switch (p.getStatus()) {
                    case "Diajukan", "Diproses" -> menunggu++;
                    case "Disetujui", "Dipinjam" -> aktif++;
                    case "Dikembalikan", "Selesai" -> selesai++;
                    default -> ditolakBatal++;
                }
            }

            lblSummary.setText(String.format(
                    "Ringkasan Laporan: Total = %d | Menunggu = %d | Disetujui/Dipinjam = %d | Dikembalikan/Selesai = %d | Ditolak/Dibatalkan = %d",
                    riwayatList.size(), menunggu, aktif, selesai, ditolakBatal
            ));

            selectedPengajuan = null;
            detailInvModel.setRowCount(0);
            detailRoomModel.setRowCount(0);
            txtInfoPengembalian.setText("Pilih salah satu pengajuan pada tabel untuk melihat detail sarana dan pengembalian.");
            btnBatalkan.setEnabled(false);
        } catch (SQLException ex) {
            UIStyle.showError(mainPanel, "Gagal memuat riwayat peminjaman: " + ex.getMessage());
        }
    }

    private void loadDetail(PengajuanPeminjaman p) {
        selectedPengajuan = p;
        btnBatalkan.setEnabled(onlyOwnRequests && ("Diajukan".equals(p.getStatus())
                || "Diproses".equals(p.getStatus())
                || "Disetujui".equals(p.getStatus())));
        try {
            detailInvModel.setRowCount(0);
            for (DetailPeminjamanInventaris d : pengajuanDAO.getDetailInventaris(p.getIdPengajuan())) {
                detailInvModel.addRow(new Object[]{
                        d.getNamaInventaris(),
                        d.getJumlah(),
                        d.getJumlahKembali(),
                        d.getKondisiKembali() == null ? "-" : d.getKondisiKembali()
                });
            }

            detailRoomModel.setRowCount(0);
            for (DetailPeminjamanRuangan r : pengajuanDAO.getDetailRuangan(p.getIdPengajuan())) {
                detailRoomModel.addRow(new Object[]{
                        r.getNamaRuangan(), r.getLokasiRuangan(), r.getKapasitas()
                });
            }

            StringBuilder info = new StringBuilder();
            info.append("No. Pengajuan : #").append(p.getIdPengajuan()).append("\n");
            info.append("Status        : ").append(p.getStatus()).append("\n");
            info.append("Tujuan        : ").append(p.getTujuan() == null || p.getTujuan().isBlank() ? "-" : p.getTujuan()).append("\n");
            info.append("Catatan       : ").append(p.getCatatan() == null || p.getCatatan().isBlank() ? "-" : p.getCatatan()).append("\n");

            Pengembalian pg = pengembalianDAO.getPengembalianByPengajuan(p.getIdPengajuan());
            info.append("\n--- Data Pengembalian ---\n");
            if (pg == null) {
                info.append("Belum ada catatan pengembalian.");
            } else {
                info.append("Tanggal Kembali : ").append(DateTimeUtil.format(pg.getTanggalKembali())).append("\n");
                info.append("Petugas Pencatat: ").append(pg.getNamaPetugas()).append("\n");
                info.append("Kondisi Umum    : ").append(pg.getStatusKondisi()).append("\n");
                info.append("Catatan Kembali : ").append(pg.getCatatan() == null || pg.getCatatan().isBlank() ? "-" : pg.getCatatan());
            }
            txtInfoPengembalian.setText(info.toString());
        } catch (SQLException ex) {
            UIStyle.showError(mainPanel, "Gagal memuat detail pengajuan: " + ex.getMessage());
        }
    }

    private void batalkanPengajuan() {
        if (selectedPengajuan == null) {
            return;
        }
        if (!UIStyle.confirm(mainPanel, "Yakin ingin membatalkan pengajuan #" + selectedPengajuan.getIdPengajuan() + "?")) {
            return;
        }
        try {
            pengajuanDAO.batalkanPengajuan(selectedPengajuan.getIdPengajuan(), currentUser.getIdUser());
            UIStyle.showInfo(mainPanel, "Pengajuan #" + selectedPengajuan.getIdPengajuan() + " berhasil dibatalkan.");
            loadTable();
        } catch (IllegalStateException | SQLException ex) {
            UIStyle.showError(mainPanel, ex.getMessage());
        }
    }

    @Override
    public void refreshData() {
        loadTable();
    }
}

