package ui;

import dao.PengajuanDAO;
import model.PengajuanPeminjaman;
import model.User;
import util.DateTimeUtil;
import util.Refreshable;
import util.UIStyle;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Halaman Utama Dashboard dengan navigasi sidebar kiri berbasis Polymorphism role User.
 */
public class DashboardFrame extends JFrame {

    private final User currentUser;
    private final PengajuanDAO pengajuanDAO = new PengajuanDAO();

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentContainer = new JPanel(cardLayout);
    private final Map<String, Refreshable> refreshableMap = new HashMap<>();
    private final Map<String, JButton> navButtonMap = new HashMap<>();

    // Komponen ringkasan dashboard
    private JLabel lblStatInventaris;
    private JLabel lblStatRuangan;
    private JLabel lblStatPengajuan;
    private JLabel lblStatMenunggu;
    private JLabel lblStatBerlangsung;
    private DefaultTableModel recentModel;

    public DashboardFrame(User currentUser) {
        this.currentUser = currentUser;
        setTitle("SIPRAKA - Dashboard (" + currentUser.getRole().toUpperCase() + ")");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1240, 740);
        setMinimumSize(new Dimension(1040, 640));
        setLocationRelativeTo(null);
        if (UIStyle.getCampusLogoImage() != null) {
            setIconImage(UIStyle.getCampusLogoImage());
        }

        initUI();
        navigateTo("Dashboard");
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UIStyle.BG_LIGHT);

        // Sidebar Kiri (Navy)
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(245, 0));
        sidebar.setBackground(UIStyle.NAVY_DARK);

        JPanel brandPanel = new JPanel();
        brandPanel.setLayout(new BoxLayout(brandPanel, BoxLayout.Y_AXIS));
        brandPanel.setBackground(UIStyle.NAVY_DARK);
        brandPanel.setBorder(BorderFactory.createEmptyBorder(20, 18, 18, 18));

        JPanel brandHeader = new JPanel(new BorderLayout(10, 0));
        brandHeader.setBackground(UIStyle.NAVY_DARK);
        brandHeader.setAlignmentX(Component.LEFT_ALIGNMENT);

        javax.swing.ImageIcon logoIcon = UIStyle.getCampusLogo(48, 36);
        if (logoIcon != null) {
            JPanel logoWrap = new JPanel(new BorderLayout());
            logoWrap.setOpaque(false);
            logoWrap.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
            logoWrap.add(new JLabel(logoIcon), BorderLayout.CENTER);
            brandHeader.add(logoWrap, BorderLayout.WEST);
        }

        JPanel brandText = new JPanel();
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        brandText.setBackground(UIStyle.NAVY_DARK);

        JLabel lblLogo = new JLabel("SIPRAKA");
        lblLogo.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblLogo.setForeground(Color.WHITE);

        JLabel lblSub = new JLabel("STT Terpadu Nurul Fikri");
        lblSub.setFont(UIStyle.FONT_SMALL);
        lblSub.setForeground(new Color(180, 198, 224));

        brandText.add(lblLogo);
        brandText.add(Box.createVerticalStrut(2));
        brandText.add(lblSub);
        brandHeader.add(brandText, BorderLayout.CENTER);

        JPanel userBox = new JPanel();
        userBox.setLayout(new BoxLayout(userBox, BoxLayout.Y_AXIS));
        userBox.setBackground(UIStyle.NAVY_PRIMARY);
        userBox.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        userBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblUserNama = new JLabel(currentUser.getNama());
        lblUserNama.setFont(UIStyle.FONT_BODY_BOLD);
        lblUserNama.setForeground(Color.WHITE);

        JLabel lblUserRole = new JLabel("Role: " + currentUser.getRole().toUpperCase());
        lblUserRole.setFont(UIStyle.FONT_SMALL);
        lblUserRole.setForeground(new Color(191, 219, 254));

        userBox.add(lblUserNama);
        userBox.add(Box.createVerticalStrut(2));
        userBox.add(lblUserRole);

        brandPanel.add(brandHeader);
        brandPanel.add(Box.createVerticalStrut(14));
        brandPanel.add(userBox);

        sidebar.add(brandPanel, BorderLayout.NORTH);

        // Menu Navigasi Dinamis sesuai Role (Polymorphism)
        JPanel navListPanel = new JPanel();
        navListPanel.setLayout(new BoxLayout(navListPanel, BoxLayout.Y_AXIS));
        navListPanel.setBackground(UIStyle.NAVY_DARK);
        navListPanel.setBorder(BorderFactory.createEmptyBorder(6, 10, 10, 10));

        for (String menuName : currentUser.getMenuList()) {
            JButton navBtn = createSidebarButton(menuName);
            navBtn.addActionListener(e -> navigateTo(menuName));
            navButtonMap.put(menuName, navBtn);
            navListPanel.add(navBtn);
            navListPanel.add(Box.createVerticalStrut(4));

            JPanel modulePanel = createPanelForMenu(menuName);
            contentContainer.add(modulePanel, menuName);
        }

        sidebar.add(navListPanel, BorderLayout.CENTER);

        // Tombol Logout di bawah sidebar
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBackground(UIStyle.NAVY_DARK);
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 16, 12));
        JButton btnLogout = UIStyle.createDangerButton("Logout");
        btnLogout.addActionListener(e -> handleLogout());
        bottomPanel.add(btnLogout, BorderLayout.CENTER);
        sidebar.add(bottomPanel, BorderLayout.SOUTH);

        root.add(sidebar, BorderLayout.WEST);
        root.add(contentContainer, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JButton createSidebarButton(String text) {
        JButton btn = new JButton(text);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(UIStyle.FONT_BODY_BOLD);
        btn.setForeground(new Color(226, 232, 240));
        btn.setBackground(UIStyle.NAVY_DARK);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setPreferredSize(new Dimension(220, 40));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        return btn;
    }

    private JPanel createPanelForMenu(String menuName) {
        return switch (menuName) {
            case "Dashboard" -> buildDashboardHomePanel();
            case "Manajemen Pengguna" -> {
                PenggunaFrame f = new PenggunaFrame(currentUser, false);
                refreshableMap.put(menuName, f);
                yield f.getContentPanel();
            }
            case "Manajemen Kategori" -> {
                KategoriFrame f = new KategoriFrame(currentUser, false);
                refreshableMap.put(menuName, f);
                yield f.getContentPanel();
            }
            case "Manajemen Inventaris" -> {
                InventarisFrame f = new InventarisFrame(currentUser, false);
                refreshableMap.put(menuName, f);
                yield f.getContentPanel();
            }
            case "Manajemen Ruangan" -> {
                RuanganFrame f = new RuanganFrame(currentUser, false);
                refreshableMap.put(menuName, f);
                yield f.getContentPanel();
            }
            case "Daftar Pengajuan" -> {
                PersetujuanFrame f = new PersetujuanFrame(currentUser, true, false);
                refreshableMap.put(menuName, f);
                yield f.getContentPanel();
            }
            case "Persetujuan Peminjaman" -> {
                PersetujuanFrame f = new PersetujuanFrame(currentUser, false, false);
                refreshableMap.put(menuName, f);
                yield f.getContentPanel();
            }
            case "Pengembalian Sarana" -> {
                PengembalianFrame f = new PengembalianFrame(currentUser, false);
                refreshableMap.put(menuName, f);
                yield f.getContentPanel();
            }
            case "Daftar Sarana", "Cek Ketersediaan" -> {
                CekKetersediaanPanel p = new CekKetersediaanPanel();
                refreshableMap.put(menuName, p);
                yield p;
            }
            case "Ajukan Peminjaman" -> {
                PengajuanFrame f = new PengajuanFrame(currentUser, false);
                refreshableMap.put(menuName, f);
                yield f.getContentPanel();
            }
            case "Riwayat & Laporan", "Riwayat & Status" -> {
                RiwayatFrame f = new RiwayatFrame(currentUser, false);
                refreshableMap.put(menuName, f);
                yield f.getContentPanel();
            }
            default -> buildDashboardHomePanel();
        };
    }

    private JPanel buildDashboardHomePanel() {
        JPanel home = new JPanel(new BorderLayout(14, 14));
        home.setBackground(UIStyle.BG_LIGHT);
        home.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        JPanel header = UIStyle.createPageHeader(
                "Dashboard " + capitalize(currentUser.getRole()),
                "Selamat datang, " + currentUser.getNama() + " — " + currentUser.getDeskripsiRole()
        );
        JButton btnRefresh = UIStyle.createPrimaryButton("Refresh Ringkasan");
        btnRefresh.addActionListener(e -> refreshDashboardHome());
        header.add(btnRefresh, BorderLayout.EAST);
        home.add(header, BorderLayout.NORTH);

        // 5 Kartu Statistik
        JPanel statsGrid = new JPanel(new GridLayout(1, 5, 12, 0));
        statsGrid.setBackground(UIStyle.BG_LIGHT);

        lblStatInventaris = new JLabel("0");
        lblStatRuangan = new JLabel("0");
        lblStatPengajuan = new JLabel("0");
        lblStatMenunggu = new JLabel("0");
        lblStatBerlangsung = new JLabel("0");

        statsGrid.add(createStatCard("Total Inventaris", lblStatInventaris, UIStyle.NAVY_PRIMARY));
        statsGrid.add(createStatCard("Total Ruangan", lblStatRuangan, UIStyle.NAVY_ACCENT));
        statsGrid.add(createStatCard(
                "peminjam".equalsIgnoreCase(currentUser.getRole()) ? "Pengajuan Saya" : "Total Pengajuan",
                lblStatPengajuan, new Color(15, 118, 110)));
        statsGrid.add(createStatCard("Menunggu Persetujuan", lblStatMenunggu, UIStyle.WARNING));
        statsGrid.add(createStatCard("Sedang Berlangsung", lblStatBerlangsung, UIStyle.SUCCESS));

        JPanel recentCard = UIStyle.createCardPanel();
        recentCard.setLayout(new BorderLayout(8, 8));
        JLabel lblRecent = new JLabel(
                "peminjam".equalsIgnoreCase(currentUser.getRole())
                        ? "Pengajuan Peminjaman Terbaru Anda"
                        : "Aktivitas Pengajuan Peminjaman Terbaru"
        );
        lblRecent.setFont(UIStyle.FONT_SUBTITLE);
        lblRecent.setForeground(UIStyle.NAVY_DARK);
        recentCard.add(lblRecent, BorderLayout.NORTH);

        recentModel = new DefaultTableModel(
                new String[]{"ID", "Peminjam", "Kegiatan", "Organisasi", "Mulai", "Selesai", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable recentTable = new JTable(recentModel);
        UIStyle.styleTable(recentTable);
        recentTable.getColumnModel().getColumn(0).setMaxWidth(50);
        recentCard.add(new JScrollPane(recentTable), BorderLayout.CENTER);

        JPanel centerWrap = new JPanel(new BorderLayout(14, 14));
        centerWrap.setBackground(UIStyle.BG_LIGHT);
        centerWrap.add(statsGrid, BorderLayout.NORTH);
        centerWrap.add(recentCard, BorderLayout.CENTER);
        home.add(centerWrap, BorderLayout.CENTER);

        return home;
    }

    private JPanel createStatCard(String title, JLabel valueLabel, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(UIStyle.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(4, 1, 1, 1, accent),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)
        ));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(UIStyle.FONT_SMALL);
        lblTitle.setForeground(UIStyle.TEXT_MUTED);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
        valueLabel.setForeground(UIStyle.NAVY_DARK);

        card.add(lblTitle, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private void refreshDashboardHome() {
        try {
            Integer filterUser = "peminjam".equalsIgnoreCase(currentUser.getRole())
                    ? currentUser.getIdUser()
                    : null;
            Map<String, Integer> stats = pengajuanDAO.getDashboardStats(filterUser);
            lblStatInventaris.setText(String.valueOf(stats.getOrDefault("inventaris", 0)));
            lblStatRuangan.setText(String.valueOf(stats.getOrDefault("ruangan", 0)));
            lblStatPengajuan.setText(String.valueOf(stats.getOrDefault("pengajuan", 0)));
            lblStatMenunggu.setText(String.valueOf(stats.getOrDefault("menunggu", 0)));
            lblStatBerlangsung.setText(String.valueOf(stats.getOrDefault("berlangsung", 0)));

            List<PengajuanPeminjaman> list = pengajuanDAO.getAllPengajuan("", "Semua", filterUser);
            recentModel.setRowCount(0);
            int limit = Math.min(10, list.size());
            for (int i = 0; i < limit; i++) {
                PengajuanPeminjaman p = list.get(i);
                recentModel.addRow(new Object[]{
                        p.getIdPengajuan(),
                        p.getNamaPeminjam(),
                        p.getNamaKegiatan(),
                        p.getNamaOrganisasi(),
                        DateTimeUtil.format(p.getTanggalMulai()),
                        DateTimeUtil.format(p.getTanggalSelesai()),
                        p.getStatus()
                });
            }
        } catch (SQLException ex) {
            UIStyle.showError(this, "Gagal memuat ringkasan dashboard: " + ex.getMessage());
        }
    }

    private void navigateTo(String menuName) {
        for (Map.Entry<String, JButton> entry : navButtonMap.entrySet()) {
            boolean active = entry.getKey().equals(menuName);
            entry.getValue().setBackground(active ? UIStyle.NAVY_ACCENT : UIStyle.NAVY_DARK);
            entry.getValue().setForeground(active ? Color.WHITE : new Color(226, 232, 240));
        }
        cardLayout.show(contentContainer, menuName);

        if ("Dashboard".equals(menuName)) {
            refreshDashboardHome();
        } else {
            Refreshable refreshable = refreshableMap.get(menuName);
            if (refreshable != null) {
                refreshable.refreshData();
            }
        }
    }

    private void handleLogout() {
        if (UIStyle.confirm(this, "Apakah Anda yakin ingin keluar dari sesi ini?")) {
            new LoginFrame().setVisible(true);
            dispose();
        }
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) {
            return "";
        }
        return s.substring(0, 1).toUpperCase() + s.substring(1).toLowerCase();
    }
}
