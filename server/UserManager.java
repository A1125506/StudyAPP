package server;

import java.util.HashMap;

public class UserManager {

    private HashMap<String, String> users = new HashMap<>();

    public synchronized boolean register(String userId, String password) {
        if (users.containsKey(userId)) {
            return false; // 帳號已存在
        }
        users.put(userId, password);
        return true;
    }

    public synchronized boolean login(String userId, String password) {
        if (!users.containsKey(userId)) {
            return false; // 帳號不存在
        }
        return users.get(userId).equals(password);
    }
}
