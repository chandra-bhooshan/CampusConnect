package com.campusconnect.service;

import com.campusconnect.model.Course;
import com.campusconnect.model.Enrollment;
import com.campusconnect.model.Student;
import com.campusconnect.model.TranscriptCredential;
import com.campusconnect.repository.CourseRepository;
import com.campusconnect.repository.EnrollmentRepository;
import com.campusconnect.repository.StudentRepository;
import com.campusconnect.repository.TranscriptCredentialRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@Transactional
public class AiAgentService {

    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final TranscriptCredentialRepository credentialRepository;
    private final EnrollmentService enrollmentService;

    @Value("${ai.gemini.api-key:}")
    private String geminiApiKey;

    public AiAgentService(StudentRepository studentRepository,
                          CourseRepository courseRepository,
                          EnrollmentRepository enrollmentRepository,
                          TranscriptCredentialRepository credentialRepository,
                          EnrollmentService enrollmentService) {
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.credentialRepository = credentialRepository;
        this.enrollmentService = enrollmentService;
    }

    public static class ActionLink {
        private String label;
        private String url;
        private String style;

        public ActionLink() {}

        public ActionLink(String label, String url, String style) {
            this.label = label;
            this.url = url;
            this.style = style;
        }

        public String getLabel() { return label; }
        public String getUrl() { return url; }
        public String getStyle() { return style; }
    }

    public static class ChatResponse {
        private String reply;
        private String tool;
        private List<ActionLink> actions = new ArrayList<>();

        public ChatResponse() {}

        public ChatResponse(String reply, String tool) {
            this.reply = reply;
            this.tool = tool;
        }

        public ChatResponse(String reply, String tool, List<ActionLink> actions) {
            this.reply = reply;
            this.tool = tool;
            this.actions = actions != null ? actions : new ArrayList<>();
        }

        public String getReply() { return reply; }
        public void setReply(String reply) { this.reply = reply; }
        public String getTool() { return tool; }
        public void setTool(String tool) { this.tool = tool; }
        public List<ActionLink> getActions() { return actions; }
        public void setActions(List<ActionLink> actions) { this.actions = actions; }
    }

    public ChatResponse processPrompt(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            return new ChatResponse("Hello! I am **CampusCopilot**, your academic AI assistant. How can I help you today?", "greeting");
        }

        String query = prompt.trim();
        String lower = query.toLowerCase(Locale.ROOT);

        // 1. Try Live LLM (Gemini) if configured
        if (geminiApiKey != null && !geminiApiKey.isBlank()) {
            try {
                ChatResponse llmResponse = callGeminiLlm(query);
                if (llmResponse != null) {
                    return llmResponse;
                }
            } catch (Exception e) {
                // Smooth fallback to local deterministic tool engine
            }
        }

        // 2. Intelligent Local Tool Engine (Offline & Fail-Safe)
        if (matchesAny(lower, "overview", "stat", "summary", "how many students", "how many courses", "campus count", "dashboard")) {
            return toolCampusOverview();
        }

        if (matchesAny(lower, "at risk", "at-risk", "struggling", "low credit", "behind", "deficiency", "audit all", "warning")) {
            return toolFindAtRiskStudents();
        }

        if (matchesAny(lower, "recommend", "suggest", "what course", "what should i take", "advice", "pathway")) {
            return toolRecommendCourses(query);
        }

        if (lower.startsWith("enroll") || lower.contains("register") || lower.contains("add to course")) {
            return toolExecuteEnrollment(query);
        }

        if (matchesAny(lower, "transcript", "credential", "verify", "qr code", "certificate")) {
            return toolTranscriptLookup(query);
        }

        if (matchesAny(lower, "audit", "progress", "standing", "credits of", "info on", "about student", "profile")) {
            return toolAuditStudent(query);
        }

        if (matchesAny(lower, "courses", "subjects", "catalog", "offerings")) {
            return toolListCourses(query);
        }

        if (matchesAny(lower, "help", "who are you", "what can you do", "features", "capabilities")) {
            return toolHelp();
        }

        // Try fuzzy student lookup
        Optional<Student> studentOpt = findStudentInQuery(query);
        if (studentOpt.isPresent()) {
            return toolAuditStudentFor(studentOpt.get());
        }

        return toolGeneralSearch(query);
    }

    private boolean matchesAny(String text, String... keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) return true;
        }
        return false;
    }

    // --- TOOL 1: Campus Overview ---
    private ChatResponse toolCampusOverview() {
        long studentCount = studentRepository.count();
        long courseCount = courseRepository.count();
        long enrollmentCount = enrollmentRepository.count();
        List<Student> students = studentRepository.findAll();

        Map<String, Long> deptCounts = students.stream()
                .collect(Collectors.groupingBy(Student::getDepartment, Collectors.counting()));

        StringBuilder sb = new StringBuilder();
        sb.append("### 📊 Campus Academic Overview\n\n");
        sb.append("Here is the current snapshot of your academic registry:\n\n");
        sb.append("- 👥 **Total Students:** ").append(studentCount).append("\n");
        sb.append("- 📚 **Active Courses:** ").append(courseCount).append("\n");
        sb.append("- 🔗 **Course Enrollments:** ").append(enrollmentCount).append("\n\n");

        if (!deptCounts.isEmpty()) {
            sb.append("**Students by Department:**\n");
            deptCounts.forEach((dept, count) -> {
                sb.append("- **").append(dept).append(":** ").append(count).append(" student(s)\n");
            });
            sb.append("\n");
        }

        double avgCourses = studentCount > 0 ? (double) enrollmentCount / studentCount : 0.0;
        sb.append(String.format("Average course load: **%.1f courses** per student.", avgCourses));

        List<ActionLink> actions = List.of(
                new ActionLink("👥 View Students", "/students", "primary"),
                new ActionLink("📚 Course Catalog", "/courses", "outline"),
                new ActionLink("🔗 Enrollments", "/enrollments", "outline")
        );

        return new ChatResponse(sb.toString(), "campusOverview", actions);
    }

    // --- TOOL 2: Course Recommendations ---
    private ChatResponse toolRecommendCourses(String query) {
        Optional<Student> studentOpt = findStudentInQuery(query);

        if (studentOpt.isEmpty()) {
            List<Student> all = studentRepository.findAll();
            if (all.isEmpty()) {
                return new ChatResponse("There are currently no students registered to recommend courses for.", "recommendCourses");
            }
            // Use the most recently registered student
            studentOpt = Optional.of(all.get(all.size() - 1));
        }

        Student student = studentOpt.get();
        List<Enrollment> enrollments = enrollmentRepository.findByStudentId(student.getId());
        Set<Long> enrolledCourseIds = enrollments.stream()
                .map(e -> e.getCourse().getId())
                .collect(Collectors.toSet());

        int currentCredits = enrollments.stream().mapToInt(e -> e.getCourse().getCredits()).sum();

        List<Course> availableCourses = courseRepository.findAll().stream()
                .filter(c -> !enrolledCourseIds.contains(c.getId()))
                .collect(Collectors.toList());

        StringBuilder sb = new StringBuilder();
        sb.append("### 🎯 Academic Advising for **").append(student.getName()).append("**\n\n");
        sb.append("- **Department:** ").append(student.getDepartment()).append(" | **Semester:** ").append(student.getSemester()).append("\n");
        sb.append("- **Current Load:** ").append(enrollments.size()).append(" course(s) (").append(currentCredits).append(" credits)\n\n");

        if (availableCourses.isEmpty()) {
            sb.append("🎉 **").append(student.getName()).append("** is already enrolled in all available courses offered in the catalog!");
        } else {
            sb.append("**Recommended Next Courses:**\n\n");
            int count = 0;
            for (Course course : availableCourses) {
                if (count++ >= 3) break;
                boolean sameDept = course.getDepartment().equalsIgnoreCase(student.getDepartment());
                sb.append("1. **").append(course.getCode()).append(" - ").append(course.getTitle()).append("**\n");
                sb.append("   - Credits: **").append(course.getCredits()).append("** | Dept: ").append(course.getDepartment());
                if (sameDept) {
                    sb.append(" *(Direct Major Requirement)*");
                } else {
                    sb.append(" *(General Elective)*");
                }
                sb.append("\n");
            }
            sb.append("\n*Tip: Students should target 15-18 credits per semester.*");
        }

        List<ActionLink> actions = List.of(
                new ActionLink("🔗 Enroll Student", "/enrollments", "primary"),
                new ActionLink("📄 View Transcript", "/students/" + student.getId() + "/transcript", "outline")
        );

        return new ChatResponse(sb.toString(), "recommendCourses", actions);
    }

    // --- TOOL 3: Find At-Risk Students ---
    private ChatResponse toolFindAtRiskStudents() {
        List<Student> allStudents = studentRepository.findAll();
        List<String> zeroCourses = new ArrayList<>();
        List<String> lowCredits = new ArrayList<>();

        for (Student student : allStudents) {
            List<Enrollment> list = enrollmentRepository.findByStudentId(student.getId());
            int credits = list.stream().mapToInt(e -> e.getCourse().getCredits()).sum();
            if (list.isEmpty()) {
                zeroCourses.add(student.getName() + " (" + student.getDepartment() + ", Sem " + student.getSemester() + ")");
            } else if (credits < 6) {
                lowCredits.add(student.getName() + " - " + credits + " credits (" + list.size() + " course)");
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("### ⚠️ Academic Early Warning & Credit Audit\n\n");

        if (zeroCourses.isEmpty() && lowCredits.isEmpty()) {
            sb.append("✅ **All students are in good standing!** Every registered student has sufficient course load.");
        } else {
            if (!zeroCourses.isEmpty()) {
                sb.append("🚨 **Students with 0 Enrolled Courses:**\n");
                for (String s : zeroCourses) {
                    sb.append("- ").append(s).append("\n");
                }
                sb.append("\n");
            }
            if (!lowCredits.isEmpty()) {
                sb.append("⚠️ **Students with Low Credit Load (< 6 credits):**\n");
                for (String s : lowCredits) {
                    sb.append("- ").append(s).append("\n");
                }
                sb.append("\n");
            }
            sb.append("*Action recommended: Reach out to these students or assign academic enrollments.*");
        }

        List<ActionLink> actions = List.of(
                new ActionLink("🔗 Manage Enrollments", "/enrollments", "primary"),
                new ActionLink("👥 Student Directory", "/students", "outline")
        );

        return new ChatResponse(sb.toString(), "findAtRiskStudents", actions);
    }

    // --- TOOL 4: Audit Student ---
    private ChatResponse toolAuditStudent(String query) {
        Optional<Student> studentOpt = findStudentInQuery(query);
        if (studentOpt.isEmpty()) {
            return new ChatResponse("Which student would you like me to audit? Please provide the student's name, ID, or email (e.g., *'Audit John Doe'*).", "auditStudent");
        }
        return toolAuditStudentFor(studentOpt.get());
    }

    private ChatResponse toolAuditStudentFor(Student student) {
        List<Enrollment> enrollments = enrollmentRepository.findByStudentIdOrderByCourseCodeAsc(student.getId());
        int totalCredits = enrollments.stream().mapToInt(e -> e.getCourse().getCredits()).sum();

        Optional<TranscriptCredential> credOpt = credentialRepository.findByStudentIdOrderByIssuedAtDesc(student.getId())
                .stream().findFirst();

        StringBuilder sb = new StringBuilder();
        sb.append("### 🎓 Academic Degree Audit: **").append(student.getName()).append("**\n\n");
        sb.append("- **Student ID:** `CC-STU-").append(String.format("%04d", student.getId())).append("`\n");
        sb.append("- **Email:** ").append(student.getEmail()).append("\n");
        sb.append("- **Department:** ").append(student.getDepartment()).append(" | **Semester:** ").append(student.getSemester()).append("\n");
        sb.append("- **Total Credits:** **").append(totalCredits).append(" Credits** (").append(enrollments.size()).append(" courses)\n\n");

        if (enrollments.isEmpty()) {
            sb.append("⚠️ *No course enrollments currently on file.*\n\n");
        } else {
            sb.append("**Enrolled Subjects:**\n");
            for (Enrollment e : enrollments) {
                Course c = e.getCourse();
                sb.append("- `").append(c.getCode()).append("` ").append(c.getTitle()).append(" (").append(c.getCredits()).append(" credits)\n");
            }
            sb.append("\n");
        }

        if (credOpt.isPresent()) {
            sb.append("🔐 **Official Verifiable Credential:** `").append(credOpt.get().getCredentialId()).append("` (Status: Authentic)\n");
        }

        List<ActionLink> actions = List.of(
                new ActionLink("📄 View Verified Transcript", "/students/" + student.getId() + "/transcript", "primary"),
                new ActionLink("✏️ Edit Student", "/students/edit/" + student.getId(), "outline")
        );

        return new ChatResponse(sb.toString(), "auditStudent", actions);
    }

    // --- TOOL 5: Execute Enrollment Action ---
    private ChatResponse toolExecuteEnrollment(String query) {
        // e.g. "enroll Alice in CS101" or "enroll 1 in 2"
        List<Student> allStudents = studentRepository.findAll();
        List<Course> allCourses = courseRepository.findAll();

        Student matchedStudent = null;
        for (Student s : allStudents) {
            if (query.toLowerCase().contains(s.getName().toLowerCase())) {
                matchedStudent = s;
                break;
            }
        }

        Course matchedCourse = null;
        for (Course c : allCourses) {
            if (query.toLowerCase().contains(c.getCode().toLowerCase()) ||
                query.toLowerCase().contains(c.getTitle().toLowerCase())) {
                matchedCourse = c;
                break;
            }
        }

        if (matchedStudent != null && matchedCourse != null) {
            try {
                enrollmentService.enroll(matchedStudent.getId(), matchedCourse.getId());
                return new ChatResponse(
                        "✅ **Enrollment Successful!**\n\n" +
                        "Enrolled **" + matchedStudent.getName() + "** into **" + matchedCourse.getCode() + " - " + matchedCourse.getTitle() + "** (" + matchedCourse.getCredits() + " credits).\n\n" +
                        "The student's academic record and verifiable transcript have been updated.",
                        "executeEnrollment",
                        List.of(
                                new ActionLink("📄 View Updated Transcript", "/students/" + matchedStudent.getId() + "/transcript", "primary"),
                                new ActionLink("🔗 View Enrollments", "/enrollments", "outline")
                        )
                );
            } catch (Exception e) {
                return new ChatResponse("⚠️ Could not complete enrollment: " + e.getMessage(), "executeEnrollment");
            }
        }

        return new ChatResponse(
                "To enroll a student via AI, please specify both student and course:\n\n" +
                "Example: *'Enroll Alice in CS101'* or *'Enroll John Doe in Data Structures'*\n\n" +
                "Or you can use the enrollment management screen.",
                "executeEnrollment",
                List.of(new ActionLink("🔗 Open Enrollment Page", "/enrollments", "primary"))
        );
    }

    // --- TOOL 6: Transcript Lookup ---
    private ChatResponse toolTranscriptLookup(String query) {
        Optional<Student> studentOpt = findStudentInQuery(query);
        if (studentOpt.isEmpty()) {
            return new ChatResponse(
                    "To generate or verify a transcript, tell me which student:\n" +
                    "Example: *'Transcript for Alice'* or *'Show Bob transcript'*.\n\n" +
                    "Or visit the public verification portal directly.",
                    "transcriptLookup",
                    List.of(new ActionLink("✔ Verify Credential Portal", "/verify", "primary"))
            );
        }

        Student s = studentOpt.get();
        return new ChatResponse(
                "📄 **Verified Academic Transcript for " + s.getName() + "**\n\n" +
                "Official credential includes SHA-256 digital fingerprint and live QR verification code.",
                "transcriptLookup",
                List.of(
                        new ActionLink("📄 Download Verified PDF", "/students/" + s.getId() + "/transcript", "primary"),
                        new ActionLink("✔ Verification Portal", "/verify", "outline")
                )
        );
    }

    // --- TOOL 7: Course Catalog ---
    private ChatResponse toolListCourses(String query) {
        List<Course> courses = courseRepository.findAll();
        StringBuilder sb = new StringBuilder();
        sb.append("### 📚 Campus Course Catalog\n\n");
        if (courses.isEmpty()) {
            sb.append("No courses are currently available in the system.");
        } else {
            for (Course c : courses) {
                sb.append("- **`").append(c.getCode()).append("`** ").append(c.getTitle())
                  .append(" (").append(c.getCredits()).append(" Cr, ").append(c.getDepartment()).append(")\n");
            }
        }

        return new ChatResponse(sb.toString(), "listCourses", List.of(
                new ActionLink("＋ Add New Course", "/courses/new", "primary"),
                new ActionLink("📚 Manage Courses", "/courses", "outline")
        ));
    }

    // --- TOOL 8: Help & Guide ---
    private ChatResponse toolHelp() {
        return new ChatResponse(
                "### 🤖 CampusCopilot AI Agent Capabilities\n\n" +
                "I am your academic assistant and action agent. You can ask me:\n\n" +
                "1. **📊 Statistics:** *'Show campus overview'* or *'Give me summary'*.\n" +
                "2. **🎯 Advising:** *'Recommend courses for John'* or *'What should Alice take next?'*.\n" +
                "3. **⚠️ Early Warnings:** *'Find at-risk students'* or *'Who has low credits?'*.\n" +
                "4. **🎓 Degree Audit:** *'Audit John Doe'* or *'Credits of student 1'*.\n" +
                "5. **⚡ Actions:** *'Enroll Alice in CS101'*.\n" +
                "6. **📄 Credentials:** *'Generate transcript for John'* or *'Verify credential'*.\n\n" +
                "Tap any of the quick-action buttons below or type your question!",
                "help",
                List.of(
                        new ActionLink("📊 Campus Stats", "#query:Campus Overview", "primary"),
                        new ActionLink("💡 Course Advice", "#query:Recommend courses", "outline"),
                        new ActionLink("⚠️ Check At-Risk", "#query:Find at-risk students", "outline")
                )
        );
    }

    private ChatResponse toolGeneralSearch(String query) {
        return new ChatResponse(
                "I searched the campus records for **\"" + query + "\"**.\n\n" +
                "Try asking me to:\n" +
                "- *'Show campus overview'*\n" +
                "- *'Recommend courses for [Student Name]'*\n" +
                "- *'Find at-risk students'*\n" +
                "- *'Enroll [Student] in [Course]'*\n" +
                "- *'Get transcript for [Student]'*",
                "generalSearch",
                List.of(new ActionLink("💡 See What I Can Do", "#query:Help", "primary"))
        );
    }

    private Optional<Student> findStudentInQuery(String query) {
        String lower = query.toLowerCase();

        // Check if query contains an ID like #1 or ID 1
        Pattern idPattern = Pattern.compile("(?:id|student|#)\\s*(\\d+)", Pattern.CASE_INSENSITIVE);
        Matcher matcher = idPattern.matcher(query);
        if (matcher.find()) {
            try {
                Long id = Long.parseLong(matcher.group(1));
                Optional<Student> byId = studentRepository.findById(id);
                if (byId.isPresent()) return byId;
            } catch (Exception ignored) {}
        }

        // Check against student names in database
        List<Student> all = studentRepository.findAll();
        for (Student s : all) {
            if (s.getName() != null && lower.contains(s.getName().toLowerCase())) {
                return Optional.of(s);
            }
            // First name check
            String[] parts = s.getName().split("\\s+");
            if (parts.length > 0 && parts[0].length() > 2 && lower.contains(parts[0].toLowerCase())) {
                return Optional.of(s);
            }
        }

        return Optional.empty();
    }

    // --- Optional Live Gemini LLM Integration ---
    private ChatResponse callGeminiLlm(String prompt) {
        try {
            // Build real-time database context
            long sCount = studentRepository.count();
            long cCount = courseRepository.count();
            long eCount = enrollmentRepository.count();

            String systemPrompt = "You are CampusCopilot, an expert AI Academic Advisor in the CampusConnect system. "
                    + "Current database stats: " + sCount + " students, " + cCount + " courses, " + eCount + " enrollments. "
                    + "Keep responses professional, concise, formatted in markdown, and helpful for university administration.";

            String jsonPayload = "{\"contents\":[{\"role\":\"user\",\"parts\":[{\"text\":\""
                    + escapeJson(systemPrompt + "\n\nUser Question: " + prompt)
                    + "\"}]}]}";

            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(6))
                    .build();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=" + geminiApiKey))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .timeout(Duration.ofSeconds(10))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                String body = response.body();
                // Simple JSON text extract for {"text": "..."}
                int textIdx = body.indexOf("\"text\": \"");
                if (textIdx != -1) {
                    int start = textIdx + 9;
                    int end = body.indexOf("\"", start);
                    if (end != -1) {
                        String extracted = body.substring(start, end)
                                .replace("\\n", "\n")
                                .replace("\\\"", "\"");
                        return new ChatResponse(extracted, "gemini-1.5-flash");
                    }
                }
            }
        } catch (Exception e) {
            // Ignore & fall through to local tool engine
        }
        return null;
    }

    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "");
    }
}
