package com.university.sms.config;

import com.university.sms.model.*;
import com.university.sms.repository.*;
import com.university.sms.service.GradeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Inserts sample data the first time the app starts (when the users table is empty),
 * so the API and dashboard have something to show straight away.
 * Turn off with app.seed.enabled=false.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final AppProperties props;
    private final PasswordEncoder encoder;
    private final UserRepository users;
    private final TeacherRepository teachers;
    private final SchoolClassRepository classes;
    private final StudentRepository students;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final AttendanceRepository attendance;
    private final TimetableEntryRepository timetable;
    private final ExamRepository exams;
    private final AssignmentRepository assignments;
    private final FeeRepository fees;
    private final PaymentRepository payments;

    public DataSeeder(AppProperties props, PasswordEncoder encoder, UserRepository users, TeacherRepository teachers,
                      SchoolClassRepository classes, StudentRepository students, CourseRepository courses,
                      EnrollmentRepository enrollments, AttendanceRepository attendance,
                      TimetableEntryRepository timetable, ExamRepository exams, AssignmentRepository assignments,
                      FeeRepository fees, PaymentRepository payments) {
        this.props = props;
        this.encoder = encoder;
        this.users = users;
        this.teachers = teachers;
        this.classes = classes;
        this.students = students;
        this.courses = courses;
        this.enrollments = enrollments;
        this.attendance = attendance;
        this.timetable = timetable;
        this.exams = exams;
        this.assignments = assignments;
        this.fees = fees;
        this.payments = payments;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!props.getSeed().isEnabled() || users.count() > 0) return;
        log.info("Empty database detected: inserting sample data...");
        Random rnd = new Random(42); // fixed seed = same sample data every time

        // ---- login accounts
        User admin = user("admin", "admin123", "System Administrator", "admin@school.local", Role.ADMIN);
        User t1u = user("teacher1", "teacher123", "Grace Okafor", "grace.okafor@school.local", Role.TEACHER);
        User t2u = user("teacher2", "teacher123", "Daniel Mensah", "daniel.mensah@school.local", Role.TEACHER);
        User s1u = user("student1", "student123", "Amara Johnson", "amara.johnson@student.school.local", Role.STUDENT);
        User p1u = user("parent1", "parent123", "Linda Johnson", "linda.johnson@parent.school.local", Role.PARENT);

        // ---- teachers
        Teacher t1 = teacher("T001", "Grace", "Okafor", "Computer Science", t1u);
        Teacher t2 = teacher("T002", "Daniel", "Mensah", "Mathematics", t2u);
        Teacher t3 = teacher("T003", "Sarah", "Williams", "Sciences", null);

        // ---- classes
        SchoolClass a = schoolClass("Year 1 - Group A", "A101", t1);
        SchoolClass b = schoolClass("Year 1 - Group B", "B201", t2);

        // ---- courses
        Course csc101 = course("CSC101", "Introduction to Programming", 3, t1, a);
        Course mth101 = course("MTH101", "Calculus I", 4, t2, a);
        Course phy101 = course("PHY101", "Physics I", 3, t3, a);
        Course csc102 = course("CSC102", "Fundamentals of Programming", 3, t1, b);
        Course mth102 = course("MTH102", "Linear Algebra", 3, t2, b);
        Course eng101 = course("ENG101", "Communication Skills", 2, t3, b);

        // ---- students: 6 per class. "weak" students get low scores and attendance to show at-risk features.
        String[][] names = {
                {"Amara", "Johnson", "F"}, {"Kwame", "Johnson", "M"}, {"Chen", "Wei", "M"}, {"Fatima", "Bello", "F"},
                {"Lucas", "Silva", "M"}, {"Zainab", "Okoro", "F"}, {"Noah", "Brown", "M"}, {"Aisha", "Khan", "F"},
                {"Ethan", "Mwangi", "M"}, {"Sofia", "Garcia", "F"}, {"David", "Adeyemi", "M"}, {"Mia", "Novak", "F"}};
        List<Student> all = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            Student s = new Student();
            s.setStudentNumber(String.format("S2026%03d", i + 1));
            s.setFirstName(names[i][0]);
            s.setLastName(names[i][1]);
            s.setEmail((names[i][0] + "." + names[i][1]).toLowerCase() + "@student.school.local");
            s.setGender("F".equals(names[i][2]) ? Gender.FEMALE : Gender.MALE);
            s.setDateOfBirth(LocalDate.of(2006 + rnd.nextInt(2), 1 + rnd.nextInt(12), 1 + rnd.nextInt(28)));
            s.setPhone("+1 555 01" + String.format("%02d", i));
            s.setAddress((10 + i) + " Campus Road");
            s.setEnrollmentDate(LocalDate.now().minusMonths(3));
            s.setSchoolClass(i < 6 ? a : b);
            if (i == 0) s.setUser(s1u);
            if (i <= 1) s.setParent(p1u);
            all.add(students.save(s));
        }

        // ---- enrollments + grades
        LocalDate today = LocalDate.now();
        for (int i = 0; i < all.size(); i++) {
            Student s = all.get(i);
            boolean weak = (i == 5 || i == 11);
            List<Course> list = i < 6 ? List.of(csc101, mth101, phy101) : List.of(csc102, mth102, eng101);
            double ability = weak ? 48 + rnd.nextInt(8) : 72 + rnd.nextInt(22);
            for (Course c : list) {
                Enrollment e = new Enrollment(s, c);
                e.setEnrolledOn(s.getEnrollmentDate());
                double score = Math.max(0, Math.min(100, Math.round((ability + rnd.nextGaussian() * 6) * 10) / 10.0));
                GradeService.applyScore(e, score);
                enrollments.save(e);

                // ---- attendance for the last 20 school days
                LocalDate d = today;
                int days = 0;
                while (days < 20) {
                    d = d.minusDays(1);
                    if (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) continue;
                    days++;
                    double r = rnd.nextDouble();
                    double presentChance = weak ? 0.55 : 0.88;
                    AttendanceStatus st = r < presentChance ? AttendanceStatus.PRESENT
                            : r < presentChance + 0.05 ? AttendanceStatus.LATE
                            : r < presentChance + 0.08 ? AttendanceStatus.EXCUSED : AttendanceStatus.ABSENT;
                    Attendance at = new Attendance();
                    at.setStudent(s);
                    at.setCourse(c);
                    at.setDate(d);
                    at.setStatus(st);
                    at.setRecordedBy(c.getTeacher() == null || c.getTeacher().getUser() == null
                            ? "admin" : c.getTeacher().getUser().getUsername());
                    attendance.save(at);
                }
            }
        }

        // ---- timetable (no clashes)
        slot(a, csc101, t1, DayOfWeek.MONDAY, "09:00", "11:00", "A101");
        slot(a, mth101, t2, DayOfWeek.TUESDAY, "09:00", "11:00", "A101");
        slot(a, phy101, t3, DayOfWeek.WEDNESDAY, "09:00", "11:00", "LAB-1");
        slot(a, mth101, t2, DayOfWeek.THURSDAY, "11:00", "13:00", "A101");
        slot(b, csc102, t1, DayOfWeek.MONDAY, "11:00", "13:00", "LAB-2");
        slot(b, mth102, t2, DayOfWeek.WEDNESDAY, "11:00", "13:00", "B201");
        slot(b, eng101, t3, DayOfWeek.THURSDAY, "09:00", "11:00", "B201");
        slot(b, csc102, t1, DayOfWeek.FRIDAY, "09:00", "11:00", "LAB-2");

        // ---- exams
        exam(csc101, "Final Exam", today.plusDays(30), "09:00", "11:00", "HALL-1");
        exam(mth101, "Final Exam", today.plusDays(31), "09:00", "12:00", "HALL-1");
        exam(phy101, "Final Exam", today.plusDays(32), "09:00", "11:00", "HALL-1");
        exam(csc102, "Final Exam", today.plusDays(30), "13:00", "15:00", "HALL-1");
        exam(mth102, "Final Exam", today.plusDays(31), "13:00", "15:00", "HALL-2");
        exam(eng101, "Final Exam", today.plusDays(33), "09:00", "10:30", "HALL-2");

        // ---- assignments
        assignment(csc101, "Hello World in Java", "Write, compile and run your first Java program.", today.plusDays(7));
        assignment(mth101, "Problem Set 1", "Limits and derivatives, questions 1-20.", today.minusDays(3));
        assignment(csc102, "Student Grade Calculator", "Write a program that converts scores to letter grades.", today.plusDays(14));

        // ---- fees and payments
        for (int i = 0; i < all.size(); i++) {
            Fee f = new Fee();
            f.setStudent(all.get(i));
            f.setDescription("Tuition 2026/2027 - Semester 1");
            f.setAmount(new BigDecimal("1500.00"));
            f.setDueDate(today.minusDays(10));
            f = fees.save(f);
            BigDecimal paid = i % 3 == 0 ? new BigDecimal("1500.00") : i % 3 == 1 ? new BigDecimal("750.00") : BigDecimal.ZERO;
            if (paid.signum() > 0) {
                Payment p = new Payment();
                p.setFee(f);
                p.setAmount(paid);
                p.setPaymentDate(today.minusDays(20));
                p.setMethod(i % 2 == 0 ? PaymentMethod.BANK_TRANSFER : PaymentMethod.CARD);
                p.setReference("REF-" + (1000 + i));
                p.setRecordedBy(admin.getUsername());
                payments.save(p);
                f.setAmountPaid(paid);
                f.setStatus(paid.compareTo(f.getAmount()) >= 0 ? FeeStatus.PAID : FeeStatus.PARTIALLY_PAID);
            }
            Fee lab = new Fee();
            lab.setStudent(all.get(i));
            lab.setDescription("Lab and library fee");
            lab.setAmount(new BigDecimal("200.00"));
            lab.setDueDate(today.plusDays(20));
            fees.save(lab);
        }
        log.info("Sample data ready: {} students, {} teachers, {} courses. Log in as admin / admin123.",
                students.count(), teachers.count(), courses.count());
    }

    private User user(String username, String pw, String name, String email, Role role) {
        return users.save(new User(username, encoder.encode(pw), name, email, role));
    }

    private Teacher teacher(String no, String first, String last, String dept, User u) {
        Teacher t = new Teacher();
        t.setStaffNumber(no);
        t.setFirstName(first);
        t.setLastName(last);
        t.setEmail((first + "." + last).toLowerCase() + "@school.local");
        t.setDepartment(dept);
        t.setPhone("+1 555 02" + no.substring(2));
        t.setHireDate(LocalDate.now().minusYears(3));
        t.setUser(u);
        return teachers.save(t);
    }

    private SchoolClass schoolClass(String name, String room, Teacher classTeacher) {
        SchoolClass c = new SchoolClass();
        c.setName(name);
        c.setGradeLevel(1);
        c.setAcademicYear("2026/2027");
        c.setRoom(room);
        c.setCapacity(40);
        c.setClassTeacher(classTeacher);
        return classes.save(c);
    }

    private Course course(String code, String title, int credits, Teacher t, SchoolClass c) {
        Course co = new Course();
        co.setCode(code);
        co.setTitle(title);
        co.setDescription(title + " (sample course)");
        co.setCredits(credits);
        co.setTeacher(t);
        co.setSchoolClass(c);
        return courses.save(co);
    }

    private void slot(SchoolClass c, Course co, Teacher t, DayOfWeek day, String from, String to, String room) {
        TimetableEntry e = new TimetableEntry();
        e.setSchoolClass(c);
        e.setCourse(co);
        e.setTeacher(t);
        e.setDayOfWeek(day);
        e.setStartTime(LocalTime.parse(from));
        e.setEndTime(LocalTime.parse(to));
        e.setRoom(room);
        timetable.save(e);
    }

    private void exam(Course c, String title, LocalDate date, String from, String to, String room) {
        Exam e = new Exam();
        e.setCourse(c);
        e.setTitle(title);
        e.setExamDate(date);
        e.setStartTime(LocalTime.parse(from));
        e.setEndTime(LocalTime.parse(to));
        e.setRoom(room);
        e.setMaxMarks(100);
        exams.save(e);
    }

    private void assignment(Course c, String title, String desc, LocalDate due) {
        Assignment a = new Assignment();
        a.setCourse(c);
        a.setTitle(title);
        a.setDescription(desc);
        a.setDueDate(LocalDateTime.of(due, LocalTime.of(23, 59)));
        a.setMaxMarks(20);
        assignments.save(a);
    }
}
