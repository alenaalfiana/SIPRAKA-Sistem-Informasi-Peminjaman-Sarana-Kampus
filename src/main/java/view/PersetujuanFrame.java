package view;

import dao.InventarisDAO;
import dao.PengajuanDAO;
import dao.RuanganDAO;
import model.DetailPeminjamanInventaris;
import model.DetailPeminjamanRuangan;
import model.PengajuanPeminjaman;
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
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Halaman Persetujuan Pengajuan Peminjaman (Petugas) dan Pemantauan Pengajuan (Admin).
 */
public class PersetujuanFrame extends JFrame implements Refreshable {

    private final User currentUser;
    private final boolean readOnlyMode;
    private final PengajuanDAO pengajuanDAO = new PengajuanDAO();
    private final InventarisDAO inventarisDAO = new InventarisDAO();
    private final RuanganDAO ruanganDAO = new RuanganDAO();

    private final List<PengajuanPeminjaman> pengajuanList = new ArrayList<>();
    private PengajuanPeminjaman selectedPengajuan = null;

    private JPanel mainPanel;
    private JTextField txtCari;
    private JComboBox<String> cmbStatus;
    private JTable masterTable;
    private DefaultTableModel masterModel;

    private DefaultTableModel detailInvModel;
    private DefaultTableModel detailRoomModel;
    private JTextArea txtTujuanInfo;
    private JTextArea txtCatatanPetugas;

    private JButton btnProses;
    private JButton btnSetujui;
    private JButton btnTolak;
    private JButton btnSerahkan;

    public PersetujuanFrame(User currentUser) {
        this(currentUser, false, true);
    }

    public PersetujuanFrame(User currentUser, boolean readOnlyMode, boolean standalone) {
        this.currentUser = currentUser;
        this.readOnlyMode = readOnlyMode;
        if (standalone) {
            setTitle(readOnlyMode ? "SIPRAKA - Daftar Seluruh Pengajuan" : "SIPRAKA - Persetujuan Peminjaman");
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
                readOnlyMode ? "Daftar Seluruh Pengajuan" : "Persetujuan & Penyerahan Peminjaman",
                readOnlyMode
                        ? "Pantau seluruh pengajuan peminjaman sarana kampus dan detail ketersediaannya."
                        : "Periksa ketersediaan sarana, setujui/tolak pengajuan, dan proses penyerahan barang/ruangan."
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

        // Panel atas: Filter + Tabel Pengajuan
        JPanel topCard = UIStyle.createCardPanel();
        topCard.setLayout(new BorderLayout(8, 8));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterBar.setBackground(UIStyle.CARD_BG);
        txtCari = new JTextField(20);
        UIStyle.styleTextField(txtCari);
        cmbStatus = new JComboBox<>(new String[]{
                "Semua", "Diajukan", "Diproses", "Disetujui", "Dipinjam", "Dikembalikan", "Selesai", "Ditolak", "Dibatalkan"
        });
        if (!readOnlyMode) {
            cmbStatus.setSelectedItem("Diajukan");
        }
        UIStyle.styleInput(cmbStatus);
        JButton btnFilter = UIStyle.createPrimaryButton("Filter");
        JButton btnReset = UIStyle.createSecondaryButton("Semua Status");

        filterBar.add(new JLabel("Cari:") {{ setFont(UIStyle.FONT_BODY_BOLD); }});
        filterBar.add(txtCari);
        filterBar.add(new JLabel("Status:") {{ setFont(UIStyle.FONT_BODY_BOLD); }});
        filterBar.add(cmbStatus);
        filterBar.add(btnFilter);
        filterBar.add(btnReset);
        topCard.add(filterBar, BorderLayout.NORTH);

        masterModel = new DefaultTableModel(
                new String[]{"ID", "Peminjam", "Kegiatan", "Organisasi", "Mulai", "Selesai", "Status", "Petugas"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        masterTable = new JTable(masterModel);
        UIStyle.styleTable(masterTable);
        masterTable.getColumnModel().getColumn(0).setMaxWidth(50);
        topCard.add(new JScrollPane(masterTable), BorderLayout.CENTER);

        // Panel bawah: Detail sarana + tindakan petugas
        JPanel detailCard = UIStyle.createCardPanel();
        detailCard.setLayout(new BorderLayout(10, 10));

        detailInvModel = new DefaultTableModel(
                new String[]{"ID Inv", "Nama Inventaris", "Diminta", "Stok Tersedia (Jadwal)", "Keterangan"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable detailInvTable = new JTable(detailInvModel);
        UIStyle.styleTable(detailInvTable);

        detailRoomModel = new DefaultTableModel(
                new String[]{"ID Ruang", "Nama Ruangan", "Lokasi", "Kapasitas", "Status Jadwal"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable detailRoomTable = new JTable(detailRoomModel);
        UIStyle.styleTable(detailRoomTable);

        JTabbedPane detailTabs = new JTabbedPane();
        detailTabs.setFont(UIStyle.FONT_BODY_BOLD);
        detailTabs.addTab("Detail Inventaris & Ketersediaan", new JScrollPane(detailInvTable));
        detailTabs.addTab("Detail Ruangan & Bentrok Jadwal", new JScrollPane(detailRoomTable));
        detailCard.add(detailTabs, BorderLayout.CENTER);

        JPanel rightAction = new JPanel(new GridBagLayout());
        rightAction.setBackground(UIStyle.CARD_BG);
        rightAction.setPreferredSize(new Dimension(370, 0));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        txtTujuanInfo = new JTextArea(2, 20);
        txtTujuanInfo.setEditable(false);
        txtTujuanInfo.setLineWrap(true);
        txtTujuanInfo.setWrapStyleWord(true);
        txtTujuanInfo.setFont(UIStyle.FONT_SMALL);
        txtTujuanInfo.setBackground(UIStyle.BG_LIGHT);

        txtCatatanPetugas = new JTextArea(3, 20);
        txtCatatanPetugas.setLineWrap(true);
        txtCatatanPetugas.setWrapStyleWord(true);
        txtCatatanPetugas.setFont(UIStyle.FONT_BODY);
        txtCatatanPetugas.setEditable(!readOnlyMode);

        JScrollPane spTujuan = new JScrollPane(txtTujuanInfo);
        spTujuan.setMinimumSize(new Dimension(200, 48));
        JScrollPane spCatatan = new JScrollPane(txtCatatanPetugas);
        spCatatan.setMinimumSize(new Dimension(200, 60));

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        rightAction.add(new JLabel("Tujuan Peminjaman:") {{ setFont(UIStyle.FONT_BODY_BOLD); }}, gbc);
        gbc.gridy = 1;
        gbc.weighty = 0.4;
        gbc.fill = GridBagConstraints.BOTH;
        rightAction.add(spTujuan, gbc);

        gbc.gridy = 2;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        rightAction.add(new JLabel("Catatan Petugas:") {{ setFont(UIStyle.FONT_BODY_BOLD); }}, gbc);
        gbc.gridy = 3;
        gbc.weighty = 0.6;
        gbc.fill = GridBagConstraints.BOTH;
        rightAction.add(spCatatan, gbc);

        JPanel btnPanel = new JPanel(new GridLayout(2, 2, 8, 8));
        btnPanel.setBackground(UIStyle.CARD_BG);
        btnProses = UIStyle.createWarningButton("Diproses");
        btnSetujui = UIStyle.createSuccessButton("Setujui");
        btnTolak = UIStyle.createDangerButton("Tolak");
        btnSerahkan = UIStyle.createPrimaryButton("Serahkan (Dipinjam)");

        if (!readOnlyMode) {
            btnPanel.add(btnProses);
            btnPanel.add(btnSetujui);
            btnPanel.add(btnTolak);
            btnPanel.add(btnSerahkan);
        }
        gbc.gridy = 4;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 4, 4, 4);
        rightAction.add(btnPanel, gbc);

        detailCard.add(rightAction, BorderLayout.EAST);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, topCard, detailCard);
        splitPane.setResizeWeight(0.45);
        mainPanel.add(splitPane, BorderLayout.CENTER);

        updateActionButtons();

        btnFilter.addActionListener(e -> loadMasterTable());
        txtCari.addActionListener(e -> loadMasterTable());
        cmbStatus.addActionListener(e -> loadMasterTable());
        btnReset.addActionListener(e -> {
            txtCari.setText("");
            cmbStatus.setSelectedItem("Semua");
            loadMasterTable();
        });

        masterTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int idx = masterTable.getSelectedRow();
                if (idx >= 0 && idx < pengajuanList.size()) {
                    loadDetails(pengajuanList.get(idx));
                }
            }
        });

        btnProses.addActionListener(e -> aksiProses());
        btnSetujui.addActionListener(e -> aksiSetujui());
        btnTolak.addActionListener(e -> aksiTolak());
        btnSerahkan.addActionListener(e -> aksiSerahkan());
    }

    private void loadMasterTable() {
        try {
            pengajuanList.clear();
            String kw = txtCari.getText();
            String st = (String) cmbStatus.getSelectedItem();
            pengajuanList.addAll(pengajuanDAO.getAllPengajuan(kw, st, null));
            masterModel.setRowCount(0);
            for (PengajuanPeminjaman p : pengajuanList) {
                masterModel.addRow(new Object[]{
                        p.getIdPengajuan(),
                        p.getNamaPeminjam(),
                        p.getNamaKegiatan(),
                        p.getNamaOrganisasi(),
                        DateTimeUtil.format(p.getTanggalMulai()),
                        DateTimeUtil.format(p.getTanggalSelesai()),
                        p.getStatus(),
                        p.getNamaPetugas() == null ? "-" : p.getNamaPetugas()
                });
            }
            selectedPengajuan = null;
            detailInvModel.setRowCount(0);
            detailRoomModel.setRowCount(0);
            txtTujuanInfo.setText("");
            txtCatatanPetugas.setText("");
            updateActionButtons();
        } catch (SQLException ex) {
            UIStyle.showError(mainPanel, "Gagal memuat daftar pengajuan: " + ex.getMessage());
        }
    }

    private void loadDetails(PengajuanPeminjaman p) {
        selectedPengajuan = p;
        txtTujuanInfo.setText(p.getTujuan() == null ? "-" : p.getTujuan());
        txtCatatanPetugas.setText(p.getCatatan() == null ? "" : p.getCatatan());
        updateActionButtons();

        try {
            detailInvModel.setRowCount(0);
            for (DetailPeminjamanInventaris d : pengajuanDAO.getDetailInventaris(p.getIdPengajuan())) {
                int tersedia = inventarisDAO.getStokTersedia(
                        d.getIdInventaris(), p.getTanggalMulai(), p.getTanggalSelesai(), p.getIdPengajuan());
                String ket = d.getJumlah() <= tersedia ? "Mencukupi" : "Stok Tidak Cukup!";
                detailInvModel.addRow(new Object[]{
                        d.getIdInventaris(), d.getNamaInventaris(), d.getJumlah(), tersedia, ket
                });
            }

            detailRoomModel.setRowCount(0);
            for (DetailPeminjamanRuangan r : pengajuanDAO.getDetailRuangan(p.getIdPengajuan())) {
                boolean ok = ruanganDAO.isRuanganTersedia(
                        r.getIdRuangan(), p.getTanggalMulai(), p.getTanggalSelesai(), p.getIdPengajuan());
                detailRoomModel.addRow(new Object[]{
                        r.getIdRuangan(), r.getNamaRuangan(), r.getLokasiRuangan(), r.getKapasitas(),
                        ok ? "Tersedia" : "Bentrok / Perbaikan!"
                });
            }
        } catch (SQLException ex) {
            UIStyle.showError(mainPanel, "Gagal memuat detail pengajuan: " + ex.getMessage());
        }
    }

    private void updateActionButtons() {
        if (readOnlyMode || selectedPengajuan == null) {
            btnProses.setEnabled(false);
            btnSetujui.setEnabled(false);
            btnTolak.setEnabled(false);
            btnSerahkan.setEnabled(false);
            return;
        }
        String st = selectedPengajuan.getStatus();
        btnProses.setEnabled("Diajukan".equals(st));
        btnSetujui.setEnabled("Diajukan".equals(st) || "Diproses".equals(st));
        btnTolak.setEnabled("Diajukan".equals(st) || "Diproses".equals(st));
        btnSerahkan.setEnabled("Disetujui".equals(st));
    }

    private void aksiProses() {
        if (selectedPengajuan == null) {
            return;
        }
        try {
            pengajuanDAO.tandaiDiproses(selectedPengajuan.getIdPengajuan(), currentUser.getIdUser(), txtCatatanPetugas.getText());
            UIStyle.showInfo(mainPanel, "Pengajuan #" + selectedPengajuan.getIdPengajuan() + " ditandai sedang Diproses.");
            loadMasterTable();
        } catch (IllegalStateException | SQLException ex) {
            UIStyle.showError(mainPanel, ex.getMessage());
        }
    }

    private void aksiSetujui() {
        if (selectedPengajuan == null) {
            return;
        }
        if (!UIStyle.confirm(mainPanel, "Setujui pengajuan #" + selectedPengajuan.getIdPengajuan() + "? Sistem akan memvalidasi ulang stok & bentrok jadwal.")) {
            return;
        }
        try {
            pengajuanDAO.setujuiPengajuan(selectedPengajuan.getIdPengajuan(), currentUser.getIdUser(), txtCatatanPetugas.getText());
            UIStyle.showInfo(mainPanel, "Pengajuan #" + selectedPengajuan.getIdPengajuan() + " berhasil DISETUJUI.");
            loadMasterTable();
        } catch (IllegalStateException | SQLException ex) {
            UIStyle.showError(mainPanel, ex.getMessage());
        }
    }

    private void aksiTolak() {
        if (selectedPengajuan == null) {
            return;
        }
        try {
            pengajuanDAO.tolakPengajuan(selectedPengajuan.getIdPengajuan(), currentUser.getIdUser(), txtCatatanPetugas.getText());
            UIStyle.showInfo(mainPanel, "Pengajuan #" + selectedPengajuan.getIdPengajuan() + " telah DITOLAK.");
            loadMasterTable();
        } catch (IllegalArgumentException | IllegalStateException | SQLException ex) {
            UIStyle.showError(mainPanel, ex.getMessage());
        }
    }

    private void aksiSerahkan() {
        if (selectedPengajuan == null) {
            return;
        }
        if (!UIStyle.confirm(mainPanel, "Proses penyerahan sarana untuk pengajuan #" + selectedPengajuan.getIdPengajuan() + " menjadi status Dipinjam?")) {
            return;
        }
        try {
            pengajuanDAO.serahkanSarana(selectedPengajuan.getIdPengajuan(), currentUser.getIdUser(), txtCatatanPetugas.getText());
            UIStyle.showInfo(mainPanel, "Status pengajuan #" + selectedPengajuan.getIdPengajuan() + " berubah menjadi DIPINJAM.");
            loadMasterTable();
        } catch (IllegalStateException | SQLException ex) {
            UIStyle.showError(mainPanel, ex.getMessage());
        }
    }

    @Override
    public void refreshData() {
        loadMasterTable();
    }
}

