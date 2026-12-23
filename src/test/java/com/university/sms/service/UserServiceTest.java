package com.university.sms.service;

import com.university.sms.dto.UserUpdateRequest;
import com.university.sms.exception.BadRequestException;
import com.university.sms.exception.ConflictException;
import com.university.sms.model.Role;
import com.university.sms.model.Student;
import com.university.sms.model.User;
import com.university.sms.repository.StudentRepository;
import com.university.sms.repository.TeacherRepository;
import com.university.sms.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock UserRepository userRepository;
    @Mock StudentRepository studentRepository;
    @Mock TeacherRepository teacherRepository;
    final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    private UserService service() {
        return new UserService(userRepository, studentRepository, teacherRepository, encoder);
    }

    @Test
    void passwordIsStoredAsBcryptHash() {
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        User u = service().createAccount("ann", "secret1", "Ann", null, Role.STUDENT);
        assertThat(u.getPassword()).startsWith("$2").isNotEqualTo("secret1");
        assertThat(encoder.matches("secret1", u.getPassword())).isTrue();
    }

    @Test
    void duplicateUsernameRejected() {
        when(userRepository.existsByUsername("ann")).thenReturn(true);
        assertThatThrownBy(() -> service()
                .createAccount("ann", "secret1", "Ann", null, Role.STUDENT)).isInstanceOf(ConflictException.class);
    }

    @Test
    void shortPasswordRejected() {
        assertThatThrownBy(() -> service()
                .createAccount("ann", "123", "Ann", null, Role.STUDENT)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void updateKeepsThePasswordWhenNoneIsGiven() {
        User u = new User("ann", encoder.encode("secret1"), "Ann", "ann@test.local", Role.PARENT);
        when(userRepository.findById(5L)).thenReturn(Optional.of(u));
        service().update(5L, new UserUpdateRequest("Ann Lee", "", null));
        assertThat(u.getFullName()).isEqualTo("Ann Lee");
        assertThat(u.getEmail()).isNull();
        assertThat(encoder.matches("secret1", u.getPassword())).isTrue();

        service().update(5L, new UserUpdateRequest("Ann Lee", null, "newpass1"));
        assertThat(encoder.matches("newpass1", u.getPassword())).isTrue();
    }

    @Test
    void deleteUnlinksChildrenAndKeepsThem() {
        User parent = new User("mum", "hash", "Mum", null, Role.PARENT);
        Student child = TestData.student(1, "Ann", "Lee");
        child.setParent(parent);
        when(userRepository.findById(7L)).thenReturn(Optional.of(parent));
        when(studentRepository.findByParentId(7L)).thenReturn(List.of(child));
        service().delete(7L);
        assertThat(child.getParent()).isNull();
        verify(userRepository).delete(parent);
    }

    @Test
    void ownAccountCannotBeDeletedOrDisabled() {
        // nobody is logged in here, so the current user is called "system"
        User me = new User("system", "hash", "Me", null, Role.ADMIN);
        when(userRepository.findById(1L)).thenReturn(Optional.of(me));
        assertThatThrownBy(() -> service().delete(1L)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service().setEnabled(1L, false)).isInstanceOf(BadRequestException.class);
        verify(userRepository, never()).delete(any());
    }
}
