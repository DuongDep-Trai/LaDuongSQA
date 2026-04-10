package com.klearn.controller;

import com.klearn.model.User;
import com.klearn.model.UserProgress;
import com.klearn.repository.UserProgressRepository;
import com.klearn.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAttributes {

    private final AuthService authService;
    private final UserProgressRepository userProgressRepository;

    @ModelAttribute("user")
    public User currentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        return authService.findByEmail(authentication.getName());
    }

    @ModelAttribute("progress")
    public UserProgress currentProgress(@ModelAttribute("user") User user) {
        if (user == null) {
            return null;
        }
        return userProgressRepository.findByUser(user).orElse(null);
    }

    @ModelAttribute("currentUserId")
    public Long currentUserId(@ModelAttribute("user") User user) {
        return user != null ? user.getUserId() : null;
    }
}
