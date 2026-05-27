package com.trabalhomontanha.gamerzone.service;

import com.trabalhomontanha.gamerzone.dao.UserDAO;
import com.trabalhomontanha.gamerzone.model.User;
import org.mindrot.jbcrypt.BCrypt;

public class AuthService {
    
    private final UserDAO userDAO = new UserDAO();

    public boolean register(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.length() < 4) {
            return false;
        }
        String hash = BCrypt.hashpw(password, BCrypt.gensalt());
        return userDAO.createUser(username.trim(), hash);
    }

    public User login(String username, String password) {
        if (username == null || password == null) return null;
        
        User user = userDAO.findByUsername(username.trim());
        if (user == null) return null;
        
        if (!BCrypt.checkpw(password, user.getPasswordHash())) return null;
        
        return user;
    }
}