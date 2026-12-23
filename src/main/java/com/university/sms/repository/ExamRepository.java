package com.university.sms.repository;

import com.university.sms.model.Exam;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ExamRepository extends JpaRepository<Exam, Long> {
    List<Exam> findByExamDate(LocalDate date);
    List<Exam> findByCourseIdOrderByExamDateAsc(Long courseId);
    List<Exam> findAllByOrderByExamDateAscStartTimeAsc();
}
