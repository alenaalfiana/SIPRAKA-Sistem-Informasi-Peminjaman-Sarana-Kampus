package view;

import dao.KategoriDAO;
import model.KategoriSarana;
import model.User;
import util.Refreshable;
import util.UIStyle;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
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
 * Halaman Manajemen Kategori Sarana.
 */
public class KategoriFrame extends JFrame implements Refreshable {

    private final User currentUser;
    private final KategoriDAO kategoriDAO = new KategoriDAO();
    private final List<KategoriSarana> kategoriList = new ArrayList<>();

    private JPanel mainPanel;
    private JTable table;
    private DefaultTableModel tableModel;

    private JTextField txtCari;
    private JTextField txtNama;
    private JTextArea txtDeskripsi;
    private JButton btnSimpan;
    private JButton btnHapus;

    private Integer selectedKategoriId = null;

    public KategoriFrame(User currentUser) {
        this.currentUser = currentUser;
        setTitle("SIPRAKA - Manajemen Kategori");
        setSize(980, 580);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        initContentPanel(true);
        setContentPane(mainPanel);
        refreshData();
    }

    public KategoriFrame(User currentUser, boolean standalone) {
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
                "Manajemen Kategori Sarana",
                "Kelola pengelompokan kategori untuk data inventaris kampus."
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
        formCard.setPreferredSize(new Dimension(320, 0));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel lblFormTitle = new JLabel("Form Kategori Sarana");
        lblFormTitle.setFont(UIStyle.FONT_SUBTITLE);
        lblFormTitle.setForeground(UIStyle.NAVY_DARK);
        gbc.gridx = 0;
        gbc.gridy = 0;
        formCard.add(lblFormTitle, gbc);

        txtNama = new JTextField();
        UIStyle.styleTextField(txtNama);
        txtDeskripsi = new JTextArea(4, 20);
        txtDeskripsi.setFont(UIStyle.FONT_BODY);
        txtDeskripsi.setLineWrap(true);
        txtDeskripsi.setWrapStyleWord(true);

        gbc.gridy = 1;
        formCard.add(new JLabel("Nama Kategori") {{ setFont(UIStyle.FONT_BODY_BOLD); }}, gbc);
        gbc.gridy = 2;
        formCard.add(txtNama, gbc);

        gbc.gridy = 3;
        formCard.add(new JLabel("Deskripsi") {{ setFont(UIStyle.FONT_BODY_BOLD); }}, gbc);
        gbc.gridy = 4;
        formCard.add(new JScrollPane(txtDeskripsi), gbc);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        btnRow.setBackground(UIStyle.CARD_BG);
        btnSimpan = UIStyle.createPrimaryButton("Simpan");
        JButton btnBatal = UIStyle.createSecondaryButton("Batal");
        btnHapus = UIStyle.createDangerButton("Hapus");
        btnHapus.setEnabled(false);

        btnRow.add(btnSimpan);
        btnRow.add(btnBatal);
        btnRow.add(btnHapus);

        gbc.gridy = 5;
        formCard.add(btnRow, gbc);

        gbc.gridy = 6;
        gbc.weighty = 1.0;
        formCard.add(new JPanel() {{ setOpaque(false); }}, gbc);

        mainPanel.add(formCard, BorderLayout.WEST);

        JPanel tableCard = UIStyle.createCardPanel();
        tableCard.setLayout(new BorderLayout(8, 8));

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBar.setBackground(UIStyle.CARD_BG);
        txtCari = new JTextField(22);
        UIStyle.styleTextField(txtCari);
        JButton btnCari = UIStyle.createPrimaryButton("Cari");
        JButton btnRefresh = UIStyle.createSecondaryButton("Reset");
        searchBar.add(new JLabel("Pencarian:") {{ setFont(UIStyle.FONT_BODY_BOLD); }});
        searchBar.add(txtCari);
        searchBar.add(btnCari);
        searchBar.add(btnRefresh);
        tableCard.add(searchBar, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(new String[]{"ID", "Nama Kategori", "Deskripsi"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        table = new JTable(tableModel);
        UIStyle.styleTable(table);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);

        mainPanel.add(tableCard, BorderLayout.CENTER);

        btnSimpan.addActionListener(e -> simpanKategori());
        btnBatal.addActionListener(e -> resetForm());
        btnHapus.addActionListener(e -> hapusKategori());
        btnCari.addActionListener(e -> loadTable(txtCari.getText()));
        txtCari.addActionListener(e -> loadTable(txtCari.getText()));
        btnRefresh.addActionListener(e -> {
            txtCari.setText("");
            refreshData();
        });

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int selected = table.getSelectedRow();
                if (selected >= 0 && selected < kategoriList.size()) {
                    fillForm(kategoriList.get(selected));
                }
            }
        });
    }

    private void fillForm(KategoriSarana k) {
        selectedKategoriId = k.getIdKategori();
        txtNama.setText(k.getNamaKategori());
        txtDeskripsi.setText(k.getDeskripsi());
        btnSimpan.setText("Update");
        btnHapus.setEnabled(true);
    }

    private void resetForm() {
        selectedKategoriId = null;
        txtNama.setText("");
        txtDeskripsi.setText("");
        btnSimpan.setText("Simpan");
        btnHapus.setEnabled(false);
        table.clearSelection();
    }

    private void simpanKategori() {
        KategoriSarana k = new KategoriSarana(
                selectedKategoriId == null ? 0 : selectedKategoriId,
                txtNama.getText(),
                txtDeskripsi.getText()
        );
        try {
            if (selectedKategoriId == null) {
                kategoriDAO.insertKategori(k);
                UIStyle.showInfo(mainPanel, "Kategori berhasil ditambahkan.");
            } else {
                kategoriDAO.updateKategori(k);
                UIStyle.showInfo(mainPanel, "Kategori berhasil diperbarui.");
            }
            resetForm();
            loadTable(txtCari.getText());
        } catch (IllegalArgumentException | SQLException ex) {
            UIStyle.showError(mainPanel, ex.getMessage());
        }
    }

    private void hapusKategori() {
        if (selectedKategoriId == null) {
            return;
        }
        if (!UIStyle.confirm(mainPanel, "Yakin ingin menghapus kategori terpilih?")) {
            return;
        }
        try {
            kategoriDAO.deleteKategori(selectedKategoriId);
            UIStyle.showInfo(mainPanel, "Kategori berhasil dihapus.");
            resetForm();
            loadTable(txtCari.getText());
        } catch (IllegalStateException | SQLException ex) {
            UIStyle.showError(mainPanel, ex.getMessage());
        }
    }

    private void loadTable(String keyword) {
        try {
            kategoriList.clear();
            kategoriList.addAll(keyword == null || keyword.isBlank()
                    ? kategoriDAO.getAllKategori()
                    : kategoriDAO.searchKategori(keyword));
            tableModel.setRowCount(0);
            for (KategoriSarana k : kategoriList) {
                tableModel.addRow(new Object[]{k.getIdKategori(), k.getNamaKategori(), k.getDeskripsi()});
            }
        } catch (SQLException ex) {
            UIStyle.showError(mainPanel, "Gagal memuat kategori: " + ex.getMessage());
        }
    }

    @Override
    public void refreshData() {
        loadTable(txtCari != null ? txtCari.getText() : "");
    }
}

