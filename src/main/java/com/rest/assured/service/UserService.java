package com.rest.assured.service;

import java.util.List;

import com.rest.assured.ui.model.User;
import org.springframework.security.core.userdetails.UserDetailsService;

public interface UserService extends UserDetailsService {
    User createUser(User user);
    User getUser(String userId);
    List<User> getUsers(int page, int limit);
}
