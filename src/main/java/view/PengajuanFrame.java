package view;

import dao.InventarisDAO;
import dao.PengajuanDAO;
import dao.RuanganDAO;
import model.DetailPeminjamanInventaris;
import model.DetailPeminjamanRuangan;
import model.Inventaris;
import model.PengajuanPeminjaman;
import model.Ruangan;
import model.User;
import util.DateTimeUtil;
import util.Refreshable;
import util.UIStyle;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Halaman Pengajuan Peminjaman (mendukung banyak inventaris & banyak ruangan dalam 1 pengajuan).
 */
public class PengajuanFrame extends JFrame implements Refreshable {

    private final User currentUser;
    private final InventarisDAO inventarisDAO = new InventarisDAO();
    private final RuanganDAO ruanganDAO = new RuanganDAO();
    private final PengajuanDAO pengajuanDAO = new PengajuanDAO();

    private final List<Inventaris> availInvList = new ArrayList<>();
    private final List<Integer> availInvStokList = new ArrayList<>();
    private final List<Ruangan> availRoomList = new ArrayList<>();
    private final List<Boolean> availRoomStatusList = new ArrayList<>();

    private final List<DetailPeminjamanInventaris> selectedItems = new ArrayList<>();
    private final List<DetailPeminjamanRuangan> selectedRooms = new ArrayList<>();

    private JPanel mainPanel;
    private JTextField txtKegiatan;
    private JTextField txtOrganisasi;
    private JTextArea txtTujuan;
    private JTextField txtCatatan;
    private JSpinner spMulai;
    private JSpinner spSelesai;

    private DefaultTableModel availInvModel;
    private JTable availInvTable;
    private JSpinner spJumlahPinjam;

    private DefaultTableModel availRoomModel;
    private JTable availRoomTable;

    private DefaultTableModel cartInvModel;
    private JTable cartInvTable;
    private DefaultTableModel cartRoomModel;
    private JTable cartRoomTable;

    public PengajuanFrame(User currentUser) {
        this.currentUser = currentUser;
        setTitle("SIPRAKA - Pengajuan Peminjaman");
        setSize(1160, 700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        initContentPanel(true);
        setContentPane(mainPanel);
        refreshData();
    }

    public PengajuanFrame(User currentUser, boolean standalone) {
        this.currentUser = currentUser;
        initContentPanel(standalone);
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
                "Pengajuan Peminjaman Sarana",
                "Pilih jadwal kegiatan lalu tambahkan satu atau lebih inventaris dan ruangan dalam satu pengajuan."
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

        // Panel kiri: Informasi Kegiatan & Jadwal
        JPanel formCard = UIStyle.createCardPanel();
        formCard.setLayout(new GridBagLayout());
        formCard.setPreferredSize(new Dimension(330, 0));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel lblTitle = new JLabel("Informasi Kegiatan");
        lblTitle.setFont(UIStyle.FONT_SUBTITLE);
        lblTitle.setForeground(UIStyle.NAVY_DARK);
        gbc.gridx = 0;
        gbc.gridy = 0;
        formCard.add(lblTitle, gbc);

        txtKegiatan = new JTextField();
        txtOrganisasi = new JTextField();
        txtTujuan = new JTextArea(3, 20);
        txtTujuan.setFont(UIStyle.FONT_BODY);
        txtTujuan.setLineWrap(true);
        txtTujuan.setWrapStyleWord(true);
        txtCatatan = new JTextField();
        spMulai = DateTimeUtil.createDateTimeSpinner(LocalDateTime.now().plusHours(1).withMinute(0));
        spSelesai = DateTimeUtil.createDateTimeSpinner(LocalDateTime.now().plusHours(4).withMinute(0));

        UIStyle.styleTextField(txtKegiatan);
        UIStyle.styleTextField(txtOrganisasi);
        UIStyle.styleTextField(txtCatatan);

        int r = 1;
        r = addField(formCard, gbc, r, "Nama Kegiatan *", txtKegiatan);
        r = addField(formCard, gbc, r, "Organisasi / Kepanitiaan", txtOrganisasi);
        r = addField(formCard, gbc, r, "Tujuan Peminjaman", new JScrollPane(txtTujuan));
        r = addField(formCard, gbc, r, "Tanggal & Jam Mulai *", spMulai);
        r = addField(formCard, gbc, r, "Tanggal & Jam Selesai *", spSelesai);
        r = addField(formCard, gbc, r, "Catatan Tambahan", txtCatatan);

        JButton btnCekJadwal = UIStyle.createPrimaryButton("Cek Ketersediaan Jadwal");
        gbc.gridy = r++;
        gbc.insets = new Insets(10, 4, 4, 4);
        formCard.add(btnCekJadwal, gbc);

        JPanel submitRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        submitRow.setBackground(UIStyle.CARD_BG);
        JButton btnAjukan = UIStyle.createSuccessButton("Kirim Pengajuan");
        JButton btnReset = UIStyle.createSecondaryButton("Reset");
        submitRow.add(btnAjukan);
        submitRow.add(btnReset);

        gbc.gridy = r++;
        gbc.insets = new Insets(8, 0, 4, 0);
        formCard.add(submitRow, gbc);

        gbc.gridy = r;
        gbc.weighty = 1.0;
        formCard.add(new JPanel() {{ setOpaque(false); }}, gbc);

        mainPanel.add(formCard, BorderLayout.WEST);

        // Panel kanan: Split atas (Sarana Tersedia) & bawah (Daftar Pilihan Pengajuan)
        JPanel topAvailCard = UIStyle.createCardPanel();
        topAvailCard.setLayout(new BorderLayout(8, 8));

        availInvModel = new DefaultTableModel(
                new String[]{"ID", "Nama Inventaris", "Kategori", "Stok Total", "Tersedia", "Kondisi"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        availInvTable = new JTable(availInvModel);
        UIStyle.styleTable(availInvTable);
        availInvTable.getColumnModel().getColumn(0).setMaxWidth(50);

        JPanel invAction = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        invAction.setBackground(UIStyle.CARD_BG);
        spJumlahPinjam = new JSpinner(new SpinnerNumberModel(1, 1, 1000, 1));
        UIStyle.styleInput(spJumlahPinjam);
        spJumlahPinjam.setPreferredSize(new Dimension(70, 28));
        JButton btnTambahInv = UIStyle.createPrimaryButton("+ Tambah Inventaris");
        invAction.add(new JLabel("Jumlah Pinjam:") {{ setFont(UIStyle.FONT_BODY_BOLD); }});
        invAction.add(spJumlahPinjam);
        invAction.add(btnTambahInv);

        JPanel invTabPanel = new JPanel(new BorderLayout(4, 4));
        invTabPanel.setBackground(UIStyle.CARD_BG);
        invTabPanel.add(new JScrollPane(availInvTable), BorderLayout.CENTER);
        invTabPanel.add(invAction, BorderLayout.SOUTH);

        availRoomModel = new DefaultTableModel(
                new String[]{"ID", "Nama Ruangan", "Kapasitas", "Lokasi", "Kondisi", "Ketersediaan"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        availRoomTable = new JTable(availRoomModel);
        UIStyle.styleTable(availRoomTable);
        availRoomTable.getColumnModel().getColumn(0).setMaxWidth(50);

        JPanel roomAction = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        roomAction.setBackground(UIStyle.CARD_BG);
        JButton btnTambahRoom = UIStyle.createPrimaryButton("+ Tambah Ruangan");
        roomAction.add(btnTambahRoom);

        JPanel roomTabPanel = new JPanel(new BorderLayout(4, 4));
        roomTabPanel.setBackground(UIStyle.CARD_BG);
        roomTabPanel.add(new JScrollPane(availRoomTable), BorderLayout.CENTER);
        roomTabPanel.add(roomAction, BorderLayout.SOUTH);

        JTabbedPane availTabs = new JTabbedPane();
        availTabs.setFont(UIStyle.FONT_BODY_BOLD);
        availTabs.addTab("Pilih Inventaris", invTabPanel);
        availTabs.addTab("Pilih Ruangan", roomTabPanel);
        topAvailCard.add(availTabs, BorderLayout.CENTER);

        // Keranjang pengajuan (bawah)
        JPanel bottomCartCard = UIStyle.createCardPanel();
        bottomCartCard.setLayout(new BorderLayout(8, 8));
        JLabel lblCartTitle = new JLabel("Sarana yang Akan Diajukan (Multi-Inventaris & Multi-Ruangan)");
        lblCartTitle.setFont(UIStyle.FONT_SUBTITLE);
        lblCartTitle.setForeground(UIStyle.NAVY_DARK);
        bottomCartCard.add(lblCartTitle, BorderLayout.NORTH);

        cartInvModel = new DefaultTableModel(new String[]{"ID Inv", "Nama Inventaris", "Jumlah"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        cartInvTable = new JTable(cartInvModel);
        UIStyle.styleTable(cartInvTable);

        cartRoomModel = new DefaultTableModel(new String[]{"ID Ruang", "Nama Ruangan", "Lokasi"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        cartRoomTable = new JTable(cartRoomModel);
        UIStyle.styleTable(cartRoomTable);

        JPanel cartInvWrap = new JPanel(new BorderLayout(4, 4));
        cartInvWrap.setBackground(UIStyle.CARD_BG);
        cartInvWrap.add(new JScrollPane(cartInvTable), BorderLayout.CENTER);
        JButton btnHapusInv = UIStyle.createDangerButton("Hapus Inventaris Terpilih");
        cartInvWrap.add(btnHapusInv, BorderLayout.SOUTH);

        JPanel cartRoomWrap = new JPanel(new BorderLayout(4, 4));
        cartRoomWrap.setBackground(UIStyle.CARD_BG);
        cartRoomWrap.add(new JScrollPane(cartRoomTable), BorderLayout.CENTER);
        JButton btnHapusRoom = UIStyle.createDangerButton("Hapus Ruangan Terpilih");
        cartRoomWrap.add(btnHapusRoom, BorderLayout.SOUTH);

        JSplitPane cartSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, cartInvWrap, cartRoomWrap);
        cartSplit.setResizeWeight(0.5);
        bottomCartCard.add(cartSplit, BorderLayout.CENTER);

        JSplitPane mainRightSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, topAvailCard, bottomCartCard);
        mainRightSplit.setResizeWeight(0.55);
        mainPanel.add(mainRightSplit, BorderLayout.CENTER);

        // Events
        btnCekJadwal.addActionListener(e -> loadAvailability());
        btnTambahInv.addActionListener(e -> tambahInventarisKeKeranjang());
        btnTambahRoom.addActionListener(e -> tambahRuanganKeKeranjang());
        btnHapusInv.addActionListener(e -> hapusInventarisDariKeranjang());
        btnHapusRoom.addActionListener(e -> hapusRuanganDariKeranjang());
        btnAjukan.addActionListener(e -> kirimPengajuan());
        btnReset.addActionListener(e -> resetForm());
    }

    private int addField(JPanel panel, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridy = row++;
        gbc.insets = new Insets(5, 4, 2, 4);
        JLabel lbl = new JLabel(label);
        lbl.setFont(UIStyle.FONT_BODY_BOLD);
        panel.add(lbl, gbc);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 4, 3, 4);
        panel.add(comp, gbc);
        return row;
    }

    private void loadAvailability() {
        LocalDateTime mulai = DateTimeUtil.fromSpinner(spMulai);
        LocalDateTime selesai = DateTimeUtil.fromSpinner(spSelesai);
        if (!selesai.isAfter(mulai)) {
            UIStyle.showError(mainPanel, "Tanggal & jam selesai harus lebih akhir daripada tanggal & jam mulai.");
            return;
        }
        try {
            availInvList.clear();
            availInvStokList.clear();
            availInvModel.setRowCount(0);
            for (Inventaris inv : inventarisDAO.getAllInventaris()) {
                int tersedia = inventarisDAO.getStokTersedia(inv.getIdInventaris(), mulai, selesai, null);
                availInvList.add(inv);
                availInvStokList.add(tersedia);
                availInvModel.addRow(new Object[]{
                        inv.getIdInventaris(),
                        inv.getNamaInventaris(),
                        inv.getNamaKategori(),
                        inv.getStok(),
                        "Baik".equalsIgnoreCase(inv.getKondisi()) ? tersedia : 0,
                        inv.getKondisi()
                });
            }

            availRoomList.clear();
            availRoomStatusList.clear();
            availRoomModel.setRowCount(0);
            for (Ruangan room : ruanganDAO.getAllRuangan()) {
                boolean ok = ruanganDAO.isRuanganTersedia(room.getIdRuangan(), mulai, selesai, null);
                availRoomList.add(room);
                availRoomStatusList.add(ok);
                String statusKet = !"Baik".equalsIgnoreCase(room.getKondisi())
                        ? "Tidak Tersedia (" + room.getKondisi() + ")"
                        : (ok ? "Tersedia" : "Bentrok Jadwal");
                availRoomModel.addRow(new Object[]{
                        room.getIdRuangan(),
                        room.getNamaRuangan(),
                        room.getKapasitas(),
                        room.getLokasi(),
                        room.getKondisi(),
                        statusKet
                });
            }
        } catch (SQLException ex) {
            UIStyle.showError(mainPanel, "Gagal memuat ketersediaan sarana: " + ex.getMessage());
        }
    }

    private void tambahInventarisKeKeranjang() {
        int row = availInvTable.getSelectedRow();
        if (row < 0) {
            UIStyle.showError(mainPanel, "Pilih inventaris pada tabel terlebih dahulu.");
            return;
        }
        Inventaris inv = availInvList.get(row);
        int tersedia = availInvStokList.get(row);
        int jumlah = (Integer) spJumlahPinjam.getValue();

        if (!"Baik".equalsIgnoreCase(inv.getKondisi())) {
            UIStyle.showError(mainPanel, "Inventaris dalam kondisi " + inv.getKondisi() + " tidak dapat dipinjam.");
            return;
        }
        if (jumlah <= 0) {
            UIStyle.showError(mainPanel, "Jumlah pinjam harus lebih dari 0.");
            return;
        }
        if (jumlah > tersedia) {
            UIStyle.showError(mainPanel, "Jumlah pinjam (" + jumlah + ") melebihi stok tersedia (" + tersedia + ").");
            return;
        }

        for (DetailPeminjamanInventaris existing : selectedItems) {
            if (existing.getIdInventaris() == inv.getIdInventaris()) {
                int total = existing.getJumlah() + jumlah;
                if (total > tersedia) {
                    UIStyle.showError(mainPanel, "Total jumlah untuk '" + inv.getNamaInventaris() + "' melebihi stok tersedia (" + tersedia + ").");
                    return;
                }
                existing.setJumlah(total);
                refreshCartTables();
                return;
            }
        }

        DetailPeminjamanInventaris detail = new DetailPeminjamanInventaris(inv.getIdInventaris(), inv.getNamaInventaris(), jumlah);
        selectedItems.add(detail);
        refreshCartTables();
    }

    private void tambahRuanganKeKeranjang() {
        int row = availRoomTable.getSelectedRow();
        if (row < 0) {
            UIStyle.showError(mainPanel, "Pilih ruangan pada tabel terlebih dahulu.");
            return;
        }
        Ruangan room = availRoomList.get(row);
        boolean ok = availRoomStatusList.get(row);
        if (!ok) {
            UIStyle.showError(mainPanel, "Ruangan '" + room.getNamaRuangan() + "' tidak tersedia pada jadwal yang dipilih.");
            return;
        }
        for (DetailPeminjamanRuangan existing : selectedRooms) {
            if (existing.getIdRuangan() == room.getIdRuangan()) {
                UIStyle.showError(mainPanel, "Ruangan '" + room.getNamaRuangan() + "' sudah ada di daftar pengajuan.");
                return;
            }
        }
        selectedRooms.add(new DetailPeminjamanRuangan(room.getIdRuangan(), room.getNamaRuangan(), room.getLokasi(), room.getKapasitas()));
        refreshCartTables();
    }

    private void hapusInventarisDariKeranjang() {
        int row = cartInvTable.getSelectedRow();
        if (row >= 0 && row < selectedItems.size()) {
            selectedItems.remove(row);
            refreshCartTables();
        }
    }

    private void hapusRuanganDariKeranjang() {
        int row = cartRoomTable.getSelectedRow();
        if (row >= 0 && row < selectedRooms.size()) {
            selectedRooms.remove(row);
            refreshCartTables();
        }
    }

    private void refreshCartTables() {
        cartInvModel.setRowCount(0);
        for (DetailPeminjamanInventaris d : selectedItems) {
            cartInvModel.addRow(new Object[]{d.getIdInventaris(), d.getNamaInventaris(), d.getJumlah()});
        }
        cartRoomModel.setRowCount(0);
        for (DetailPeminjamanRuangan r : selectedRooms) {
            cartRoomModel.addRow(new Object[]{r.getIdRuangan(), r.getNamaRuangan(), r.getLokasiRuangan()});
        }
    }

    private void kirimPengajuan() {
        PengajuanPeminjaman p = new PengajuanPeminjaman();
        p.setIdUser(currentUser.getIdUser());
        p.setNamaKegiatan(txtKegiatan.getText());
        p.setNamaOrganisasi(txtOrganisasi.getText());
        p.setTujuan(txtTujuan.getText());
        p.setTanggalMulai(DateTimeUtil.fromSpinner(spMulai));
        p.setTanggalSelesai(DateTimeUtil.fromSpinner(spSelesai));
        p.setCatatan(txtCatatan.getText());

        try {
            int newId = pengajuanDAO.createPengajuan(p, selectedItems, selectedRooms);
            UIStyle.showInfo(mainPanel, "Pengajuan peminjaman berhasil dikirim dengan No. Pengajuan #" + newId + " (Status: Diajukan).");
            resetForm();
        } catch (IllegalArgumentException | IllegalStateException | SQLException ex) {
            UIStyle.showError(mainPanel, ex.getMessage());
        }
    }

    private void resetForm() {
        txtKegiatan.setText("");
        txtOrganisasi.setText("");
        txtTujuan.setText("");
        txtCatatan.setText("");
        DateTimeUtil.setSpinner(spMulai, LocalDateTime.now().plusHours(1).withMinute(0));
        DateTimeUtil.setSpinner(spSelesai, LocalDateTime.now().plusHours(4).withMinute(0));
        selectedItems.clear();
        selectedRooms.clear();
        refreshCartTables();
        loadAvailability();
    }

    @Override
    public void refreshData() {
        loadAvailability();
    }
}

