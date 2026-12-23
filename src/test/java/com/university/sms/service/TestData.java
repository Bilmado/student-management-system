package com.university.sms.service;

import com.university.sms.model.*;

import java.time.DayOfWeek;
import java.time.LocalTime;

/** Small builders for unit tests. */
final class TestData {

    private TestData() {
    }

    static Student student(long id, String first, String last) {
        Student s = new Student();
        s.setId(id);
        s.setFirstName(first);
        s.setLastName(last);
        s.setStudentNumber("S" + id);
        s.setEmail(first.toLowerCase() + "@test.local");
        s.setStatus(StudentStatus.ACTIVE);
        return s;
    }

    static Course course(long id, String code, int credits) {
        Course c = new Course();
        c.setId(id);
        c.setCode(code);
        c.setTitle(code + " title");
        c.setCredits(credits);
        return c;
    }

    static Enrollment enrollment(long id, Student s, Course c, Double score) {
        Enrollment e = new Enrollment(s, c);
        e.setId(id);
        if (score != null) GradeService.applyScore(e, score);
        return e;
    }

    static SchoolClass schoolClass(long id, String name) {
        SchoolClass c = new SchoolClass();
        c.setId(id);
        c.setName(name);
        return c;
    }

    static Teacher teacher(long id, String first) {
        Teacher t = new Teacher();
        t.setId(id);
        t.setFirstName(first);
        t.setLastName("Teacher");
        return t;
    }

    static TimetableEntry slot(Long id, SchoolClass c, Course co, Teacher t, DayOfWeek d, String from, String to,
                               String room) {
        TimetableEntry e = new TimetableEntry();
        e.setId(id);
        e.setSchoolClass(c);
        e.setCourse(co);
        e.setTeacher(t);
        e.setDayOfWeek(d);
        e.setStartTime(LocalTime.parse(from));
        e.setEndTime(LocalTime.parse(to));
        e.setRoom(room);
        return e;
    }
}
