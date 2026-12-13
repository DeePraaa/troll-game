package onemore.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Window;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import onemore.controller.ProfileService;
import onemore.exception.GameException;
import onemore.model.PlayerProfile;
import onemore.model.ProfileNameValidator;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat dialog Swing CRUD profil dengan SwingWorker dan validasi (syarat 6).
/**
 * Dialog Swing untuk mengelola profil pemain (tambah, lihat, ubah nama, hapus, pilih).
 * Semua akses MySQL berjalan di {@link SwingWorker}; tombol dikunci selama pekerjaan berlangsung.
 */
public class ProfileDialog extends JDialog {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final ProfileService service;
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"ID", "Nama", "Dibuat"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JTextField nameField = new JTextField(16);
    private final JLabel status = new JLabel(" ");
    private final JButton addBtn = new JButton("Tambah");
    private final JButton renameBtn = new JButton("Ubah Nama");
    private final JButton deleteBtn = new JButton("Hapus");
    private final JButton useBtn = new JButton("Pakai");
    private final JButton closeBtn = new JButton("Tutup");
    private String chosenName;

    public ProfileDialog(Window owner, ProfileService service, String currentName) {
        super(owner, "Profil Pemain", ModalityType.APPLICATION_MODAL);
        this.service = service;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            int r = table.getSelectedRow();
            if (r >= 0) nameField.setText(String.valueOf(model.getValueAt(r, 1)));
        });
        nameField.setText(currentName == null ? "" : currentName);

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
        form.add(new JLabel("Nama:"));
        form.add(nameField);
        form.add(addBtn);
        form.add(renameBtn);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(deleteBtn);
        actions.add(useBtn);
        actions.add(closeBtn);

        status.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        JPanel south = new JPanel(new BorderLayout());
        south.add(status, BorderLayout.NORTH);
        south.add(actions, BorderLayout.SOUTH);

        add(form, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
        setSize(520, 380);
        setLocationRelativeTo(owner);

        addBtn.addActionListener(e -> onAdd());
        renameBtn.addActionListener(e -> onRename());
        deleteBtn.addActionListener(e -> onDelete());
        useBtn.addActionListener(e -> onUse());
        closeBtn.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(addBtn);

        reload("Memuat profil...");
    }

    /** Nama profil yang dipilih lewat tombol Pakai, atau null kalau dialog ditutup tanpa memilih. */
    public String getChosenName() { return chosenName; }

    // ------------------------------------------------------------ aksi tombol

    private void onAdd() {
        final String raw = nameField.getText();
        if (!validOrShow(raw)) return;
        run("Menambah profil...", () -> service.add(raw), "Profil ditambahkan.");
    }

    private void onRename() {
        final int row = table.getSelectedRow();
        if (row < 0) {
            showError("Pilih dulu profil yang mau diubah namanya di tabel.");
            return;
        }
        final String raw = nameField.getText();
        if (!validOrShow(raw)) return;
        final int id = (Integer) model.getValueAt(row, 0);
        run("Mengubah nama...", () -> service.rename(id, raw), "Nama profil diubah.");
    }

    private void onDelete() {
        final int row = table.getSelectedRow();
        if (row < 0) {
            showError("Pilih dulu profil yang mau dihapus.");
            return;
        }
        final int id = (Integer) model.getValueAt(row, 0);
        String name = String.valueOf(model.getValueAt(row, 1));
        int ok = JOptionPane.showConfirmDialog(this,
                "Hapus profil \"" + name + "\" beserta semua skornya?", "Konfirmasi hapus",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) return;
        run("Menghapus profil...", () -> service.remove(id), "Profil dihapus.");
    }

    private void onUse() {
        int row = table.getSelectedRow();
        if (row < 0) {
            showError("Pilih dulu profil yang mau dipakai.");
            return;
        }
        chosenName = String.valueOf(model.getValueAt(row, 1));
        dispose();
    }

    // ------------------------------------------------------------ bantuan

    /** Cek cepat di thread Swing supaya kesalahan ketik tidak perlu menunggu database. */
    private boolean validOrShow(String raw) {
        try {
            ProfileNameValidator.validate(raw);
            return true;
        } catch (GameException e) {
            showError(e.getMessage());
            return false;
        }
    }

    @FunctionalInterface
    private interface Job {
        void run() throws GameException;
    }

    private void run(String busy, final Job job, final String okMessage) {
        setBusy(true);
        status.setForeground(Color.DARK_GRAY);
        status.setText(busy);
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                try {
                    job.run();
                    return null;
                } catch (GameException e) {
                    return e.getMessage();
                }
            }

            @Override
            protected void done() {
                String error;
                try {
                    error = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    error = "Dibatalkan.";
                } catch (ExecutionException e) {
                    error = "Terjadi kesalahan tak terduga.";
                }
                if (error != null) {
                    setBusy(false);
                    showError(error);
                } else {
                    reload(okMessage);
                }
            }
        }.execute();
    }

    private void reload(final String message) {
        setBusy(true);
        new SwingWorker<List<PlayerProfile>, Void>() {
            private String error;

            @Override
            protected List<PlayerProfile> doInBackground() {
                try {
                    return service.list();
                } catch (GameException e) {
                    error = e.getMessage();
                    return null;
                }
            }

            @Override
            protected void done() {
                List<PlayerProfile> list = null;
                try {
                    list = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    error = "Dibatalkan.";
                } catch (ExecutionException e) {
                    error = "Daftar profil gagal dimuat.";
                }
                model.setRowCount(0);
                if (list != null) {
                    for (PlayerProfile p : list) {
                        model.addRow(new Object[]{p.getId(), p.getName(),
                            p.getCreatedAt() == null ? "-" : p.getCreatedAt().format(FMT)});
                    }
                }
                setBusy(false);
                if (error != null) showError(error);
                else {
                    status.setForeground(new Color(30, 130, 60));
                    status.setText(message);
                }
            }
        }.execute();
    }

    private void setBusy(boolean busy) {
        for (JButton b : new JButton[]{addBtn, renameBtn, deleteBtn, useBtn}) b.setEnabled(!busy);
        nameField.setEnabled(!busy);
    }

    private void showError(String msg) {
        status.setForeground(new Color(190, 50, 50));
        status.setText(msg);
    }
}
