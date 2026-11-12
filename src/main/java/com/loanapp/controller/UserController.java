package com.loanapp.controller;

import com.loanapp.dto.CreateUserRequest;
import com.loanapp.dto.PageResponse;
import com.loanapp.dto.UpdateUserRequest;
import com.loanapp.dto.UserResponse;
import com.loanapp.model.User;
import com.loanapp.service.UserService;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/**
 * User management endpoints (basic CRUD). The PDF asks for createUser and getUserById;
 * list, update and delete complete the CRUD set.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // POST /api/users  ->  201 Created + Location: /api/users/{id}
    @PostMapping
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        User user = userService.createUser(request);
        return ResponseEntity.created(URI.create("/api/users/" + user.getId())).body(UserResponse.from(user));
    }

    // GET /api/users/5
    @GetMapping("/{id}")
    public UserResponse getUserById(@PathVariable long id) {
        return UserResponse.from(userService.getUserById(id));
    }

    // GET /api/users?page=0&size=20&sort=fullName,asc
    @GetMapping
    public PageResponse<UserResponse> listUsers(@ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return PageResponse.from(userService.listUsers(pageable), UserResponse::from);
    }

    // PUT /api/users/5  ->  replaces every field; needs the current version
    @PutMapping("/{id}")
    public UserResponse updateUser(@PathVariable long id, @Valid @RequestBody UpdateUserRequest request) {
        return UserResponse.from(userService.updateUser(id, request));
    }

    // DELETE /api/users/5  ->  204 No Content
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
