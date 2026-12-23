package com.university.sms.service;

import com.university.sms.dto.ExamRequest;
import com.university.sms.dto.ExamResponse;
import com.university.sms.exception.BadRequestException;
import com.university.sms.exception.ConflictException;
import com.university.sms.exception.ResourceNotFoundException;
import com.university.sms.model.Course;
import com.university.sms.model.Exam;
import com.university.sms.repository.CourseRepository;
import com.university.sms.repository.ExamRepository;
import com.university.sms.security.AccessGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Exam schedule with clash detection (same class or same room at overlapping times on the same date). */
@Service
@Transactional
public class ExamService {

    private final ExamRepository examRepository;
    private final CourseRepository courseRepository;

    public ExamService(ExamRepository examRepository, CourseRepository courseRepository) {
        this.examRepository = examRepository;
        this.courseRepository = courseRepository;
    }

    public ExamResponse create(ExamRequest req) {
        Exam e = new Exam();
        apply(e, req);
        ensureNoClash(e);
        return ExamResponse.from(examRepository.save(e));
    }

    public ExamResponse update(Long id, ExamRequest req) {
        Exam e = examRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Exam", id));
        AccessGuard.requireOwnCourse(e.getCourse());
        apply(e, req);
        ensureNoClash(e);
        return ExamResponse.from(e);
    }

    public void delete(Long id) {
        Exam e = examRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Exam", id));
        AccessGuard.requireOwnCourse(e.getCourse());
        examRepository.delete(e);
    }

    @Transactional(readOnly = true)
    public ExamResponse get(Long id) {
        return ExamResponse.from(examRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Exam", id)));
    }

    @Transactional(readOnly = true)
    public List<ExamResponse> list(Long courseId) {
        List<Exam> exams = courseId == null ? examRepository.findAllByOrderByExamDateAscStartTimeAsc()
                : examRepository.findByCourseIdOrderByExamDateAsc(courseId);
        return exams.stream().map(ExamResponse::from).toList();
    }

    private void apply(Exam e, ExamRequest req) {
        if (!req.startTime().isBefore(req.endTime())) throw new BadRequestException("startTime must be before endTime");
        Course course = courseRepository.findById(req.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course", req.courseId()));
        AccessGuard.requireOwnCourse(course);
        e.setCourse(course);
        e.setTitle(req.title().trim());
        e.setExamDate(req.examDate());
        e.setStartTime(req.startTime());
        e.setEndTime(req.endTime());
        e.setRoom(req.room());
        e.setMaxMarks(req.maxMarks());
    }

    private void ensureNoClash(Exam c) {
        List<String> out = new ArrayList<>();
        for (Exam o : examRepository.findByExamDate(c.getExamDate())) {
            if (c.getId() != null && c.getId().equals(o.getId())) continue;
            if (!TimetableService.overlaps(c.getStartTime(), c.getEndTime(), o.getStartTime(), o.getEndTime())) continue;
            String when = o.getExamDate() + " " + o.getStartTime() + "-" + o.getEndTime();
            var cc = c.getCourse().getSchoolClass();
            var oc = o.getCourse().getSchoolClass();
            if (cc != null && oc != null && Objects.equals(cc.getId(), oc.getId())) {
                out.add("class " + cc.getName() + " already sits " + o.getCourse().getCode() + " on " + when);
            }
            if (c.getRoom() != null && !c.getRoom().isBlank() && c.getRoom().equalsIgnoreCase(o.getRoom())) {
                out.add("room " + o.getRoom() + " is already booked for " + o.getCourse().getCode() + " on " + when);
            }
        }
        if (!out.isEmpty()) throw new ConflictException("Exam clash: " + String.join("; ", out));
    }
}
