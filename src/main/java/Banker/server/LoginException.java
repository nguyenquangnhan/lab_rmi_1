package Banker.server;

import java.rmi.RemoteException;

/**
 * Exception tùy chỉnh để báo lỗi khi đăng nhập (tài khoản không tồn tại, đã bị khóa)
 */
public class LoginException extends RemoteException {
    public LoginException(String message) {
        super(message);


    }
}