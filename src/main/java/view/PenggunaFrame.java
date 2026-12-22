package view;

import dao.UserDAO;
import model.User;
import util.Refreshable;
import util.UIStyle;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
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
 * Halaman Manajemen Pengguna (khusus Admin).
 */
public class PenggunaFrame extends JFrame implements Refreshable {

    private final User currentUser;
    private final UserDAO userDAO = new UserDAO();
    private final List<User> userList = new ArrayList<>();

    private JPanel mainPanel;
    private JTable table;
    private DefaultTableModel tableModel;

    private JTextField txtCari;
    private JTextField txtNama;
    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JComboBox<String> cmbRole;
    private JTextField txtNoHp;
    private JButton btnSimpan;
    private JButton btnHapus;

    private Integer selectedUserId = null;

    public PenggunaFrame(User currentUser) {
        this.currentUser = currentUser;
        setTitle("SIPRAKA - Manajemen Pengguna");
        setSize(1020, 620);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        initContentPanel(true);
        setContentPane(mainPanel);
        refreshData();
    }

    public PenggunaFrame(User currentUser, boolean standalone) {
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
                "Manajemen Pengguna",
                "Kelola akun Administrator, Petugas, dan Peminjam beserta hak akses role."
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

        // Form kiri
        JPanel formCard = UIStyle.createCardPanel();
        formCard.setLayout(new GridBagLayout());
        formCard.setPreferredSize(new Dimension(330, 0));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 4, 5, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel lblFormTitle = new JLabel("Form Data Pengguna");
        lblFormTitle.setFont(UIStyle.FONT_SUBTITLE);
        lblFormTitle.setForeground(UIStyle.NAVY_DARK);
        gbc.gridx = 0;
        gbc.gridy = 0;
        formCard.add(lblFormTitle, gbc);

        txtNama = new JTextField();
        txtUsername = new JTextField();
        txtPassword = new JPasswordField();
        cmbRole = new JComboBox<>(new String[]{"admin", "petugas", "peminjam"});
        txtNoHp = new JTextField();

        UIStyle.styleTextField(txtNama);
        UIStyle.styleTextField(txtUsername);
        txtPassword.setFont(UIStyle.FONT_BODY);
        txtPassword.setPreferredSize(new Dimension(200, 32));
        UIStyle.styleInput(cmbRole);
        UIStyle.styleTextField(txtNoHp);

        int row = 1;
        row = addFormField(formCard, gbc, row, "Nama Lengkap", txtNama);
        row = addFormField(formCard, gbc, row, "Username", txtUsername);
        row = addFormField(formCard, gbc, row, "Password (kosongkan jika tidak ubah)", txtPassword);
        row = addFormField(formCard, gbc, row, "Role", cmbRole);
        row = addFormField(formCard, gbc, row, "No. HP", txtNoHp);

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

        // Tabel kanan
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

        tableModel = new DefaultTableModel(new String[]{"ID", "Nama", "Username", "Role", "No. HP"}, 0) {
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

        // Event handlers
        btnSimpan.addActionListener(e -> simpanUser());
        btnBatal.addActionListener(e -> resetForm());
        btnHapus.addActionListener(e -> hapusUser());
        btnCari.addActionListener(e -> loadTable(txtCari.getText()));
        txtCari.addActionListener(e -> loadTable(txtCari.getText()));
        btnRefresh.addActionListener(e -> {
            txtCari.setText("");
            refreshData();
        });

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int selected = table.getSelectedRow();
                if (selected >= 0 && selected < userList.size()) {
                    fillForm(userList.get(selected));
                }
            }
        });
    }

    private int addFormField(JPanel panel, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridy = row++;
        gbc.insets = new Insets(6, 4, 2, 4);
        JLabel lbl = new JLabel(label);
        lbl.setFont(UIStyle.FONT_BODY_BOLD);
        lbl.setForeground(UIStyle.TEXT_PRIMARY);
        panel.add(lbl, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 4, 4, 4);
        panel.add(comp, gbc);
        return row;
    }

    private void fillForm(User u) {
        selectedUserId = u.getIdUser();
        txtNama.setText(u.getNama());
        txtUsername.setText(u.getUsername());
        txtPassword.setText("");
        cmbRole.setSelectedItem(u.getRole());
        txtNoHp.setText(u.getNoHp() == null ? "" : u.getNoHp());
        btnSimpan.setText("Update");
        btnHapus.setEnabled(true);
    }

    private void resetForm() {
        selectedUserId = null;
        txtNama.setText("");
        txtUsername.setText("");
        txtPassword.setText("");
        cmbRole.setSelectedIndex(0);
        txtNoHp.setText("");
        btnSimpan.setText("Simpan");
        btnHapus.setEnabled(false);
        table.clearSelection();
    }

    private void simpanUser() {
        String nama = txtNama.getText();
        String username = txtUsername.getText();
        String password = new String(txtPassword.getPassword());
        String role = (String) cmbRole.getSelectedItem();
        String noHp = txtNoHp.getText();

        try {
            User userObj = UserDAO.createUserByRole(
                    selectedUserId == null ? 0 : selectedUserId,
                    nama, username, "", role, noHp
            );
            if (selectedUserId == null) {
                userDAO.insertUser(userObj, password);
                UIStyle.showInfo(mainPanel, "Pengguna baru berhasil ditambahkan.");
            } else {
                userDAO.updateUser(userObj, password);
                UIStyle.showInfo(mainPanel, "Data pengguna berhasil diperbarui.");
            }
            resetForm();
            loadTable(txtCari.getText());
        } catch (IllegalArgumentException | SQLException ex) {
            UIStyle.showError(mainPanel, ex.getMessage());
        }
    }

    private void hapusUser() {
        if (selectedUserId == null) {
            return;
        }
        if (currentUser != null && selectedUserId == currentUser.getIdUser()) {
            UIStyle.showError(mainPanel, "Anda tidak dapat menghapus akun yang sedang digunakan untuk login.");
            return;
        }
        if (!UIStyle.confirm(mainPanel, "Yakin ingin menghapus pengguna terpilih?")) {
            return;
        }
        try {
            userDAO.deleteUser(selectedUserId);
            UIStyle.showInfo(mainPanel, "Pengguna berhasil dihapus.");
            resetForm();
            loadTable(txtCari.getText());
        } catch (IllegalStateException | SQLException ex) {
            UIStyle.showError(mainPanel, ex.getMessage());
        }
    }

    private void loadTable(String keyword) {
        try {
            userList.clear();
            userList.addAll(keyword == null || keyword.isBlank()
                    ? userDAO.getAllUsers()
                    : userDAO.searchUsers(keyword));
            tableModel.setRowCount(0);
            for (User u : userList) {
                tableModel.addRow(new Object[]{
                        u.getIdUser(), u.getNama(), u.getUsername(), u.getRole(), u.getNoHp()
                });
            }
        } catch (SQLException ex) {
            UIStyle.showError(mainPanel, "Gagal memuat data pengguna: " + ex.getMessage());
        }
    }

    @Override
    public void refreshData() {
        loadTable(txtCari != null ? txtCari.getText() : "");
    }
}

