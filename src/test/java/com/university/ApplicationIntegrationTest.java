package com.university.sms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Starts the whole application on the in-memory H2 database with the sample data. */
@SpringBootTest(properties = {"app.upload-dir=target/test-uploads", "app.backup-dir=target/test-backups"})
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class ApplicationIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String login(String user, String pw) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + user + "\",\"password\":\"" + pw + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(body).get("token").asText();
    }

    @Test
    void loginAndSearchStudentsWithPagination() throws Exception {
        String admin = login("admin", "admin123");
        mvc.perform(get("/api/students").param("size", "5").param("sort", "firstName,asc").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.totalElements").value(12))
                .andExpect(jsonPath("$.content[0].firstName").value("Aisha"));
    }

    @Test
    void wrongPasswordAndMissingTokenAre401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"nope\"}")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/students")).andExpect(status().isUnauthorized());
    }

    @Test
    void studentCanOnlySeeOwnRecords() throws Exception {
        String student = login("student1", "student123");
        mvc.perform(get("/api/students/1/gpa").header("Authorization", student)).andExpect(status().isOk());
        mvc.perform(get("/api/students/2/gpa").header("Authorization", student)).andExpect(status().isForbidden());
        mvc.perform(get("/api/students").header("Authorization", student)).andExpect(status().isForbidden());
    }

    @Test
    void validationErrorsListTheFields() throws Exception {
        mvc.perform(post("/api/courses").header("Authorization", login("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"\",\"credits\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.code").exists())
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.credits").value("Credits must be at least 1"));
    }

    @Test
    void timetableClashIs409() throws Exception {
        mvc.perform(post("/api/timetable").header("Authorization", login("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"classId\":1,\"courseId\":2,\"dayOfWeek\":\"MONDAY\",\"startTime\":\"10:00\",\"endTime\":\"12:00\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Timetable clash")));
    }

    @Test
    void reportsDashboardAndAuditWork() throws Exception {
        String admin = login("admin", "admin123");
        byte[] pdf = mvc.perform(get("/api/reports/report-card/1").header("Authorization", admin))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
        mvc.perform(get("/api/reports/students.csv").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.startsWith("id,studentNumber")));
        mvc.perform(get("/api/dashboard/summary").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalStudents").isNumber());
        mvc.perform(get("/api/dashboard/at-risk").header("Authorization", admin)).andExpect(status().isOk());

        mvc.perform(put("/api/enrollments/1/grade").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"score\":93}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.letterGrade").value("A"));
        mvc.perform(get("/api/audit-logs").param("action", "UPDATE").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].entityType").value("Enrollment"))
                .andExpect(jsonPath("$.content[0].username").value("admin"));
    }

    @Test
    void backupAndRestoreRoundTrip() throws Exception {
        String admin = login("admin", "admin123");
        String created = mvc.perform(post("/api/admin/backups").header("Authorization", admin))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String file = json.readTree(created).get("fileName").asText();

        String newClass = mvc.perform(post("/api/classes").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Temp class\",\"gradeLevel\":2,\"academicYear\":\"2026/2027\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long tempId = json.readTree(newClass).get("id").asLong();

        mvc.perform(post("/api/admin/backups/" + file + "/restore").header("Authorization", admin))
                .andExpect(status().isOk());
        mvc.perform(get("/api/classes/" + tempId).header("Authorization", login("admin", "admin123")))
                .andExpect(status().isNotFound());

        // ids keep working after a restore
        mvc.perform(post("/api/classes").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"After restore\",\"gradeLevel\":2,\"academicYear\":\"2026/2027\"}"))
                .andExpect(status().isCreated());
        JsonNode list = json.readTree(mvc.perform(get("/api/admin/backups").header("Authorization", admin))
                .andReturn().getResponse().getContentAsString());
        assertThat(list.size()).isGreaterThanOrEqualTo(1);
    }

    /** What the forms on the web page need: accounts, own payments, own submissions, own teacher record. */
    @Test
    void adminManagesAccounts() throws Exception {
        String admin = login("admin", "admin123");
        String created = mvc.perform(post("/api/auth/register").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"temp.parent\",\"password\":\"first123\",\"fullName\":\"Temp\",\"role\":\"PARENT\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = json.readTree(created).get("id").asLong();
        mvc.perform(put("/api/auth/users/" + id).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Temp Parent\",\"password\":\"sec\\\"ond123\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("Temp Parent"));
        mvc.perform(get("/api/audit-logs").param("username", "admin").param("entityType", "Auth")
                        .header("Authorization", admin))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("ond123"))));
        String parent = login("temp.parent", "sec\\\"ond123");
        mvc.perform(delete("/api/auth/users/" + id).header("Authorization", parent)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/auth/users/" + id).header("Authorization", admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/students/mine").header("Authorization", parent)).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/auth/users/1").header("Authorization", admin)).andExpect(status().isBadRequest());
    }

    @Test
    void familySeesOnlyItsOwnPaymentsAndSubmissions() throws Exception {
        String parent = login("parent1", "parent123");
        mvc.perform(get("/api/students/1/payments").header("Authorization", parent))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].reference").value("REF-1000"));
        mvc.perform(get("/api/students/1/submissions").header("Authorization", parent)).andExpect(status().isOk());
        mvc.perform(get("/api/students/3/payments").header("Authorization", parent)).andExpect(status().isForbidden());
        mvc.perform(get("/api/students/3/submissions").header("Authorization", parent)).andExpect(status().isForbidden());
        mvc.perform(get("/api/teachers/me").header("Authorization", login("teacher1", "teacher123")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.staffNumber").value("T001"));
    }

    /** teacher1 teaches CSC101 (course 1) but not MTH101 (course 2). */
    @Test
    void teacherChangesOnlyOwnCourses() throws Exception {
        String admin = login("admin", "admin123"), teacher = login("teacher1", "teacher123");
        long ownExam = firstId("/api/exams?courseId=1", admin), otherExam = firstId("/api/exams?courseId=2", admin);
        long ownWork = firstId("/api/assignments?courseId=1", admin), otherWork = firstId("/api/assignments?courseId=2", admin);
        long ownGrade = firstId("/api/courses/1/enrollments", admin), otherGrade = firstId("/api/courses/2/enrollments", admin);
        String exam = "{\"courseId\":%d,\"title\":\"Quiz\",\"examDate\":\"2031-05-0%d\",\"startTime\":\"09:00\",\"endTime\":\"10:00\",\"maxMarks\":10}";
        String work = "{\"courseId\":%d,\"title\":\"Homework\",\"dueDate\":\"2031-05-01T12:00:00\",\"maxMarks\":10}";
        String mark = "{\"courseId\":%d,\"studentId\":1,\"date\":\"2026-01-05\",\"status\":\"PRESENT\"}";
        String register = "{\"courseId\":%d,\"date\":\"2026-01-05\",\"records\":[{\"studentId\":1,\"status\":\"PRESENT\"}]}";

        // someone else's course: every kind of change is refused, and the message says why
        var refused = java.util.List.of(
                body(post("/api/exams"), exam.formatted(2, 1)), body(put("/api/exams/" + otherExam), exam.formatted(2, 1)),
                body(put("/api/exams/" + ownExam), exam.formatted(2, 1)),    // moving an own exam to another course
                body(put("/api/exams/" + otherExam), exam.formatted(1, 1)),  // taking over an exam of another course
                delete("/api/exams/" + otherExam),
                body(post("/api/assignments"), work.formatted(2)), body(put("/api/assignments/" + otherWork), work.formatted(2)),
                body(put("/api/assignments/" + ownWork), work.formatted(2)), body(put("/api/assignments/" + otherWork), work.formatted(1)),
                delete("/api/assignments/" + otherWork),
                multipart("/api/assignments/" + otherWork + "/submissions").file("file", "x".getBytes()).param("studentId", "1"),
                body(put("/api/enrollments/" + otherGrade + "/grade"), "{\"score\":50}"), delete("/api/enrollments/" + otherGrade),
                body(post("/api/enrollments"), "{\"studentId\":12,\"courseId\":2}"),
                body(post("/api/attendance"), mark.formatted(2)), body(post("/api/attendance/bulk"), register.formatted(2)));
        for (var request : refused) {
            mvc.perform(request.header("Authorization", teacher)).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.message").value("You can only make changes in courses you teach. MTH101 is not one of them."));
        }

        // marking a file handed in for someone else's assignment
        String handedIn = mvc.perform(multipart("/api/assignments/" + otherWork + "/submissions")
                        .file(new org.springframework.mock.web.MockMultipartFile("file", "a.txt", "text/plain", "x".getBytes()))
                        .param("studentId", "1").header("Authorization", admin))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        mvc.perform(body(put("/api/assignments/submissions/" + json.readTree(handedIn).get("id").asLong() + "/grade"), "{\"marks\":1}")
                .header("Authorization", teacher)).andExpect(status().isForbidden());

        // the teacher's own course still works, and an admin may change any course
        mvc.perform(body(put("/api/enrollments/" + ownGrade + "/grade"), "{\"score\":88}").header("Authorization", teacher)).andExpect(status().isOk());
        mvc.perform(body(post("/api/attendance"), mark.formatted(1)).header("Authorization", teacher)).andExpect(status().isCreated());
        mvc.perform(body(put("/api/assignments/" + ownWork), work.formatted(1)).header("Authorization", teacher)).andExpect(status().isOk());
        String created = mvc.perform(body(post("/api/exams"), exam.formatted(1, 2)).header("Authorization", teacher))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        mvc.perform(delete("/api/exams/" + json.readTree(created).get("id").asLong()).header("Authorization", teacher)).andExpect(status().isNoContent());
        mvc.perform(body(put("/api/exams/" + otherExam), exam.formatted(2, 3)).header("Authorization", admin)).andExpect(status().isOk());
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder body(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request, String content) {
        return request.contentType(MediaType.APPLICATION_JSON).content(content);
    }

    private long firstId(String url, String token) throws Exception {
        return json.readTree(mvc.perform(get(url).header("Authorization", token)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get(0).get("id").asLong();
    }

    /** What the "Timetable and exams" page of students and parents uses. */
    @Test
    void familyCanViewButNotChangeTheSchedule() throws Exception {
        for (String token : new String[]{login("student1", "student123"), login("parent1", "parent123")}) {
            for (String url : new String[]{"/api/timetable", "/api/exams", "/api/students/1/enrollments"}) {
                mvc.perform(get(url).header("Authorization", token)).andExpect(status().isOk()).andExpect(jsonPath("$[0].courseId").isNumber());
            }
            mvc.perform(delete("/api/timetable/1").header("Authorization", token)).andExpect(status().isForbidden());
            mvc.perform(delete("/api/exams/1").header("Authorization", token)).andExpect(status().isForbidden());
        }
    }

    @Test
    void timetableIsListedFromMondayToSunday() throws Exception {
        JsonNode rows = json.readTree(mvc.perform(get("/api/timetable").header("Authorization", login("admin", "admin123")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        var days = new java.util.ArrayList<java.time.DayOfWeek>();
        rows.forEach(r -> days.add(java.time.DayOfWeek.valueOf(r.get("dayOfWeek").asText())));
        assertThat(days).hasSizeGreaterThan(4).isSorted();
    }

    @Test
    void webPageFilesArePublic() throws Exception {
        for (String f : new String[]{"/index.html", "/app.js", "/style.css", "/js/ui.js", "/js/admin.js", "/js/schedule.js"}) {
            mvc.perform(get(f)).andExpect(status().isOk());
        }
    }
}
