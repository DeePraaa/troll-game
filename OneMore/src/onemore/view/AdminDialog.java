package onemore.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.AbstractTableModel;
import onemore.controller.CsvService;
import onemore.controller.PlayerService;
import onemore.exception.OneMoreException;
import onemore.model.PlayerProfile;

/**
 * Layar admin: CRUD data pemain (tambah, lihat, ubah nama, hapus) + ekspor/impor CSV.
 * Semua pekerjaan database dijalankan di SwingWorker supaya jendela tidak macet,
 * dan semua kesalahan ditampilkan sebagai pesan, bukan membuat program berhenti.
 * [AI-assisted: kerangka layar ini dibantu Claude, alurnya sudah saya baca dan pahami]
 */
public class AdminDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private final transient PlayerService service = PlayerService.get();
    private final PlayerTableModel tableModel = new PlayerTableModel();
    private final JTable table = new JTable(tableModel);
    private final JTextField nameField = new JTextField(16);
    private final JLabel status = new JLabel(" ");
    private final List<JButton> buttons = new ArrayList<>();

    public AdminDialog(java.awt.Window owner) {
        super(owner, "Admin - Kelola Pemain", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            PlayerProfile p = selected();
            if (p != null) nameField.setText(p.getName());
        });

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
        form.add(new JLabel("Nama:"));
        form.add(nameField);
        form.add(button("Tambah", this::onAdd));
        form.add(button("Ubah nama", this::onRename));
        form.add(button("Hapus", this::onDelete));

        JPanel files = new JPanel(new FlowLayout(FlowLayout.LEFT));
        files.add(button("Muat ulang", this::reload));
        files.add(button("Ekspor CSV", this::onExport));
        files.add(button("Impor CSV", this::onImport));
        JButton close = new JButton("Tutup");
        close.addActionListener(e -> dispose());
        files.add(close);

        JPanel south = new JPanel(new BorderLayout());
        south.add(form, BorderLayout.NORTH);
        south.add(files, BorderLayout.CENTER);
        status.setBorder(BorderFactory.createEmptyBorder(4, 10, 8, 10));
        south.add(status, BorderLayout.SOUTH);

        add(new JScrollPane(table), BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
        setSize(640, 420);
        setLocationRelativeTo(owner);
        reload();
    }

    private JButton button(String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> action.run());
        buttons.add(b);
        return b;
    }

    private PlayerProfile selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : tableModel.get(row);
    }

    // ------------------------------------------------------------ aksi

    private void onAdd() {
        final String name = nameField.getText();
        work("Menambah...", () -> service.create(name), p -> {
            ok("Pemain '" + p.getName() + "' ditambahkan");
            nameField.setText("");
            reload();
        });
    }

    private void onRename() {
        PlayerProfile p = selected();
        if (p == null) { error("Pilih pemain di tabel dulu"); return; }
        final String oldName = p.getName();
        final String newName = nameField.getText();
        work("Mengubah...", () -> { service.rename(oldName, newName); return newName; },
                n -> { ok("Nama diubah menjadi '" + n.trim() + "'"); reload(); });
    }

    private void onDelete() {
        PlayerProfile p = selected();
        if (p == null) { error("Pilih pemain di tabel dulu"); return; }
        int yes = JOptionPane.showConfirmDialog(this, "Hapus pemain '" + p.getName() + "' beserta progresnya?",
                "Konfirmasi hapus", JOptionPane.YES_NO_OPTION);
        if (yes != JOptionPane.YES_OPTION) return;
        final String name = p.getName();
        work("Menghapus...", () -> { service.delete(name); return name; },
                n -> { ok("Pemain '" + n + "' dihapus"); nameField.setText(""); reload(); });
    }

    private void onExport() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("pemain-onemore.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        final File f = fc.getSelectedFile();
        work("Mengekspor...", () -> service.exportCsv(f), n -> ok(n + " pemain diekspor ke " + f.getName()));
    }

    private void onImport() {
        JFileChooser fc = new JFileChooser();
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        final File f = fc.getSelectedFile();
        work("Mengimpor...", () -> service.importCsv(f), (CsvService.ImportResult r) -> {
            String msg = r.valid.size() + " pemain diimpor";
            if (!r.errors.isEmpty()) {
                msg += ", " + r.errors.size() + " baris ditolak";
                JOptionPane.showMessageDialog(this, String.join("\n", r.errors), "Baris yang ditolak",
                        JOptionPane.WARNING_MESSAGE);
            }
            ok(msg);
            reload();
        });
    }

    private void reload() {
        work("Memuat...", service::listPlayers, list -> {
            tableModel.set(list);
            String w = service.lastWarning();
            if (w.isEmpty()) ok(list.size() + " pemain");
            else warn(list.size() + " pemain (dari file; " + w + ")");
        });
    }

    // ------------------------------------------------------------ SwingWorker

    /** Jalankan {@code job} di thread latar, lalu panggil {@code onOk} di thread Swing. Kesalahan jadi pesan merah. */
    private <T> void work(String busy, Callable<T> job, Consumer<T> onOk) {
        setBusy(true);
        status.setForeground(Color.DARK_GRAY);
        status.setText(busy);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return job.call();
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    onOk.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    showFailure(e.getCause());
                }
            }
        }.execute();
    }

    /** Tampilkan kesalahan dari thread latar sebagai pesan (tanpa instanceof: dipilah lewat catch). */
    private void showFailure(Throwable cause) {
        try {
            throw cause;
        } catch (OneMoreException e) {
            error(e.getMessage());
        } catch (Throwable t) {
            error("Terjadi kesalahan: " + t);
        }
    }

    private void setBusy(boolean busy) {
        for (JButton b : buttons) b.setEnabled(!busy);
        setCursor(java.awt.Cursor.getPredefinedCursor(busy ? java.awt.Cursor.WAIT_CURSOR : java.awt.Cursor.DEFAULT_CURSOR));
    }

    private void ok(String m) { status.setForeground(new Color(30, 120, 50)); status.setText(m); }
    private void warn(String m) { status.setForeground(new Color(180, 110, 0)); status.setText(m); }
    private void error(String m) { status.setForeground(new Color(190, 40, 40)); status.setText(m); }

    // ------------------------------------------------------------ tabel

    private static final class PlayerTableModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private static final String[] COLS = {"Nama", "Level selesai", "Mati (run ini)", "Rev"};
        private List<PlayerProfile> rows = new ArrayList<>();

        void set(List<PlayerProfile> r) { rows = new ArrayList<>(r); fireTableDataChanged(); }
        PlayerProfile get(int i) { return rows.get(i); }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLS.length; }
        @Override public String getColumnName(int c) { return COLS[c]; }

        @Override
        public Object getValueAt(int r, int c) {
            PlayerProfile p = rows.get(r);
            switch (c) {
                case 0: return p.getName();
                case 1: return p.getCompleted() + " / " + PlayerProfile.N;
                case 2: return p.totalDeaths();
                default: return p.getRev();
            }
        }
    }

    /** Dipakai GamePanel: tampilkan dialog di atas jendela game. */
    public static void showFor(Component owner) {
        java.awt.Window w = javax.swing.SwingUtilities.getWindowAncestor(owner);
        new AdminDialog(w).setVisible(true);
    }
}
