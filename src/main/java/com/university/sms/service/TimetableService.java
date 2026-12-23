package com.university.sms.service;

import com.university.sms.dto.TimetableRequest;
import com.university.sms.dto.TimetableResponse;
import com.university.sms.exception.BadRequestException;
import com.university.sms.exception.ConflictException;
import com.university.sms.exception.ResourceNotFoundException;
import com.university.sms.model.Course;
import com.university.sms.model.SchoolClass;
import com.university.sms.model.Teacher;
import com.university.sms.model.TimetableEntry;
import com.university.sms.repository.CourseRepository;
import com.university.sms.repository.SchoolClassRepository;
import com.university.sms.repository.TeacherRepository;
import com.university.sms.repository.TimetableEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Weekly timetable. A new slot is rejected (HTTP 409) when, on the same day and overlapping time,
 * the same class, the same teacher or the same room is already booked.
 */
@Service
@Transactional
public class TimetableService {

    private final TimetableEntryRepository timetableRepository;
    private final SchoolClassRepository classRepository;
    private final CourseRepository courseRepository;
    private final TeacherRepository teacherRepository;

    public TimetableService(TimetableEntryRepository timetableRepository, SchoolClassRepository classRepository,
                            CourseRepository courseRepository, TeacherRepository teacherRepository) {
        this.timetableRepository = timetableRepository;
        this.classRepository = classRepository;
        this.courseRepository = courseRepository;
        this.teacherRepository = teacherRepository;
    }

    public TimetableResponse create(TimetableRequest req) {
        TimetableEntry e = new TimetableEntry();
        apply(e, req);
        ensureNoClash(e);
        return TimetableResponse.from(timetableRepository.save(e));
    }

    public TimetableResponse update(Long id, TimetableRequest req) {
        TimetableEntry e = timetableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable entry", id));
        apply(e, req);
        ensureNoClash(e);
        return TimetableResponse.from(e);
    }

    public void delete(Long id) {
        TimetableEntry e = timetableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable entry", id));
        timetableRepository.delete(e);
    }

    @Transactional(readOnly = true)
    public List<TimetableResponse> list(Long classId, Long teacherId) {
        List<TimetableEntry> entries;
        if (classId != null) entries = timetableRepository.findBySchoolClassIdOrderByDayOfWeekAscStartTimeAsc(classId);
        else if (teacherId != null) entries = timetableRepository.findByTeacherIdOrderByDayOfWeekAscStartTimeAsc(teacherId);
        else entries = timetableRepository.findAllByOrderByDayOfWeekAscStartTimeAsc();
        // The day is stored as text, so the database would put FRIDAY before MONDAY. Sort Monday to Sunday here.
        return entries.stream()
                .sorted(Comparator.comparing(TimetableEntry::getDayOfWeek).thenComparing(TimetableEntry::getStartTime))
                .map(TimetableResponse::from).toList();
    }

    private void apply(TimetableEntry e, TimetableRequest req) {
        if (!req.startTime().isBefore(req.endTime())) {
            throw new BadRequestException("startTime must be before endTime");
        }
        SchoolClass sc = classRepository.findById(req.classId())
                .orElseThrow(() -> new ResourceNotFoundException("Class", req.classId()));
        Course course = courseRepository.findById(req.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course", req.courseId()));
        Teacher teacher = req.teacherId() != null
                ? teacherRepository.findById(req.teacherId())
                    .orElseThrow(() -> new ResourceNotFoundException("Teacher", req.teacherId()))
                : course.getTeacher();
        e.setSchoolClass(sc);
        e.setCourse(course);
        e.setTeacher(teacher);
        e.setDayOfWeek(req.dayOfWeek());
        e.setStartTime(req.startTime());
        e.setEndTime(req.endTime());
        e.setRoom(req.room() == null || req.room().isBlank() ? sc.getRoom() : req.room().trim());
    }

    private void ensureNoClash(TimetableEntry candidate) {
        List<String> clashes = findClashes(candidate, timetableRepository.findByDayOfWeek(candidate.getDayOfWeek()));
        if (!clashes.isEmpty()) {
            throw new ConflictException("Timetable clash: " + String.join("; ", clashes));
        }
    }

    /** Pure function (easy to unit test): describes every clash between the candidate and existing slots. */
    public static List<String> findClashes(TimetableEntry c, List<TimetableEntry> sameDay) {
        List<String> out = new ArrayList<>();
        for (TimetableEntry o : sameDay) {
            if (c.getId() != null && c.getId().equals(o.getId())) continue;
            if (o.getDayOfWeek() != c.getDayOfWeek()) continue;
            if (!overlaps(c.getStartTime(), c.getEndTime(), o.getStartTime(), o.getEndTime())) continue;
            String when = o.getDayOfWeek() + " " + o.getStartTime() + "-" + o.getEndTime();
            if (Objects.equals(o.getSchoolClass().getId(), c.getSchoolClass().getId())) {
                out.add("class " + o.getSchoolClass().getName() + " already has " + o.getCourse().getCode() + " on " + when);
            }
            if (c.getTeacher() != null && o.getTeacher() != null
                    && Objects.equals(o.getTeacher().getId(), c.getTeacher().getId())) {
                out.add("teacher " + o.getTeacher().getFullName() + " already teaches " + o.getCourse().getCode() + " on " + when);
            }
            if (c.getRoom() != null && o.getRoom() != null && !c.getRoom().isBlank()
                    && c.getRoom().equalsIgnoreCase(o.getRoom())) {
                out.add("room " + o.getRoom() + " is already booked for " + o.getCourse().getCode() + " on " + when);
            }
        }
        return out;
    }

    /** Two time ranges overlap when each starts before the other ends (touching edges are fine). */
    public static boolean overlaps(LocalTime s1, LocalTime e1, LocalTime s2, LocalTime e2) {
        return s1.isBefore(e2) && s2.isBefore(e1);
    }
}
