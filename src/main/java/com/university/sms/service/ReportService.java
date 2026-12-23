package com.university.sms.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.university.sms.dto.*;
import com.university.sms.model.*;
import com.university.sms.repository.AttendanceRepository;
import com.university.sms.repository.EnrollmentRepository;
import com.university.sms.repository.FeeRepository;
import com.university.sms.repository.StudentRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/** PDF report cards and CSV exports. */
@Service
@Transactional(readOnly = true)
public class ReportService {

    private final StudentService studentService;
    private final GradeService gradeService;
    private final AttendanceService attendanceService;
    private final RiskService riskService;
    private final StudentRepository studentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final FeeRepository feeRepository;

    public ReportService(StudentService studentService, GradeService gradeService,
                         AttendanceService attendanceService, RiskService riskService,
                         StudentRepository studentRepository, EnrollmentRepository enrollmentRepository,
                         AttendanceRepository attendanceRepository, FeeRepository feeRepository) {
        this.studentService = studentService;
        this.gradeService = gradeService;
        this.attendanceService = attendanceService;
        this.riskService = riskService;
        this.studentRepository = studentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.feeRepository = feeRepository;
    }

    // ------------------------------------------------------------------ PDF

    public byte[] reportCard(Long studentId) {
        Student s = studentService.findEntity(studentId);
        GpaResponse gpa = gradeService.calculateGpa(s);
        AttendanceSummary att = attendanceService.summary(studentId);
        Integer rank = gradeService.classRankOf(s);
        RiskAssessment risk = riskService.assess(s);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 40, 40, 40, 40);
        PdfWriter.getInstance(doc, out);
        doc.open();

        Font title = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(30, 60, 120));
        Font bold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
        Font normal = FontFactory.getFont(FontFactory.HELVETICA, 10);

        Paragraph h = new Paragraph("STUDENT REPORT CARD", title);
        h.setAlignment(Element.ALIGN_CENTER);
        doc.add(h);
        Paragraph sub = new Paragraph("Generated on " + LocalDate.now(), normal);
        sub.setAlignment(Element.ALIGN_CENTER);
        sub.setSpacingAfter(16);
        doc.add(sub);

        PdfPTable info = new PdfPTable(4);
        info.setWidthPercentage(100);
        addInfo(info, "Name", s.getFullName(), bold, normal);
        addInfo(info, "Student No.", s.getStudentNumber(), bold, normal);
        addInfo(info, "Class", s.getSchoolClass() == null ? "-" : s.getSchoolClass().getName(), bold, normal);
        addInfo(info, "Academic Year", s.getSchoolClass() == null ? "-" : s.getSchoolClass().getAcademicYear(), bold, normal);
        addInfo(info, "Email", s.getEmail(), bold, normal);
        addInfo(info, "Status", s.getStatus().name(), bold, normal);
        info.setSpacingAfter(16);
        doc.add(info);

        PdfPTable grades = new PdfPTable(new float[]{1.2f, 3f, 1f, 1f, 1f, 1f});
        grades.setWidthPercentage(100);
        for (String col : List.of("Code", "Course", "Credits", "Score", "Grade", "Points")) {
            PdfPCell c = new PdfPCell(new Phrase(col, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE)));
            c.setBackgroundColor(new Color(30, 60, 120));
            c.setPadding(5);
            grades.addCell(c);
        }
        for (EnrollmentResponse e : gpa.courses()) {
            grades.addCell(cell(e.courseCode(), normal));
            grades.addCell(cell(e.courseTitle(), normal));
            grades.addCell(cell(String.valueOf(e.credits()), normal));
            grades.addCell(cell(e.score() == null ? "-" : String.format("%.1f", e.score()), normal));
            grades.addCell(cell(e.letterGrade() == null ? "-" : e.letterGrade(), normal));
            grades.addCell(cell(e.gradePoint() == null ? "-" : String.format("%.1f", e.gradePoint()), normal));
        }
        grades.setSpacingAfter(16);
        doc.add(grades);

        PdfPTable summary = new PdfPTable(4);
        summary.setWidthPercentage(100);
        addInfo(summary, "GPA (4.0 scale)", String.format("%.2f", gpa.gpa()), bold, normal);
        addInfo(summary, "Credits earned", String.valueOf(gpa.totalCredits()), bold, normal);
        addInfo(summary, "Class rank", rank == null ? "-" : String.valueOf(rank), bold, normal);
        addInfo(summary, "Attendance", String.format("%.1f%%", att.percentage()), bold, normal);
        addInfo(summary, "Present / Late", att.present() + " / " + att.late(), bold, normal);
        addInfo(summary, "Absent / Excused", att.absent() + " / " + att.excused(), bold, normal);
        summary.setSpacingAfter(16);
        doc.add(summary);

        String remark = switch (risk.riskLevel()) {
            case LOW -> "Good standing. Keep up the good work.";
            case MEDIUM -> "Needs attention: " + String.join("; ", risk.reasons()) + ".";
            case HIGH -> "At risk: " + String.join("; ", risk.reasons()) + ". A meeting with the class teacher is recommended.";
        };
        doc.add(new Paragraph("Remarks: " + remark, normal));
        doc.close();
        return out.toByteArray();
    }

    private static PdfPCell cell(String text, Font f) {
        PdfPCell c = new PdfPCell(new Phrase(text == null ? "" : text, f));
        c.setPadding(4);
        return c;
    }

    private static void addInfo(PdfPTable t, String label, String value, Font bold, Font normal) {
        PdfPCell l = cell(label, bold);
        l.setBackgroundColor(new Color(235, 240, 250));
        t.addCell(l);
        t.addCell(cell(value, normal));
    }

    // ------------------------------------------------------------------ CSV

    public byte[] studentsCsv() {
        return csv(new String[]{"id", "studentNumber", "firstName", "lastName", "email", "phone", "gender",
                "dateOfBirth", "class", "status", "gpa"}, p -> {
            for (Student s : studentRepository.findAll()) {
                p.printRecord(s.getId(), s.getStudentNumber(), s.getFirstName(), s.getLastName(), s.getEmail(),
                        s.getPhone(), s.getGender(), s.getDateOfBirth(),
                        s.getSchoolClass() == null ? "" : s.getSchoolClass().getName(), s.getStatus(),
                        gradeService.calculateGpa(s).gpa());
            }
        });
    }

    public byte[] gradesCsv() {
        return csv(new String[]{"studentNumber", "student", "courseCode", "course", "credits", "score",
                "letterGrade", "gradePoint"}, p -> {
            for (Enrollment e : enrollmentRepository.findAll()) {
                p.printRecord(e.getStudent().getStudentNumber(), e.getStudent().getFullName(), e.getCourse().getCode(),
                        e.getCourse().getTitle(), e.getCourse().getCredits(), e.getScore(), e.getLetterGrade(),
                        e.getGradePoint());
            }
        });
    }

    public byte[] attendanceCsv() {
        return csv(new String[]{"date", "studentNumber", "student", "courseCode", "status", "remarks", "recordedBy"}, p -> {
            for (Attendance a : attendanceRepository.findAll()) {
                p.printRecord(a.getDate(), a.getStudent().getStudentNumber(), a.getStudent().getFullName(),
                        a.getCourse().getCode(), a.getStatus(), a.getRemarks(), a.getRecordedBy());
            }
        });
    }

    public byte[] feesCsv() {
        return csv(new String[]{"feeId", "studentNumber", "student", "description", "amount", "amountPaid",
                "balance", "dueDate", "status"}, p -> {
            for (Fee f : feeRepository.findAll()) {
                p.printRecord(f.getId(), f.getStudent().getStudentNumber(), f.getStudent().getFullName(),
                        f.getDescription(), f.getAmount(), f.getAmountPaid(), f.getBalance(), f.getDueDate(),
                        f.getStatus());
            }
        });
    }

    @FunctionalInterface
    private interface RowWriter {
        void write(CSVPrinter printer) throws IOException;
    }

    private byte[] csv(String[] header, RowWriter rows) {
        StringWriter sw = new StringWriter();
        try (CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.builder().setHeader(header).get())) {
            rows.write(printer);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return sw.toString().getBytes(StandardCharsets.UTF_8);
    }
}
