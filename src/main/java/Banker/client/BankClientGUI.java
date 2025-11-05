package Banker.client;

import Banker.server.*; // Import tất cả mọi thứ từ server

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.concurrent.ExecutionException;

public class BankClientGUI extends JFrame implements ClientCallback {

    // --- Biến RMI ---
    // THAY ĐỔI: Chúng ta sẽ khởi tạo chúng bên trong login()
    private Registry registry;
    private AccountList accountListRMI;
    private NotificationService notificationServiceRMI;
    private Account currentAccountRMI;
    private ClientCallback clientStub;

    // --- Biến GUI ---
    private JTextArea txtLog;
    private JTextField txtServerIP;
    private JTextField txtAccountLogin;

    private JButton btnLogin;
    private JButton btnCheckBalance;
    private JButton btnDeposit;
    private JButton btnWithdraw;
    private JButton btnTransfer;
    private JButton btnLogout;
    private JPanel panelActions;

    public BankClientGUI() {
        super("VKU Bank Client");

        setupGUI();

        // THAY ĐỔI: XÓA bỏ toàn bộ logic kết nối RMI khỏi đây
        /*
        try {
            String serverIP = "localhost"; // <-- LỖI NẰM Ở ĐÂY
            txtServerIP.setText(serverIP);
            registry = LocateRegistry.getRegistry(serverIP, 1099);
            accountListRMI = (AccountList) registry.lookup("accounts");
            notificationServiceRMI = (NotificationService) registry.lookup("notification");
            log("Kết nối RMI thành công đến " + serverIP);
        } catch (Exception e) {
            log("Lỗi RMI: Không thể kết nối tới server.\n" + e.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Không thể kết nối RMI. Vui lòng kiểm tra IP Server và tường lửa.",
                    "Lỗi kết nối", JOptionPane.ERROR_MESSAGE);
        }
        */

        // Đặt giá trị mặc định cho ô IP, người dùng có thể sửa
        txtServerIP.setText("localhost");
        log("Sẵn sàng. Vui lòng nhập IP Server và Số tài khoản.");

        // Biến Client thành Server (Callback)
        try {
            clientStub = (ClientCallback) UnicastRemoteObject.exportObject(this, 0);
            log("Client Callback đã sẵn sàng.");
        } catch (Exception e) {
            log("Lỗi tạo RMI Callback: " + e.getMessage());
        }

        addListeners();
    }

    @Override
    public void receiveNotification(String message) {
        log("CALLBACK: " + message);
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(BankClientGUI.this, message, "Thông báo từ Server", JOptionPane.INFORMATION_MESSAGE);
        });
    }

    private void log(String message) {
        SwingUtilities.invokeLater(() -> {
            txtLog.append(message + "\n");
        });
    }

    private void setActionsEnabled(boolean enabled) {
        SwingUtilities.invokeLater(() -> {
            btnCheckBalance.setEnabled(enabled);
            btnDeposit.setEnabled(enabled);
            btnWithdraw.setEnabled(enabled);
            btnTransfer.setEnabled(enabled);
            btnLogout.setEnabled(enabled);
        });
    }

    private void setupGUI() {
        // ... (Code setupGUI giữ nguyên) ...
        setSize(600, 450);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLayout(new BorderLayout(5, 5));
        JPanel panelTop = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panelTop.add(new JLabel("Server IP:"));
        txtServerIP = new JTextField("localhost", 10);
        panelTop.add(txtServerIP);
        panelTop.add(new JLabel("Số tài khoản:"));
        txtAccountLogin = new JTextField(8);
        panelTop.add(txtAccountLogin);
        btnLogin = new JButton("Đăng nhập");
        panelTop.add(btnLogin);
        add(panelTop, BorderLayout.NORTH);
        txtLog = new JTextArea();
        txtLog.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(txtLog);
        add(scrollPane, BorderLayout.CENTER);
        panelActions = new JPanel();
        panelActions.setLayout(new BoxLayout(panelActions, BoxLayout.Y_AXIS));
        btnCheckBalance = new JButton("Vấn tin (Số dư)");
        btnDeposit = new JButton("Nạp tiền");
        btnWithdraw = new JButton("Rút tiền");
        btnTransfer = new JButton("Chuyển khoản");
        btnLogout = new JButton("Đăng xuất");
        panelActions.add(btnCheckBalance);
        panelActions.add(Box.createRigidArea(new Dimension(0, 5)));
        panelActions.add(btnDeposit);
        panelActions.add(Box.createRigidArea(new Dimension(0, 5)));
        panelActions.add(btnWithdraw);
        panelActions.add(Box.createRigidArea(new Dimension(0, 5)));
        panelActions.add(btnTransfer);
        panelActions.add(Box.createRigidArea(new Dimension(0, 15)));
        panelActions.add(btnLogout);
        panelActions.setVisible(false);
        add(panelActions, BorderLayout.EAST);
        setLocationRelativeTo(null);
    }

    private void addListeners() {
        // ... (Code addListeners giữ nguyên) ...
        btnLogin.addActionListener(e -> login());
        btnCheckBalance.addActionListener(e -> checkBalance());
        btnDeposit.addActionListener(e -> deposit());
        btnWithdraw.addActionListener(e -> withdraw());
        btnTransfer.addActionListener(e -> transfer());
        btnLogout.addActionListener(e -> logout());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (currentAccountRMI != null) {
                    JOptionPane.showMessageDialog(BankClientGUI.this,
                            "Bạn phải nhấn \"Đăng xuất\" trước khi thoát!",
                            "Lỗi",
                            JOptionPane.ERROR_MESSAGE);
                } else {
                    try {
                        if (clientStub != null) {
                            UnicastRemoteObject.unexportObject(BankClientGUI.this, true);
                        }
                    } catch (Exception ex) {}
                    System.exit(0);
                }
            }
        });
    }

    private void login() {
        String accNumStr = txtAccountLogin.getText().trim();
        String serverIP = txtServerIP.getText().trim(); // <-- THAY ĐỔI: Đọc IP từ text box

        if (accNumStr.isEmpty() || serverIP.isEmpty()) {
            log("Lỗi: Vui lòng nhập Server IP và Số tài khoản.");
            return;
        }

        btnLogin.setEnabled(false);
        txtServerIP.setEditable(false); // Khóa ô IP sau khi nhấn login
        setActionsEnabled(false);

        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            private int accNum;

            @Override
            protected Boolean doInBackground() throws Exception {
                accNum = Integer.parseInt(accNumStr);

                // --- THAY ĐỔI: Logic kết nối được chuyển vào đây ---
                try {
                    // 1. Kết nối RMI
                    registry = LocateRegistry.getRegistry(serverIP, 1099);
                    accountListRMI = (AccountList) registry.lookup("accounts");
                    notificationServiceRMI = (NotificationService) registry.lookup("notification");
                } catch (Exception e) {
                    throw new RuntimeException("Lỗi RMI: Không thể kết nối tới server " + serverIP + ". Kiểm tra IP và Tường lửa.", e);
                }
                // --- KẾT THÚC THAY ĐỔI ---

                // 2. Kiểm tra tài khoản
                boolean found = false;
                for (int a : accountListRMI.getAccounts()) {
                    if (a == accNum) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    throw new RuntimeException("Số tài khoản " + accNum + " không tồn tại.");
                }

                // 3. Lấy đối tượng Account RMI
                currentAccountRMI = (Account) registry.lookup("act" + accNum);

                // 4. Cố gắng gọi login() để khóa
                currentAccountRMI.login();

                // 5. Đăng ký callback
                notificationServiceRMI.registerCallback(accNum, clientStub);
                return true;
            }

            @Override
            protected void done() {
                try {
                    if (get()) {
                        log("Kết nối RMI thành công đến " + serverIP);
                        log("Đăng nhập thành công tài khoản: " + accNum);
                        log("Tài khoản đã được KHÓA.");
                        log("Đã đăng ký nhận thông báo cho TK " + accNum);

                        panelActions.setVisible(true);
                        btnLogin.setText("Đã đăng nhập");
                        txtAccountLogin.setEditable(false);
                        setActionsEnabled(true);
                    }
                } catch (ExecutionException e) {
                    String errorMessage;
                    if (e.getCause() instanceof LoginException) {
                        errorMessage = "Lỗi đăng nhập: " + e.getCause().getMessage();
                    } else {
                        errorMessage = "Lỗi: " + e.getCause().getMessage();
                    }
                    log(errorMessage);
                    JOptionPane.showMessageDialog(BankClientGUI.this, errorMessage, "Lỗi", JOptionPane.ERROR_MESSAGE);

                    currentAccountRMI = null;
                    registry = null; // Đặt lại kết nối
                    btnLogin.setEnabled(true); // Bật lại nút đăng nhập
                    txtServerIP.setEditable(true); // Mở khóa ô IP
                } catch (Exception e) {
                    log("Lỗi đăng nhập: " + e.getMessage());
                    currentAccountRMI = null;
                    registry = null; // Đặt lại kết nối
                    btnLogin.setEnabled(true);
                    txtServerIP.setEditable(true); // Mở khóa ô IP
                }
            }
        };
        worker.execute();
    }

    private void logout() {
        log("Đang đăng xuất...");
        setActionsEnabled(false);
        btnLogin.setEnabled(false);

        SwingWorker<Void, Void> logoutWorker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                if (currentAccountRMI != null) {
                    currentAccountRMI.logout();
                    notificationServiceRMI.unregisterCallback(currentAccountRMI.getNumber(), clientStub);
                }
                return null;
            }

            @Override
            protected void done() {
                log("Đã đăng xuất. Tài khoản đã được mở khóa.");

                // Đặt lại GUI về trạng thái ban đầu
                currentAccountRMI = null;
                registry = null; // Xóa kết nối cũ
                panelActions.setVisible(false);

                txtAccountLogin.setEditable(true);
                txtAccountLogin.setText("");

                txtServerIP.setEditable(true); // Mở khóa ô IP

                btnLogin.setEnabled(true);
                btnLogin.setText("Đăng nhập");
            }
        };
        logoutWorker.execute();
    }

    // ... (Các phương thức checkBalance, deposit, withdraw, transfer, main... giữ nguyên) ...
    // ...
    private void checkBalance() {
        setActionsEnabled(false);
        log("Đang vấn tin số dư...");
        SwingWorker<Double, Void> worker = new SwingWorker<>() {
            @Override
            protected Double doInBackground() throws Exception {
                return currentAccountRMI.getBalance();
            }
            @Override
            protected void done() {
                try {
                    double balance = get();
                    log("SỐ DƯ: " + balance);
                } catch (Exception e) {
                    log("Lỗi vấn tin: " + e.getCause().getMessage());
                }
                setActionsEnabled(true);
            }
        };
        worker.execute();
    }

    private void deposit() {
        String amountStr = JOptionPane.showInputDialog(this, "Nhập số tiền cần nạp:");
        if (amountStr == null) return;
        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException nfe) {
            log("Lỗi: Số tiền không hợp lệ.");
            return;
        }
        setActionsEnabled(false);
        log("Đang nạp tiền " + amount + "...");
        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return currentAccountRMI.deposit(amount);
            }
            @Override
            protected void done() {
                try {
                    if (get()) {
                        log("Nạp tiền thành công.");
                    } else {
                        log("Nạp tiền thất bại.");
                    }
                } catch (Exception e) {
                    log("Lỗi RMI khi nạp tiền: " + e.getCause().getMessage());
                }
                setActionsEnabled(true);
            }
        };
        worker.execute();
    }

    private void withdraw() {
        String amountStr = JOptionPane.showInputDialog(this, "Nhập số tiền cần rút:");
        if (amountStr == null) return;
        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException nfe) {
            log("Lỗi: Số tiền không hợp lệ.");
            return;
        }
        setActionsEnabled(false);
        log("Đang rút tiền " + amount + "...");
        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return currentAccountRMI.withdraw(amount);
            }
            @Override
            protected void done() {
                try {
                    if (get()) {
                        log("Rút tiền thành công.");
                    } else {
                        log("Rút tiền thất bại (Không đủ số dư?).");
                    }
                } catch (Exception e) {
                    log("Lỗi RMI khi rút tiền: " + e.getCause().getMessage());
                }
                setActionsEnabled(true);
            }
        };
        worker.execute();
    }

    private void transfer() {
        JTextField txtDestAccount = new JTextField(10);
        JTextField txtAmount = new JTextField(10);
        JPanel panel = new JPanel(new GridLayout(0, 2, 5, 5));
        panel.add(new JLabel("Số tài khoản nhận:"));
        panel.add(txtDestAccount);
        panel.add(new JLabel("Số tiền:"));
        panel.add(txtAmount);
        int result = JOptionPane.showConfirmDialog(this, panel, "Chuyển khoản",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result == JOptionPane.OK_OPTION) {
            int destAcc;
            double amount;
            try {
                destAcc = Integer.parseInt(txtDestAccount.getText());
                amount = Double.parseDouble(txtAmount.getText());
            } catch (NumberFormatException nfe) {
                log("Lỗi: Số tài khoản hoặc số tiền không hợp lệ.");
                return;
            }
            setActionsEnabled(false);
            log("Đang chuyển " + amount + " đến TK " + destAcc + "...");
            SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
                @Override
                protected Boolean doInBackground() throws Exception {
                    return currentAccountRMI.transfer(destAcc, amount);
                }
                @Override
                protected void done() {
                    try {
                        if (get()) {
                            log("Chuyển khoản thành công.");
                        } else {
                            log("Chuyển khoản thất bại (TK đích, số dư?).");
                        }
                    } catch (Exception e) {
                        log("Lỗi RMI khi chuyển khoản: " + e.getCause().getMessage());
                    }
                    setActionsEnabled(true);
                }
            };
            worker.execute();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new BankClientGUI().setVisible(true);
        });
    }
}