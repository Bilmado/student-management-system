package com.university.sms.service;

import com.university.sms.dto.TimetableRequest;
import com.university.sms.exception.BadRequestException;
import com.university.sms.exception.ConflictException;
import com.university.sms.model.*;
import com.university.sms.repository.CourseRepository;
import com.university.sms.repository.SchoolClassRepository;
import com.university.sms.repository.TeacherRepository;
import com.university.sms.repository.TimetableEntryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static com.university.sms.service.TestData.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TimetableServiceTest {

    @Mock TimetableEntryRepository timetableRepository;
    @Mock SchoolClassRepository classRepository;
    @Mock CourseRepository courseRepository;
    @Mock TeacherRepository teacherRepository;
    @InjectMocks TimetableService service;

    final SchoolClass classA = schoolClass(1, "A"), classB = schoolClass(2, "B");
    final Teacher grace = teacher(1, "Grace"), dan = teacher(2, "Dan");
    final Course cs = course(1, "CSC101", 3), math = course(2, "MTH101", 3);
    final TimetableEntry existing = slot(10L, classA, cs, grace, DayOfWeek.MONDAY, "09:00", "11:00", "A101");

    @Test
    void overlapRules() {
        assertThat(TimetableService.overlaps(LocalTime.of(9, 0), LocalTime.of(11, 0), LocalTime.of(10, 0), LocalTime.of(12, 0))).isTrue();
        assertThat(TimetableService.overlaps(LocalTime.of(9, 0), LocalTime.of(11, 0), LocalTime.of(11, 0), LocalTime.of(12, 0))).isFalse();
    }

    @Test
    void detectsClassTeacherAndRoomClashes() {
        var sameClass = slot(null, classA, math, dan, DayOfWeek.MONDAY, "10:00", "12:00", "B201");
        var sameTeacher = slot(null, classB, math, grace, DayOfWeek.MONDAY, "10:00", "12:00", "B201");
        var sameRoom = slot(null, classB, math, dan, DayOfWeek.MONDAY, "08:00", "09:30", "a101");

        assertThat(TimetableService.findClashes(sameClass, List.of(existing))).singleElement().asString().startsWith("class A");
        assertThat(TimetableService.findClashes(sameTeacher, List.of(existing))).singleElement().asString().startsWith("teacher Grace");
        assertThat(TimetableService.findClashes(sameRoom, List.of(existing))).singleElement().asString().startsWith("room A101");
    }

    @Test
    void noClashBackToBackOrOtherDayOrSameEntry() {
        var afterwards = slot(null, classA, math, grace, DayOfWeek.MONDAY, "11:00", "12:00", "A101");
        var otherDay = slot(null, classA, math, grace, DayOfWeek.TUESDAY, "09:00", "11:00", "A101");
        var itself = slot(10L, classA, cs, grace, DayOfWeek.MONDAY, "09:30", "11:00", "A101");
        assertThat(TimetableService.findClashes(afterwards, List.of(existing))).isEmpty();
        assertThat(TimetableService.findClashes(otherDay, List.of(existing))).isEmpty();
        assertThat(TimetableService.findClashes(itself, List.of(existing))).isEmpty();
    }

    @Test
    void createRejectsClashWith409() {
        math.setTeacher(dan);
        when(classRepository.findById(1L)).thenReturn(Optional.of(classA));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(math));
        when(timetableRepository.findByDayOfWeek(DayOfWeek.MONDAY)).thenReturn(List.of(existing));

        var req = new TimetableRequest(1L, 2L, null, DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), "B201");
        assertThatThrownBy(() -> service.create(req)).isInstanceOf(ConflictException.class).hasMessageContaining("Timetable clash");
        verify(timetableRepository, never()).save(any());
    }

    @Test
    void createUsesCourseTeacherAndSaves() {
        math.setTeacher(dan);
        when(classRepository.findById(1L)).thenReturn(Optional.of(classA));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(math));
        when(timetableRepository.findByDayOfWeek(DayOfWeek.MONDAY)).thenReturn(List.of(existing));
        when(timetableRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var res = service.create(new TimetableRequest(1L, 2L, null, DayOfWeek.MONDAY, LocalTime.of(11, 0), LocalTime.of(12, 0), "B201"));
        assertThat(res.teacherName()).isEqualTo("Dan Teacher");
    }

    @Test
    void startMustBeBeforeEnd() {
        var req = new TimetableRequest(1L, 2L, null, DayOfWeek.MONDAY, LocalTime.of(12, 0), LocalTime.of(11, 0), null);
        assertThatThrownBy(() -> service.create(req)).isInstanceOf(BadRequestException.class);
    }
}
