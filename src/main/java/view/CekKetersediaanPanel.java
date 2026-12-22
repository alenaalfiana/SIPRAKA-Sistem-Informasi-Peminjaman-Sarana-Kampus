package view;

import dao.InventarisDAO;
import dao.RuanganDAO;
import model.Inventaris;
import model.Ruangan;
import util.DateTimeUtil;
import util.Refreshable;
import util.UIStyle;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Panel untuk melihat daftar inventaris, daftar ruangan, dan mengecek ketersediaan
 * berdasarkan rentang tanggal & jam yang diinginkan (digunakan oleh Peminjam & Petugas).
 */
public class CekKetersediaanPanel extends JPanel implements Refreshable {

    private final InventarisDAO inventarisDAO = new InventarisDAO();
    private final RuanganDAO ruanganDAO = new RuanganDAO();

    private final JSpinner spMulai = DateTimeUtil.createDateTimeSpinner(LocalDateTime.now().plusHours(1).withMinute(0));
    private final JSpinner spSelesai = DateTimeUtil.createDateTimeSpinner(LocalDateTime.now().plusHours(4).withMinute(0));
    private final JTextField txtCari = new JTextField(18);

    private final DefaultTableModel invModel;
    private final DefaultTableModel roomModel;

    public CekKetersediaanPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UIStyle.BG_LIGHT);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        add(UIStyle.createPageHeader(
                "Daftar & Ketersediaan Sarana",
                "Lihat data inventaris dan ruangan kampus serta cek ketersediaan berdasarkan jadwal."
        ), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(10, 10));
        center.setBackground(UIStyle.BG_LIGHT);

        // Filter bar
        JPanel filterCard = UIStyle.createCardPanel();
        filterCard.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));
        UIStyle.styleTextField(txtCari);
        JButton btnCek = UIStyle.createPrimaryButton("Cek Ketersediaan");
        JButton btnReset = UIStyle.createSecondaryButton("Reset");

        filterCard.add(new JLabel("Cari:") {{ setFont(UIStyle.FONT_BODY_BOLD); }});
        filterCard.add(txtCari);
        filterCard.add(new JLabel("Mulai:") {{ setFont(UIStyle.FONT_BODY_BOLD); }});
        filterCard.add(spMulai);
        filterCard.add(new JLabel("Selesai:") {{ setFont(UIStyle.FONT_BODY_BOLD); }});
        filterCard.add(spSelesai);
        filterCard.add(btnCek);
        filterCard.add(btnReset);
        center.add(filterCard, BorderLayout.NORTH);

        invModel = new DefaultTableModel(
                new String[]{"ID", "Kategori", "Nama Inventaris", "Stok Total", "Tersedia (Jadwal)", "Kondisi", "Lokasi"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable invTable = new JTable(invModel);
        UIStyle.styleTable(invTable);
        invTable.getColumnModel().getColumn(0).setMaxWidth(55);

        roomModel = new DefaultTableModel(
                new String[]{"ID", "Nama Ruangan", "Kapasitas", "Fasilitas", "Kondisi", "Lokasi", "Status Jadwal"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable roomTable = new JTable(roomModel);
        UIStyle.styleTable(roomTable);
        roomTable.getColumnModel().getColumn(0).setMaxWidth(55);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UIStyle.FONT_BODY_BOLD);
        tabs.addTab("Daftar Inventaris", new JScrollPane(invTable));
        tabs.addTab("Daftar Ruangan", new JScrollPane(roomTable));

        JPanel tabCard = UIStyle.createCardPanel();
        tabCard.setLayout(new BorderLayout());
        tabCard.add(tabs, BorderLayout.CENTER);
        center.add(tabCard, BorderLayout.CENTER);

        add(center, BorderLayout.CENTER);

        btnCek.addActionListener(e -> refreshData());
        txtCari.addActionListener(e -> refreshData());
        btnReset.addActionListener(e -> {
            txtCari.setText("");
            DateTimeUtil.setSpinner(spMulai, LocalDateTime.now().plusHours(1).withMinute(0));
            DateTimeUtil.setSpinner(spSelesai, LocalDateTime.now().plusHours(4).withMinute(0));
            refreshData();
        });

        refreshData();
    }

    @Override
    public void refreshData() {
        LocalDateTime mulai = DateTimeUtil.fromSpinner(spMulai);
        LocalDateTime selesai = DateTimeUtil.fromSpinner(spSelesai);
        if (!selesai.isAfter(mulai)) {
            UIStyle.showError(this, "Tanggal selesai harus lebih akhir daripada tanggal mulai.");
            return;
        }
        String kw = txtCari.getText();
        try {
            List<Inventaris> invList = inventarisDAO.searchInventaris(kw, null, null);
            invModel.setRowCount(0);
            for (Inventaris inv : invList) {
                int tersedia = inventarisDAO.getStokTersedia(inv.getIdInventaris(), mulai, selesai, null);
                String ketTersedia = "Baik".equalsIgnoreCase(inv.getKondisi())
                        ? String.valueOf(tersedia)
                        : "0 (" + inv.getKondisi() + ")";
                invModel.addRow(new Object[]{
                        inv.getIdInventaris(),
                        inv.getNamaKategori(),
                        inv.getNamaInventaris(),
                        inv.getStok(),
                        ketTersedia,
                        inv.getKondisi(),
                        inv.getLokasiPenyimpanan()
                });
            }

            List<Ruangan> roomList = ruanganDAO.searchRuangan(kw, null);
            roomModel.setRowCount(0);
            for (Ruangan r : roomList) {
                String statusJadwal;
                if (!"Baik".equalsIgnoreCase(r.getKondisi())) {
                    statusJadwal = "Tidak Tersedia (" + r.getKondisi() + ")";
                } else if (ruanganDAO.isRuanganTersedia(r.getIdRuangan(), mulai, selesai, null)) {
                    statusJadwal = "Tersedia";
                } else {
                    statusJadwal = "Bentrok Jadwal";
                }
                roomModel.addRow(new Object[]{
                        r.getIdRuangan(),
                        r.getNamaRuangan(),
                        r.getKapasitas(),
                        r.getFasilitas(),
                        r.getKondisi(),
                        r.getLokasi(),
                        statusJadwal
                });
            }
        } catch (SQLException ex) {
            UIStyle.showError(this, "Gagal memeriksa ketersediaan sarana: " + ex.getMessage());
        }
    }
}

