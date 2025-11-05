package Banker.server;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface Account extends Remote {

    Boolean deposit(double ammount) throws RemoteException;
    Boolean withdraw(double ammount) throws RemoteException;
    Boolean transfer(int destinationAccountNumber, double amount) throws RemoteException;
    int getNumber() throws RemoteException;
    Customer getCustomer() throws RemoteException;
    double getBalance() throws RemoteException;

    /**
     * MỚI: Khóa tài khoản khi đăng nhập.
     * Ném ra LoginException nếu tài khoản đã bị khóa.
     */
    void login() throws RemoteException, LoginException;

    /**
     * MỚI: Mở khóa tài khoản khi thoát.
     */
    void logout() throws RemoteException;
}