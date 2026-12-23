package com.university.sms.service;

import com.university.sms.dto.StudentRequest;
import com.university.sms.exception.ConflictException;
import com.university.sms.exception.ResourceNotFoundException;
import com.university.sms.model.Role;
import com.university.sms.model.Student;
import com.university.sms.model.StudentStatus;
import com.university.sms.model.User;
import com.university.sms.repository.SchoolClassRepository;
import com.university.sms.repository.StudentRepository;
import com.university.sms.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock StudentRepository studentRepository;
    @Mock SchoolClassRepository classRepository;
    @Mock UserRepository userRepository;
    @Mock UserService userService;
    @InjectMocks StudentService service;

    private StudentRequest request(String username, String password) {
        return new StudentRequest("S100", " Ann ", "Lee", "ann@test.local", null, null, null, null, null, null,
                null, null, username, password);
    }

    @Test
    void createTrimsNamesDefaultsStatusAndSaves() {
        when(studentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        var res = service.create(request(null, null));
        assertThat(res.firstName()).isEqualTo("Ann");
        assertThat(res.status()).isEqualTo(StudentStatus.ACTIVE);
        assertThat(res.enrollmentDate()).isNotNull();
        verifyNoInteractions(userService);
    }

    @Test
    void createWithUsernameCreatesStudentLogin() {
        User account = new User("ann", "hash", "Ann Lee", "ann@test.local", Role.STUDENT);
        when(userService.createAccount("ann", "secret1", "Ann Lee", "ann@test.local", Role.STUDENT)).thenReturn(account);
        when(studentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.create(request("ann", "secret1")).username()).isEqualTo("ann");
    }

    @Test
    void duplicateStudentNumberIsRejected() {
        when(studentRepository.existsByStudentNumber("S100")).thenReturn(true);
        assertThatThrownBy(() -> service.create(request(null, null)))
                .isInstanceOf(ConflictException.class).hasMessageContaining("S100");
        verify(studentRepository, never()).save(any());
    }

    @Test
    void duplicateEmailIsRejected() {
        when(studentRepository.existsByEmail("ann@test.local")).thenReturn(true);
        assertThatThrownBy(() -> service.create(request(null, null))).isInstanceOf(ConflictException.class);
    }

    @Test
    void unknownIdGives404() {
        when(studentRepository.findById(42L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get(42L)).isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Student with id 42 was not found");
    }

    @Test
    void deleteAlsoRemovesLoginAccount() {
        Student s = TestData.student(1, "Ann", "Lee");
        User account = new User("ann", "hash", "Ann Lee", null, Role.STUDENT);
        s.setUser(account);
        when(studentRepository.findById(1L)).thenReturn(Optional.of(s));
        service.delete(1L);
        verify(studentRepository).delete(s);
        verify(userRepository).delete(account);
    }
}
