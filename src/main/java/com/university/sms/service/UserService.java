package com.university.sms.service;

import com.university.sms.security.SecurityUtils;
import com.university.sms.repository.TeacherRepository;
import com.university.sms.repository.StudentRepository;
import com.university.sms.dto.UserUpdateRequest;
import com.university.sms.dto.UserResponse;
import com.university.sms.exception.BadRequestException;
import com.university.sms.exception.ConflictException;
import com.university.sms.exception.ResourceNotFoundException;
import com.university.sms.model.Role;
import com.university.sms.model.User;
import com.university.sms.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, StudentRepository studentRepository,
                       TeacherRepository teacherRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Creates a login account with a BCrypt-hashed password. */
    public User createAccount(String username, String rawPassword, String fullName, String email, Role role) {
        if (username == null || username.isBlank()) throw new BadRequestException("Username is required");
        if (rawPassword == null || rawPassword.length() < 6) {
            throw new BadRequestException("A password of at least 6 characters is required for the login account");
        }
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Username '" + username + "' is already taken");
        }
        if (email != null && !email.isBlank() && userRepository.existsByEmail(email)) {
            throw new ConflictException("A user account with email '" + email + "' already exists");
        }
        User u = new User(username, passwordEncoder.encode(rawPassword), fullName,
                email == null || email.isBlank() ? null : email, role);
        return userRepository.save(u);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> list(Role role) {
        List<User> users = role == null ? userRepository.findAll() : userRepository.findByRole(role);
        return users.stream().map(UserResponse::from).toList();
    }

    /** Changes the name, email and (only when a new one is given) the password. */
    public UserResponse update(Long id, UserUpdateRequest req) {
        User u = findEntity(id);
        String email = req.email() == null || req.email().isBlank() ? null : req.email().trim();
        if (email != null && userRepository.existsByEmailAndIdNot(email, id)) {
            throw new ConflictException("A user account with email '" + email + "' already exists");
        }
        u.setFullName(req.fullName().trim());
        u.setEmail(email);
        if (req.password() != null) u.setPassword(passwordEncoder.encode(req.password()));
        return UserResponse.from(u);
    }

    /** Deletes the login only. The student or teacher record stays, without a login. */
    public void delete(Long id) {
        User u = findEntity(id);
        rejectOwnAccount(u, "delete");
        studentRepository.findByUserId(id).ifPresent(s -> s.setUser(null));
        studentRepository.findByParentId(id).forEach(s -> s.setParent(null));
        teacherRepository.findByUserId(id).ifPresent(t -> t.setUser(null));
        userRepository.delete(u);
    }

    /** Stops an admin from locking themself out. */
    private void rejectOwnAccount(User u, String action) {
        if (u.getUsername().equals(SecurityUtils.currentUsername())) {
            throw new BadRequestException("You cannot " + action + " your own account while you are signed in with it");
        }
    }

    private User findEntity(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    public UserResponse setEnabled(Long id, boolean enabled) {
        User u = findEntity(id);
        if (!enabled) rejectOwnAccount(u, "disable");
        u.setEnabled(enabled);
        return UserResponse.from(u);
    }

    @Transactional(readOnly = true)
    public User getByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User '" + username + "' was not found"));
    }

    public User requireRole(Long userId, Role role) {
        User u = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if (u.getRole() != role) {
            throw new BadRequestException("User " + userId + " must have role " + role + " but has " + u.getRole());
        }
        return u;
    }
}
