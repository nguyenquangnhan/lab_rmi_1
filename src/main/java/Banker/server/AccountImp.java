package Banker.server;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// THÊM IMPORT NÀY cho LoginException
import Banker.server.LoginException;

public class AccountImp extends UnicastRemoteObject implements Account {

    private static final long serialVersionUID = 1L;
    private int accountNumber;

    // Biến static để giữ tham chiếu THẬT (đã sửa)
    private static NotificationServiceImp notificationService;

    // Phương thức "setter" để BankServer gọi (đã sửa)
    public static void setNotificationService(NotificationServiceImp service) {
        notificationService = service;
    }

    // Constructor đã sửa (không còn lookup)
    public AccountImp(int num) throws RemoteException {
        super();
        this.accountNumber = num;
    }

    /**
     * Phương thức notify nội bộ (đã sửa)
     */
    private void notify(String message) {
        if (notificationService != null) {
            notificationService.notifyClients(this.accountNumber, message);
        }
    }

    @Override
    public Boolean deposit(double amount) throws RemoteException {
        // ... (Code của bạn giữ nguyên) ...
        if (amount <= 0) return false;
        String sql = "UPDATE Account SET balance = balance + ? WHERE account_number = ?";
        try (Connection conn = DatabaseConnector.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, amount);
            ps.setInt(2, this.accountNumber);
            int rowsAffected = ps.executeUpdate();
            if (rowsAffected > 0) {
                notify("Tài khoản " + this.accountNumber + " nhận được + " + amount);
                return true;
            }
            return false;
        } catch (SQLException e) {
            throw new RemoteException("Lỗi CSDL khi gửi tiền", e);
        }
    }

    @Override
    public Boolean withdraw(double amount) throws RemoteException {
        // ... (Code của bạn giữ nguyên) ...
        if (amount <= 0) return false;
        String sqlSelect = "SELECT balance FROM Account WHERE account_number = ? FOR UPDATE";
        String sqlUpdate = "UPDATE Account SET balance = balance - ? WHERE account_number = ?";
        try (Connection conn = DatabaseConnector.getConnection()) {
            conn.setAutoCommit(false);
            double currentBalance = 0;
            try (PreparedStatement psSelect = conn.prepareStatement(sqlSelect)) {
                psSelect.setInt(1, this.accountNumber);
                try (ResultSet rs = psSelect.executeQuery()) {
                    if (rs.next()) {
                        currentBalance = rs.getDouble("balance");
                    } else {
                        conn.rollback();
                        return false;
                    }
                }
            }
            if (currentBalance >= amount) {
                try (PreparedStatement psUpdate = conn.prepareStatement(sqlUpdate)) {
                    psUpdate.setDouble(1, amount);
                    psUpdate.setInt(2, this.accountNumber);
                    psUpdate.executeUpdate();
                }
                conn.commit();
                notify("Tài khoản " + this.accountNumber + " đã rút - " + amount);
                return true;
            } else {
                conn.rollback();
                return false;
            }
        } catch (SQLException e) {
            throw new RemoteException("Lỗi CSDL khi rút tiền", e);
        }
    }

    @Override
    public Boolean transfer(int destinationAccountNumber, double amount) throws RemoteException {
        // ... (Code của bạn giữ nguyên) ...
        if (amount <= 0 || destinationAccountNumber == this.accountNumber) {
            return false;
        }
        String sqlCheckSource = "SELECT balance FROM Account WHERE account_number = ? FOR UPDATE";
        String sqlCheckDest = "SELECT 1 FROM Account WHERE account_number = ? FOR UPDATE";
        String sqlUpdateSource = "UPDATE Account SET balance = balance - ? WHERE account_number = ?";
        String sqlUpdateDest = "UPDATE Account SET balance = balance + ? WHERE account_number = ?";
        try (Connection conn = DatabaseConnector.getConnection()) {
            conn.setAutoCommit(false);
            double sourceBalance = 0;
            try (PreparedStatement ps = conn.prepareStatement(sqlCheckSource)) {
                ps.setInt(1, this.accountNumber);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        sourceBalance = rs.getDouble("balance");
                    } else {
                        conn.rollback(); return false;
                    }
                }
            }
            if (sourceBalance < amount) {
                conn.rollback(); return false;
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlCheckDest)) {
                ps.setInt(1, destinationAccountNumber);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback(); return false;
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlUpdateSource)) {
                ps.setDouble(1, amount);
                ps.setInt(2, this.accountNumber);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlUpdateDest)) {
                ps.setDouble(1, amount);
                ps.setInt(2, destinationAccountNumber);
                ps.executeUpdate();
            }
            conn.commit();
            if (notificationService != null) {
                notificationService.notifyClients(this.accountNumber, "Chuyển khoản - " + amount + " tới TK " + destinationAccountNumber);
                notificationService.notifyClients(destinationAccountNumber, "Nhận được + " + amount + " từ TK " + this.accountNumber);
            }
            return true;
        } catch (SQLException e) {
            throw new RemoteException("Lỗi CSDL khi chuyển khoản", e);
        }
    }

    @Override
    public int getNumber() throws RemoteException {
        // ... (Code của bạn giữ nguyên) ...
        return this.accountNumber;
    }

    @Override
    public Customer getCustomer() throws RemoteException {
        // ... (Code của bạn giữ nguyên) ...
        String sql = "SELECT c.customer_id, c.name, c.address, c.city " +
                "FROM Customer c " +
                "JOIN Account a ON c.customer_id = a.customer_id " +
                "WHERE a.account_number = ?";
        try (Connection conn = DatabaseConnector.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, this.accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Customer(
                            rs.getString("customer_id"),
                            rs.getString("name"),
                            rs.getString("address"),
                            rs.getString("city")
                    );
                }
            }
        } catch (SQLException e) {
            throw new RemoteException("Lỗi CSDL khi lấy khách hàng", e);
        }
        return null;
    }

    @Override
    public double getBalance() throws RemoteException {
        // ... (Code của bạn giữ nguyên) ...
        String sql = "SELECT balance FROM Account WHERE account_number = ?";
        try (Connection conn = DatabaseConnector.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, this.accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("balance");
                }
            }
        } catch (SQLException e) {
            throw new RemoteException("Lỗi CSDL khi lấy số dư", e);
        }
        throw new RemoteException("Không tìm thấy tài khoản: " + this.accountNumber);
    }

    @Override
    public String toString() {
        // ... (Code của bạn giữ nguyên) ...
        return "AccountImp (DB-driven): " + this.accountNumber;
    }

    // --- PHẦN CODE MỚI ĐƯỢC THÊM VÀO ---

    @Override
    public synchronized void login() throws RemoteException, LoginException {
        String sqlCheck = "SELECT is_locked FROM Account WHERE account_number = ?";
        String sqlLock = "UPDATE Account SET is_locked = TRUE WHERE account_number = ?";

        Connection conn = null; // Khai báo ở ngoài để dùng trong catch/finally
        try {
            conn = DatabaseConnector.getConnection();
            conn.setAutoCommit(false); // Bắt đầu Transaction
            boolean isLocked = false;

            // 1. Kiểm tra trạng thái hiện tại (dùng FOR UPDATE để khóa hàng này)
            try (PreparedStatement ps = conn.prepareStatement(sqlCheck + " FOR UPDATE")) {
                ps.setInt(1, this.accountNumber);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        throw new LoginException("Tài khoản không tồn tại.");
                    }
                    isLocked = rs.getBoolean("is_locked");
                }
            }

            // 2. Nếu đã bị khóa, báo lỗi
            if (isLocked) {
                conn.rollback();
                throw new LoginException("Tài khoản đã được đăng nhập từ nơi khác.");
            }

            // 3. Nếu chưa khóa, thì khóa nó
            try (PreparedStatement ps = conn.prepareStatement(sqlLock)) {
                ps.setInt(1, this.accountNumber);
                ps.executeUpdate();
            }

            conn.commit(); // Hoàn tất Transaction
            System.out.println("[AccountImp " + this.accountNumber + "] Đã KHÓA (Logged in).");

        } catch (SQLException e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            throw new RemoteException("Lỗi CSDL khi login: " + e.getMessage());
        } catch (Exception e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            throw e; // Ném lại lỗi (ví dụ LoginException)
        } finally {
            if (conn != null) try { conn.close(); } catch (SQLException e) { e.printStackTrace(); }
        }
    }

    @Override
    public void logout() throws RemoteException {
        String sqlUnlock = "UPDATE Account SET is_locked = FALSE WHERE account_number = ?";
        try (Connection conn = DatabaseConnector.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sqlUnlock)) {
                ps.setInt(1, this.accountNumber);
                ps.executeUpdate();
            }
            System.out.println("[AccountImp " + this.accountNumber + "] Đã MỞ KHÓA (Logged out).");
        } catch (SQLException e) {
            throw new RemoteException("Lỗi CSDL khi logout: " + e.getMessage());
        }
    }
}