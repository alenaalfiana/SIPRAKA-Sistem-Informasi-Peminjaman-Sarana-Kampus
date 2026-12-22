package view;

import dao.InventarisDAO;
import dao.KategoriDAO;
import model.Inventaris;
import model.KategoriSarana;
import model.User;
import util.Refreshable;
import util.UIStyle;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Halaman Manajemen Data Inventaris Kampus.
 */
public class aInventarisFrame extends JFrame implements Refreshable {

    private final User currentUser;
    private final InventarisDAO inventarisDAO = new InventarisDAO();
    private final KategoriDAO kategoriDAO = new KategoriDAO();
    private final List<Inventaris> inventarisList = new ArrayList<>();

    private JPanel mainPanel;
    private JTable table;
    private DefaultTableModel tableModel;

    private JTextField txtCari;
    private JComboBox<String> cmbFilterKondisi;
    private JComboBox<KategoriSarana> cmbKategori;
    private JTextField txtNama;
    private JSpinner spStok;
    private JComboBox<String> cmbKondisi;
    private JTextField txtLokasi;
    private JButton btnSimpan;
    private JButton btnHapus;

    private Integer selectedId = null;

    public InventarisFrame(User currentUser) {
        this.currentUser = currentUser;
        setTitle("SIPRAKA - Manajemen Inventaris");
        setSize(1060, 640);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        initContentPanel(true);
        setContentPane(mainPanel);
        refreshData();
    }

    public InventarisFrame(User currentUser, boolean standalone) {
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
                "Manajemen Inventaris",
                "Kelola data peralatan kampus, kategori, jumlah stok, kondisi, dan lokasi penyimpanan."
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

        JPanel formCard = UIStyle.createCardPanel();
        formCard.setLayout(new GridBagLayout());
        formCard.setPreferredSize(new Dimension(330, 0));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 4, 5, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel lblFormTitle = new JLabel("Form Data Inventaris");
        lblFormTitle.setFont(UIStyle.FONT_SUBTITLE);
        lblFormTitle.setForeground(UIStyle.NAVY_DARK);
        gbc.gridx = 0;
        gbc.gridy = 0;
        formCard.add(lblFormTitle, gbc);

        cmbKategori = new JComboBox<>();
        txtNama = new JTextField();
        spStok = new JSpinner(new SpinnerNumberModel(1, 0, 10000, 1));
        cmbKondisi = new JComboBox<>(new String[]{"Baik", "Rusak", "Perbaikan"});
        txtLokasi = new JTextField();

        UIStyle.styleInput(cmbKategori);
        UIStyle.styleTextField(txtNama);
        UIStyle.styleInput(spStok);
        UIStyle.styleInput(cmbKondisi);
        UIStyle.styleTextField(txtLokasi);

        int row = 1;
        row = addField(formCard, gbc, row, "Kategori", cmbKategori);
        row = addField(formCard, gbc, row, "Nama Inventaris", txtNama);
        row = addField(formCard, gbc, row, "Stok Total", spStok);
        row = addField(formCard, gbc, row, "Kondisi", cmbKondisi);
        row = addField(formCard, gbc, row, "Lokasi Penyimpanan", txtLokasi);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        btnRow.setBackground(UIStyle.CARD_BG);
        btnSimpan = UIStyle.createPrimaryButton("Simpan");
        JButton btnBatal = UIStyle.createSecondaryButton("Batal");
        btnHapus = UIStyle.createDangerButton("Hapus");
        btnHapus.setEnabled(false);
        btnRow.add(btnSimpan);
        btnRow.add(btnBatal);
        btnRow.add(btnHapus);

        gbc.gridy = row++;
        gbc.insets = new Insets(12, 0, 4, 0);
        formCard.add(btnRow, gbc);

        gbc.gridy = row;
        gbc.weighty = 1.0;
        formCard.add(new JPanel() {{ setOpaque(false); }}, gbc);

        mainPanel.add(formCard, BorderLayout.WEST);

        JPanel tableCard = UIStyle.createCardPanel();
        tableCard.setLayout(new BorderLayout(8, 8));

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBar.setBackground(UIStyle.CARD_BG);
        txtCari = new JTextField(18);
        UIStyle.styleTextField(txtCari);
        cmbFilterKondisi = new JComboBox<>(new String[]{"Semua", "Baik", "Rusak", "Perbaikan"});
        UIStyle.styleInput(cmbFilterKondisi);
        JButton btnCari = UIStyle.createPrimaryButton("Cari");
        JButton btnReset = UIStyle.createSecondaryButton("Reset");

        searchBar.add(new JLabel("Cari:") {{ setFont(UIStyle.FONT_BODY_BOLD); }});
        searchBar.add(txtCari);
        searchBar.add(new JLabel("Kondisi:") {{ setFont(UIStyle.FONT_BODY_BOLD); }});
        searchBar.add(cmbFilterKondisi);
        searchBar.add(btnCari);
        searchBar.add(btnReset);
        tableCard.add(searchBar, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(
                new String[]{"ID", "Kategori", "Nama Inventaris", "Stok", "Kondisi", "Lokasi Penyimpanan"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        table = new JTable(tableModel);
        UIStyle.styleTable(table);
        table.getColumnModel().getColumn(0).setMaxWidth(55);
        table.getColumnModel().getColumn(3).setMaxWidth(65);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);

        mainPanel.add(tableCard, BorderLayout.CENTER);

        btnSimpan.addActionListener(e -> simpanInventaris());
        btnBatal.addActionListener(e -> resetForm());
        btnHapus.addActionListener(e -> hapusInventaris());
        btnCari.addActionListener(e -> loadTable());
        txtCari.addActionListener(e -> loadTable());
        cmbFilterKondisi.addActionListener(e -> loadTable());
        btnReset.addActionListener(e -> {
            txtCari.setText("");
            cmbFilterKondisi.setSelectedIndex(0);
            refreshData();
        });

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int idx = table.getSelectedRow();
                if (idx >= 0 && idx < inventarisList.size()) {
                    fillForm(inventarisList.get(idx));
                }
            }
        });
    }

    private int addField(JPanel panel, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridy = row++;
        gbc.insets = new Insets(6, 4, 2, 4);
        JLabel lbl = new JLabel(label);
        lbl.setFont(UIStyle.FONT_BODY_BOLD);
        panel.add(lbl, gbc);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 4, 4, 4);
        panel.add(comp, gbc);
        return row;
    }

    private void loadKategoriCombo() {
        try {
            KategoriSarana currentSelection = (KategoriSarana) cmbKategori.getSelectedItem();
            cmbKategori.removeAllItems();
            List<KategoriSarana> kList = kategoriDAO.getAllKategori();
            for (KategoriSarana k : kList) {
                cmbKategori.addItem(k);
                if (currentSelection != null && currentSelection.getIdKategori() == k.getIdKategori()) {
                    cmbKategori.setSelectedItem(k);
                }
            }
        } catch (SQLException ex) {
            UIStyle.showError(mainPanel, "Gagal memuat daftar kategori: " + ex.getMessage());
        }
    }

    private void fillForm(Inventaris inv) {
        selectedId = inv.getIdInventaris();
        for (int i = 0; i < cmbKategori.getItemCount(); i++) {
            if (cmbKategori.getItemAt(i).getIdKategori() == inv.getIdKategori()) {
                cmbKategori.setSelectedIndex(i);
                break;
            }
        }
        txtNama.setText(inv.getNamaInventaris());
        spStok.setValue(inv.getStok());
        cmbKondisi.setSelectedItem(inv.getKondisi());
        txtLokasi.setText(inv.getLokasiPenyimpanan());
        btnSimpan.setText("Update");
        btnHapus.setEnabled(true);
    }

    private void resetForm() {
        selectedId = null;
        if (cmbKategori.getItemCount() > 0) {
            cmbKategori.setSelectedIndex(0);
        }
        txtNama.setText("");
        spStok.setValue(1);
        cmbKondisi.setSelectedIndex(0);
        txtLokasi.setText("");
        btnSimpan.setText("Simpan");
        btnHapus.setEnabled(false);
        table.clearSelection();
    }

    private void simpanInventaris() {
        KategoriSarana selectedCat = (KategoriSarana) cmbKategori.getSelectedItem();
        if (selectedCat == null) {
            UIStyle.showError(mainPanel, "Tambahkan minimal satu kategori sarana terlebih dahulu.");
            return;
        }
        Inventaris inv = new Inventaris(
                selectedId == null ? 0 : selectedId,
                selectedCat.getIdKategori(),
                txtNama.getText(),
                (Integer) spStok.getValue(),
                (String) cmbKondisi.getSelectedItem(),
                txtLokasi.getText()
        );
        try {
            if (selectedId == null) {
                inventarisDAO.insertInventaris(inv);
                UIStyle.showInfo(mainPanel, "Data inventaris berhasil ditambahkan.");
            } else {
                inventarisDAO.updateInventaris(inv);
                UIStyle.showInfo(mainPanel, "Data inventaris berhasil diperbarui.");
            }
            resetForm();
            loadTable();
        } catch (IllegalArgumentException | SQLException ex) {
            UIStyle.showError(mainPanel, ex.getMessage());
        }
    }

    private void hapusInventaris() {
        if (selectedId == null) {
            return;
        }
        if (!UIStyle.confirm(mainPanel, "Yakin ingin menghapus inventaris terpilih?")) {
            return;
        }
        try {
            inventarisDAO.deleteInventaris(selectedId);
            UIStyle.showInfo(mainPanel, "Inventaris berhasil dihapus.");
            resetForm();
            loadTable();
        } catch (IllegalStateException | SQLException ex) {
            UIStyle.showError(mainPanel, ex.getMessage());
        }
    }

    private void loadTable() {
        try {
            inventarisList.clear();
            String kw = txtCari.getText();
            String kond = (String) cmbFilterKondisi.getSelectedItem();
            inventarisList.addAll(inventarisDAO.searchInventaris(kw, null, kond));
            tableModel.setRowCount(0);
            for (Inventaris inv : inventarisList) {
                tableModel.addRow(new Object[]{
                        inv.getIdInventaris(),
                        inv.getNamaKategori(),
                        inv.getNamaInventaris(),
                        inv.getStok(),
                        inv.getKondisi(),
                        inv.getLokasiPenyimpanan()
                });
            }
        } catch (SQLException ex) {
            UIStyle.showError(mainPanel, "Gagal memuat data inventaris: " + ex.getMessage());
        }
    }

    @Override
    public void refreshData() {
        loadKategoriCombo();
        loadTable();
    }
}

