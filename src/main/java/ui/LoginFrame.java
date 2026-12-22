package ui;

import dao.UserDAO;
import model.User;
import util.UIStyle;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;

/**
 * Halaman Login dan Registrasi akun Peminjam SIPRAKA.
 */
public class LoginFrame extends JFrame {

    private final UserDAO userDAO = new UserDAO();
    private final JTextField txtUsername = new JTextField(20);
    private final JPasswordField txtPassword = new JPasswordField(20);
    private final JLabel lblStatus = new JLabel(" ");

    public LoginFrame() {
        setTitle("SIPRAKA - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(450, 510);
        setLocationRelativeTo(null);
        setResizable(false);
        if (UIStyle.getCampusLogoImage() != null) {
            setIconImage(UIStyle.getCampusLogoImage());
        }

        initUI();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UIStyle.BG_LIGHT);

        // Header Bersih dengan Logo Kampus STT-NF
        JPanel banner = new JPanel();
        banner.setLayout(new BoxLayout(banner, BoxLayout.Y_AXIS));
        banner.setBackground(Color.WHITE);
        banner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UIStyle.BORDER_COLOR),
                BorderFactory.createEmptyBorder(18, 24, 16, 24)
        ));

        javax.swing.ImageIcon logoIcon = UIStyle.getCampusLogo(92, 68);
        if (logoIcon != null) {
            JLabel lblLogoImg = new JLabel(logoIcon);
            lblLogoImg.setAlignmentX(CENTER_ALIGNMENT);
            banner.add(lblLogoImg);
            banner.add(Box.createVerticalStrut(8));
        }

        JLabel lblApp = new JLabel("SIPRAKA");
        lblApp.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 24));
        lblApp.setForeground(UIStyle.NAVY_DARK);
        lblApp.setAlignmentX(CENTER_ALIGNMENT);

        JLabel lblDesc = new JLabel("Sistem Informasi Peminjaman Sarana Kampus");
        lblDesc.setFont(UIStyle.FONT_SMALL);
        lblDesc.setForeground(UIStyle.TEXT_MUTED);
        lblDesc.setAlignmentX(CENTER_ALIGNMENT);

        banner.add(lblApp);
        banner.add(Box.createVerticalStrut(2));
        banner.add(lblDesc);
        root.add(banner, BorderLayout.NORTH);

        // Card Form Login
        JPanel centerWrap = new JPanel(new GridBagLayout());
        centerWrap.setBackground(UIStyle.BG_LIGHT);
        centerWrap.setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));

        JPanel card = UIStyle.createCardPanel();
        card.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel lblLoginTitle = new JLabel("Masuk ke Akun Anda", SwingConstants.CENTER);
        lblLoginTitle.setFont(UIStyle.FONT_SUBTITLE);
        lblLoginTitle.setForeground(UIStyle.NAVY_DARK);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        card.add(lblLoginTitle, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 1;
        gbc.gridx = 0;
        gbc.weightx = 0;
        JLabel lblUser = new JLabel("Username");
        lblUser.setFont(UIStyle.FONT_BODY_BOLD);
        card.add(lblUser, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        UIStyle.styleTextField(txtUsername);
        card.add(txtUsername, gbc);

        gbc.gridy = 2;
        gbc.gridx = 0;
        gbc.weightx = 0;
        JLabel lblPass = new JLabel("Password");
        lblPass.setFont(UIStyle.FONT_BODY_BOLD);
        card.add(lblPass, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        txtPassword.setFont(UIStyle.FONT_BODY);
        txtPassword.setPreferredSize(new Dimension(200, 32));
        txtPassword.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIStyle.BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)
        ));
        card.add(txtPassword, gbc);

        gbc.gridy = 3;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        lblStatus.setFont(UIStyle.FONT_SMALL);
        lblStatus.setForeground(UIStyle.DANGER);
        lblStatus.setHorizontalAlignment(SwingConstants.CENTER);
        card.add(lblStatus, gbc);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 4));
        btnPanel.setBackground(UIStyle.CARD_BG);
        JButton btnLogin = UIStyle.createPrimaryButton("Login");
        JButton btnRegister = UIStyle.createSecondaryButton("Registrasi Peminjam");
        btnPanel.add(btnLogin);
        btnPanel.add(btnRegister);

        gbc.gridy = 4;
        card.add(btnPanel, gbc);

        GridBagConstraints wrapGbc = new GridBagConstraints();
        wrapGbc.fill = GridBagConstraints.BOTH;
        wrapGbc.weightx = 1.0;
        wrapGbc.weighty = 1.0;
        centerWrap.add(card, wrapGbc);

        root.add(centerWrap, BorderLayout.CENTER);
        setContentPane(root);

        btnLogin.addActionListener(e -> handleLogin());
        txtPassword.addActionListener(e -> handleLogin());
        txtUsername.addActionListener(e -> txtPassword.requestFocusInWindow());
        btnRegister.addActionListener(e -> openRegisterDialog());
    }

    private void handleLogin() {
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            lblStatus.setText("Username dan password wajib diisi.");
            return;
        }

        try {
            User user = userDAO.login(username, password);
            if (user == null) {
                lblStatus.setText("Username atau password salah.");
                txtPassword.setText("");
                txtPassword.requestFocusInWindow();
                return;
            }

            // Memanggil method polymorphic tampilkanMenu() sesuai role
            user.tampilkanMenu();

            DashboardFrame dashboard = new DashboardFrame(user);
            dashboard.setVisible(true);
            dispose();
        } catch (SQLException ex) {
            UIStyle.showError(this, "Kesalahan koneksi database:\n" + ex.getMessage());
        }
    }

    private void openRegisterDialog() {
        JDialog dialog = new JDialog(this, "Registrasi Akun Peminjam", true);
        dialog.setSize(420, 340);
        dialog.setLocationRelativeTo(this);
        dialog.setResizable(false);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(UIStyle.CARD_BG);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField regNama = new JTextField(18);
        JTextField regUser = new JTextField(18);
        JTextField regHp = new JTextField(18);
        JPasswordField regPass = new JPasswordField(18);
        JPasswordField regConfirm = new JPasswordField(18);

        UIStyle.styleTextField(regNama);
        UIStyle.styleTextField(regUser);
        UIStyle.styleTextField(regHp);
        regPass.setFont(UIStyle.FONT_BODY);
        regConfirm.setFont(UIStyle.FONT_BODY);
        regPass.setPreferredSize(new Dimension(200, 32));
        regConfirm.setPreferredSize(new Dimension(200, 32));

        String[] labels = {"Nama Lengkap", "Username", "No. HP", "Password", "Konfirmasi Password"};
        javax.swing.JComponent[] fields = {regNama, regUser, regHp, regPass, regConfirm};
        for (int i = 0; i < labels.length; i++) {
            gbc.gridy = i;
            gbc.gridx = 0;
            gbc.weightx = 0;
            JLabel lbl = new JLabel(labels[i]);
            lbl.setFont(UIStyle.FONT_BODY_BOLD);
            panel.add(lbl, gbc);

            gbc.gridx = 1;
            gbc.weightx = 1.0;
            panel.add(fields[i], gbc);
        }

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setBackground(UIStyle.CARD_BG);
        JButton btnBatal = UIStyle.createSecondaryButton("Batal");
        JButton btnDaftar = UIStyle.createSuccessButton("Daftar");
        actions.add(btnBatal);
        actions.add(btnDaftar);

        gbc.gridy = labels.length;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        panel.add(actions, gbc);

        btnBatal.addActionListener(e -> dialog.dispose());
        btnDaftar.addActionListener(e -> {
            String p1 = new String(regPass.getPassword());
            String p2 = new String(regConfirm.getPassword());
            if (!p1.equals(p2)) {
                UIStyle.showError(dialog, "Konfirmasi password tidak cocok.");
                return;
            }
            try {
                userDAO.registerPeminjam(regNama.getText(), regUser.getText(), p1, regHp.getText());
                UIStyle.showInfo(dialog, "Registrasi berhasil! Silakan login menggunakan akun Anda.");
                txtUsername.setText(regUser.getText().trim());
                txtPassword.setText("");
                lblStatus.setText(" ");
                dialog.dispose();
            } catch (IllegalArgumentException | SQLException ex) {
                UIStyle.showError(dialog, ex.getMessage());
            }
        });

        dialog.setContentPane(panel);
        dialog.setVisible(true);
    }
}

