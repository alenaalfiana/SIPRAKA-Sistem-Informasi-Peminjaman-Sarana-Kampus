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
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Halaman Proses Pengembalian dan Pencatatan Kondisi Sarana (Petugas).
 */
public class PengembalianFrame extends JFrame implements Refreshable {

    private final User currentUser;
    private final PengajuanDAO pengajuanDAO = new PengajuanDAO();
    private final PengembalianDAO pengembalianDAO = new PengembalianDAO();

    private final List<PengajuanPeminjaman> pinjamList = new ArrayList<>();
    private final List<DetailPeminjamanInventaris> currentInvDetails = new ArrayList<>();
    private PengajuanPeminjaman selectedPengajuan = null;

    private JPanel mainPanel;
    private JComboBox<String> cmbFilter;
    private JTable masterTable;
    private DefaultTableModel masterModel;

    private JTable invDetailTable;
    private DefaultTableModel invDetailModel;
    private JLabel lblRuanganInfo;

    private JSpinner spTanggalKembali;
    private JComboBox<String> cmbStatusKondisi;
    private JTextArea txtCatatan;
    private JCheckBox chkLangsungSelesai;
    private JButton btnProsesKembali;
    private JButton btnSelesaikan;

    public PengembalianFrame(User currentUser) {
        this(currentUser, true);
    }

    public PengembalianFrame(User currentUser, boolean standalone) {
        this.currentUser = currentUser;
        if (standalone) {
            setTitle("SIPRAKA - Proses Pengembalian Sarana");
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
                "Pengembalian Sarana",
                "Catat pengembalian barang, jumlah yang kembali, serta kondisi sarana setelah digunakan."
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

        // Atas: daftar peminjaman aktif
        JPanel topCard = UIStyle.createCardPanel();
        topCard.setLayout(new BorderLayout(8, 8));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterBar.setBackground(UIStyle.CARD_BG);
        cmbFilter = new JComboBox<>(new String[]{"Dipinjam", "Dikembalikan"});
        UIStyle.styleInput(cmbFilter);
        JButton btnMuat = UIStyle.createPrimaryButton("Refresh");
        filterBar.add(new JLabel("Tampilkan Status:") {{ setFont(UIStyle.FONT_BODY_BOLD); }});
        filterBar.add(cmbFilter);
        filterBar.add(btnMuat);
        topCard.add(filterBar, BorderLayout.NORTH);

        masterModel = new DefaultTableModel(
                new String[]{"ID", "Peminjam", "Kegiatan", "Organisasi", "Mulai", "Selesai", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        masterTable = new JTable(masterModel);
        UIStyle.styleTable(masterTable);
        masterTable.getColumnModel().getColumn(0).setMaxWidth(50);
        topCard.add(new JScrollPane(masterTable), BorderLayout.CENTER);

        // Bawah: Checklist inventaris kembali + Form pengembalian
        JPanel bottomCard = UIStyle.createCardPanel();
        bottomCard.setLayout(new BorderLayout(10, 10));

        JPanel leftInvPanel = new JPanel(new BorderLayout(6, 6));
        leftInvPanel.setBackground(UIStyle.CARD_BG);
        JLabel lblInvTitle = new JLabel("Kondisi & Jumlah Pengembalian Inventaris (Klik kolom Jumlah Kembali / Kondisi)");
        lblInvTitle.setFont(UIStyle.FONT_BODY_BOLD);
        lblInvTitle.setForeground(UIStyle.NAVY_DARK);
        leftInvPanel.add(lblInvTitle, BorderLayout.NORTH);

        invDetailModel = new DefaultTableModel(
                new String[]{"ID Detail", "Nama Inventaris", "Dipinjam", "Jumlah Kembali", "Kondisi Kembali"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return selectedPengajuan != null && "Dipinjam".equals(selectedPengajuan.getStatus()) && (c == 3 || c == 4);
            }
        };
        invDetailTable = new JTable(invDetailModel);
        UIStyle.styleTable(invDetailTable);
        invDetailTable.getColumnModel().getColumn(0).setMaxWidth(65);
        invDetailTable.getColumnModel().getColumn(2).setMaxWidth(75);
        invDetailTable.getColumnModel().getColumn(4).setCellEditor(
                new DefaultCellEditor(new JComboBox<>(new String[]{"Baik", "Rusak", "Perbaikan"}))
        );

        leftInvPanel.add(new JScrollPane(invDetailTable), BorderLayout.CENTER);

        lblRuanganInfo = new JLabel("Ruangan digunakan: -");
        lblRuanganInfo.setFont(UIStyle.FONT_SMALL);
        lblRuanganInfo.setForeground(UIStyle.TEXT_MUTED);
        leftInvPanel.add(lblRuanganInfo, BorderLayout.SOUTH);

        bottomCard.add(leftInvPanel, BorderLayout.CENTER);

        // Kanan: Form catatan pengembalian
        JPanel rightForm = new JPanel(new GridBagLayout());
        rightForm.setBackground(UIStyle.CARD_BG);
        rightForm.setPreferredSize(new Dimension(350, 0));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        spTanggalKembali = DateTimeUtil.createDateTimeSpinner(LocalDateTime.now());
        cmbStatusKondisi = new JComboBox<>(new String[]{"Baik", "Ada Kerusakan", "Kurang Lengkap"});
        UIStyle.styleInput(cmbStatusKondisi);
        txtCatatan = new JTextArea(3, 20);
        txtCatatan.setFont(UIStyle.FONT_BODY);
        txtCatatan.setLineWrap(true);
        txtCatatan.setWrapStyleWord(true);
        chkLangsungSelesai = new JCheckBox("Langsung tandai status Selesai");
        chkLangsungSelesai.setBackground(UIStyle.CARD_BG);
        chkLangsungSelesai.setFont(UIStyle.FONT_SMALL);

        gbc.gridx = 0;
        gbc.gridy = 0;
        rightForm.add(new JLabel("Tanggal Pengembalian:") {{ setFont(UIStyle.FONT_BODY_BOLD); }}, gbc);
        gbc.gridy = 1;
        rightForm.add(spTanggalKembali, gbc);

        gbc.gridy = 2;
        rightForm.add(new JLabel("Status Kondisi Umum:") {{ setFont(UIStyle.FONT_BODY_BOLD); }}, gbc);
        gbc.gridy = 3;
        rightForm.add(cmbStatusKondisi, gbc);

        gbc.gridy = 4;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        rightForm.add(new JLabel("Catatan Pengembalian:") {{ setFont(UIStyle.FONT_BODY_BOLD); }}, gbc);
        gbc.gridy = 5;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        rightForm.add(new JScrollPane(txtCatatan), gbc);

        gbc.gridy = 6;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        rightForm.add(chkLangsungSelesai, gbc);

        JPanel btnRow = new JPanel(new GridLayout(1, 2, 8, 0));
        btnRow.setBackground(UIStyle.CARD_BG);
        btnProsesKembali = UIStyle.createSuccessButton("Proses Pengembalian");
        btnSelesaikan = UIStyle.createPrimaryButton("Tandai Selesai");
        btnRow.add(btnProsesKembali);
        btnRow.add(btnSelesaikan);

        gbc.gridy = 7;
        gbc.insets = new Insets(8, 4, 4, 4);
        rightForm.add(btnRow, gbc);

        bottomCard.add(rightForm, BorderLayout.EAST);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, topCard, bottomCard);
        splitPane.setResizeWeight(0.45);
        mainPanel.add(splitPane, BorderLayout.CENTER);

        updateButtons();

        cmbFilter.addActionListener(e -> loadTable());
        btnMuat.addActionListener(e -> loadTable());
        masterTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = masterTable.getSelectedRow();
                if (row >= 0 && row < pinjamList.size()) {
                    loadDetail(pinjamList.get(row));
                }
            }
        });
        btnProsesKembali.addActionListener(e -> prosesPengembalian());
        btnSelesaikan.addActionListener(e -> tandaiSelesai());
    }

    private void loadTable() {
        try {
            pinjamList.clear();
            String status = (String) cmbFilter.getSelectedItem();
            pinjamList.addAll(pengajuanDAO.getAllPengajuan("", status, null));
            masterModel.setRowCount(0);
            for (PengajuanPeminjaman p : pinjamList) {
                masterModel.addRow(new Object[]{
                        p.getIdPengajuan(),
                        p.getNamaPeminjam(),
                        p.getNamaKegiatan(),
                        p.getNamaOrganisasi(),
                        DateTimeUtil.format(p.getTanggalMulai()),
                        DateTimeUtil.format(p.getTanggalSelesai()),
                        p.getStatus()
                });
            }
            selectedPengajuan = null;
            currentInvDetails.clear();
            invDetailModel.setRowCount(0);
            lblRuanganInfo.setText("Ruangan digunakan: -");
            txtCatatan.setText("");
            DateTimeUtil.setSpinner(spTanggalKembali, LocalDateTime.now());
            updateButtons();
        } catch (SQLException ex) {
            UIStyle.showError(mainPanel, "Gagal memuat data pengembalian: " + ex.getMessage());
        }
    }

    private void loadDetail(PengajuanPeminjaman p) {
        selectedPengajuan = p;
        updateButtons();
        try {
            currentInvDetails.clear();
            currentInvDetails.addAll(pengajuanDAO.getDetailInventaris(p.getIdPengajuan()));
            invDetailModel.setRowCount(0);
            for (DetailPeminjamanInventaris d : currentInvDetails) {
                int defaultKembali = "Dipinjam".equals(p.getStatus()) ? d.getJumlah() : d.getJumlahKembali();
                String defaultKondisi = "Dipinjam".equals(p.getStatus()) ? "Baik"
                        : (d.getKondisiKembali() == null ? "-" : d.getKondisiKembali());
                invDetailModel.addRow(new Object[]{
                        d.getIdDetailInventaris(),
                        d.getNamaInventaris(),
                        d.getJumlah(),
                        defaultKembali,
                        defaultKondisi
                });
            }

            List<DetailPeminjamanRuangan> rooms = pengajuanDAO.getDetailRuangan(p.getIdPengajuan());
            if (rooms.isEmpty()) {
                lblRuanganInfo.setText("Ruangan digunakan: (Tidak ada ruangan)");
            } else {
                StringBuilder sb = new StringBuilder("Ruangan digunakan: ");
                for (int i = 0; i < rooms.size(); i++) {
                    if (i > 0) sb.append(", ");
                    sb.append(rooms.get(i).getNamaRuangan());
                }
                lblRuanganInfo.setText(sb.toString());
            }
        } catch (SQLException ex) {
            UIStyle.showError(mainPanel, "Gagal memuat detail sarana: " + ex.getMessage());
        }
    }

    private void updateButtons() {
        if (selectedPengajuan == null) {
            btnProsesKembali.setEnabled(false);
            btnSelesaikan.setEnabled(false);
            return;
        }
        btnProsesKembali.setEnabled("Dipinjam".equals(selectedPengajuan.getStatus()));
        btnSelesaikan.setEnabled("Dikembalikan".equals(selectedPengajuan.getStatus()));
    }

    private void prosesPengembalian() {
        if (selectedPengajuan == null) {
            return;
        }
        if (invDetailTable.isEditing()) {
            invDetailTable.getCellEditor().stopCellEditing();
        }

        try {
            for (int i = 0; i < currentInvDetails.size(); i++) {
                DetailPeminjamanInventaris d = currentInvDetails.get(i);
                Object valJumlah = invDetailModel.getValueAt(i, 3);
                Object valKondisi = invDetailModel.getValueAt(i, 4);
                int jumlahKembali = Integer.parseInt(String.valueOf(valJumlah).trim());
                d.setJumlahKembali(jumlahKembali);
                d.setKondisiKembali(String.valueOf(valKondisi));
            }

            Pengembalian pg = new Pengembalian();
            pg.setIdPengajuan(selectedPengajuan.getIdPengajuan());
            pg.setIdPetugas(currentUser.getIdUser());
            pg.setTanggalKembali(DateTimeUtil.fromSpinner(spTanggalKembali));
            pg.setStatusKondisi((String) cmbStatusKondisi.getSelectedItem());
            pg.setCatatan(txtCatatan.getText());

            boolean langsungSelesai = chkLangsungSelesai.isSelected();
            pengembalianDAO.prosesPengembalian(pg, currentInvDetails, langsungSelesai);
            UIStyle.showInfo(mainPanel, "Pengembalian pengajuan #" + selectedPengajuan.getIdPengajuan()
                    + " berhasil dicatat (Status: " + (langsungSelesai ? "Selesai" : "Dikembalikan") + ").");
            loadTable();
        } catch (NumberFormatException ex) {
            UIStyle.showError(mainPanel, "Jumlah kembali harus berupa angka bulat yang valid.");
        } catch (IllegalArgumentException | IllegalStateException | SQLException ex) {
            UIStyle.showError(mainPanel, ex.getMessage());
        }
    }

    private void tandaiSelesai() {
        if (selectedPengajuan == null) {
            return;
        }
        if (!UIStyle.confirm(mainPanel, "Tandai pengajuan #" + selectedPengajuan.getIdPengajuan() + " sebagai Selesai?")) {
            return;
        }
        try {
            pengembalianDAO.selesaikanPengajuan(selectedPengajuan.getIdPengajuan());
            UIStyle.showInfo(mainPanel, "Pengajuan #" + selectedPengajuan.getIdPengajuan() + " telah berstatus Selesai.");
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

