package com.example.astaonline.controllers;

import com.example.astaonline.entities.User;
import com.example.astaonline.services.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public User creaUtente(@RequestBody User nuovo) {
        return userService.creaUtente(nuovo);
    }

    @GetMapping("/{id}")
    public User getUtente(@PathVariable Long id) {
        return userService.trovaUtente(id);
    }
}
