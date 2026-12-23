package com.university.sms.repository;

import com.university.sms.model.TimetableEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.util.List;

public interface TimetableEntryRepository extends JpaRepository<TimetableEntry, Long> {
    List<TimetableEntry> findByDayOfWeek(DayOfWeek dayOfWeek);
    List<TimetableEntry> findBySchoolClassIdOrderByDayOfWeekAscStartTimeAsc(Long classId);
    List<TimetableEntry> findByTeacherIdOrderByDayOfWeekAscStartTimeAsc(Long teacherId);
    List<TimetableEntry> findAllByOrderByDayOfWeekAscStartTimeAsc();
}
