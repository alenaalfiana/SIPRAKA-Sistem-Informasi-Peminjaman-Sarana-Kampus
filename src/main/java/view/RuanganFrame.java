package view;

import dao.RuanganDAO;
import model.Ruangan;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Halaman Manajemen Data Ruangan Kampus.
 */
public class RuanganFrame extends JFrame implements Refreshable {

    private final User currentUser;
    private final RuanganDAO ruanganDAO = new RuanganDAO();
    private final List<Ruangan> ruanganList = new ArrayList<>();

    private JPanel mainPanel;
    private JTable table;
    private DefaultTableModel tableModel;

    private JTextField txtCari;
    private JComboBox<String> cmbFilterKondisi;
    private JTextField txtNama;
    private JSpinner spKapasitas;
    private JTextArea txtFasilitas;
    private JComboBox<String> cmbKondisi;
    private JTextField txtLokasi;
    private JButton btnSimpan;
    private JButton btnHapus;

    private Integer selectedId = null;

    public RuanganFrame(User currentUser) {
        this.currentUser = currentUser;
        setTitle("SIPRAKA - Manajemen Ruangan");
        setSize(1060, 640);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        initContentPanel(true);
        setContentPane(mainPanel);
        refreshData();
    }

    public RuanganFrame(User currentUser, boolean standalone) {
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
                "Manajemen Ruangan",
                "Kelola data ruangan kampus, kapasitas peserta, fasilitas, kondisi, dan lokasi."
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

        JLabel lblFormTitle = new JLabel("Form Data Ruangan");
        lblFormTitle.setFont(UIStyle.FONT_SUBTITLE);
        lblFormTitle.setForeground(UIStyle.NAVY_DARK);
        gbc.gridx = 0;
        gbc.gridy = 0;
        formCard.add(lblFormTitle, gbc);

        txtNama = new JTextField();
        spKapasitas = new JSpinner(new SpinnerNumberModel(30, 0, 5000, 5));
        txtFasilitas = new JTextArea(3, 20);
        txtFasilitas.setFont(UIStyle.FONT_BODY);
        txtFasilitas.setLineWrap(true);
        txtFasilitas.setWrapStyleWord(true);
        cmbKondisi = new JComboBox<>(new String[]{"Baik", "Perbaikan"});
        txtLokasi = new JTextField();

        UIStyle.styleTextField(txtNama);
        UIStyle.styleInput(spKapasitas);
        UIStyle.styleInput(cmbKondisi);
        UIStyle.styleTextField(txtLokasi);

        int row = 1;
        row = addField(formCard, gbc, row, "Nama Ruangan", txtNama);
        row = addField(formCard, gbc, row, "Kapasitas (Orang)", spKapasitas);
        row = addField(formCard, gbc, row, "Fasilitas", new JScrollPane(txtFasilitas));
        row = addField(formCard, gbc, row, "Kondisi", cmbKondisi);
        row = addField(formCard, gbc, row, "Lokasi", txtLokasi);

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
        cmbFilterKondisi = new JComboBox<>(new String[]{"Semua", "Baik", "Perbaikan"});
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
                new String[]{"ID", "Nama Ruangan", "Kapasitas", "Fasilitas", "Kondisi", "Lokasi"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        table = new JTable(tableModel);
        UIStyle.styleTable(table);
        table.getColumnModel().getColumn(0).setMaxWidth(55);
        table.getColumnModel().getColumn(2).setMaxWidth(85);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);

        mainPanel.add(tableCard, BorderLayout.CENTER);

        btnSimpan.addActionListener(e -> simpanRuangan());
        btnBatal.addActionListener(e -> resetForm());
        btnHapus.addActionListener(e -> hapusRuangan());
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
                if (idx >= 0 && idx < ruanganList.size()) {
                    fillForm(ruanganList.get(idx));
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

    private void fillForm(Ruangan r) {
        selectedId = r.getIdRuangan();
        txtNama.setText(r.getNamaRuangan());
        spKapasitas.setValue(r.getKapasitas());
        txtFasilitas.setText(r.getFasilitas());
        cmbKondisi.setSelectedItem(r.getKondisi());
        txtLokasi.setText(r.getLokasi());
        btnSimpan.setText("Update");
        btnHapus.setEnabled(true);
    }

    private void resetForm() {
        selectedId = null;
        txtNama.setText("");
        spKapasitas.setValue(30);
        txtFasilitas.setText("");
        cmbKondisi.setSelectedIndex(0);
        txtLokasi.setText("");
        btnSimpan.setText("Simpan");
        btnHapus.setEnabled(false);
        table.clearSelection();
    }

    private void simpanRuangan() {
        Ruangan r = new Ruangan(
                selectedId == null ? 0 : selectedId,
                txtNama.getText(),
                (Integer) spKapasitas.getValue(),
                txtFasilitas.getText(),
                (String) cmbKondisi.getSelectedItem(),
                txtLokasi.getText()
        );
        try {
            if (selectedId == null) {
                ruanganDAO.insertRuangan(r);
                UIStyle.showInfo(mainPanel, "Data ruangan berhasil ditambahkan.");
            } else {
                ruanganDAO.updateRuangan(r);
                UIStyle.showInfo(mainPanel, "Data ruangan berhasil diperbarui.");
            }
            resetForm();
            loadTable();
        } catch (IllegalArgumentException | SQLException ex) {
            UIStyle.showError(mainPanel, ex.getMessage());
        }
    }

    private void hapusRuangan() {
        if (selectedId == null) {
            return;
        }
        if (!UIStyle.confirm(mainPanel, "Yakin ingin menghapus ruangan terpilih?")) {
            return;
        }
        try {
            ruanganDAO.deleteRuangan(selectedId);
            UIStyle.showInfo(mainPanel, "Ruangan berhasil dihapus.");
            resetForm();
            loadTable();
        } catch (IllegalStateException | SQLException ex) {
            UIStyle.showError(mainPanel, ex.getMessage());
        }
    }

    private void loadTable() {
        try {
            ruanganList.clear();
            ruanganList.addAll(ruanganDAO.searchRuangan(txtCari.getText(), (String) cmbFilterKondisi.getSelectedItem()));
            tableModel.setRowCount(0);
            for (Ruangan r : ruanganList) {
                tableModel.addRow(new Object[]{
                        r.getIdRuangan(),
                        r.getNamaRuangan(),
                        r.getKapasitas(),
                        r.getFasilitas(),
                        r.getKondisi(),
                        r.getLokasi()
                });
            }
        } catch (SQLException ex) {
            UIStyle.showError(mainPanel, "Gagal memuat data ruangan: " + ex.getMessage());
        }
    }

    @Override
    public void refreshData() {
        loadTable();
    }
}

