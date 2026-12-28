package in.college.erp.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.college.erp.modules.academic.dto.AssignmentRequest;
import in.college.erp.modules.academic.dto.AssignmentSubmissionRequest;
import in.college.erp.modules.academic.dto.GradeSubmissionRequest;
import in.college.erp.modules.academic.dto.StudyMaterialRequest;
import in.college.erp.modules.academic.dto.SyllabusUnitRequest;
import in.college.erp.modules.academic.entity.Course;
import in.college.erp.modules.academic.entity.Section;
import in.college.erp.modules.academic.repository.CourseRepository;
import in.college.erp.modules.auth.dto.request.LoginRequest;
import in.college.erp.modules.auth.entity.Role;
import in.college.erp.modules.auth.entity.User;
import in.college.erp.modules.auth.repository.RoleRepository;
import in.college.erp.modules.auth.repository.UserRepository;
import in.college.erp.modules.exam.dto.CreateOnlineExamRequest;
import in.college.erp.modules.exam.dto.SubmitExamAnswersRequest;
import in.college.erp.modules.faculty.entity.Faculty;
import in.college.erp.modules.faculty.repository.FacultyRepository;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Department;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.DepartmentRepository;
import in.college.erp.modules.student.entity.Student;
import in.college.erp.modules.student.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class HierarchyAcademicWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CollegeRepository collegeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private FacultyRepository facultyRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Course cs101Course;
    private Section studentSection;
    private Faculty facultyMember;
    private Student studentMember;

    @BeforeEach
    void setUp() {
        College engCollege = collegeRepository.findByCode("CX-ENG")
                .orElseThrow(() -> new AssertionError("Seeded college CX-ENG not found"));
        Department cseDept = departmentRepository.findByCollegeIdAndIsDeletedFalse(engCollege.getId()).stream()
                .filter(d -> "CSE".equals(d.getCode()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Seeded CSE department not found"));

        cs101Course = courseRepository.findByDepartmentIdAndIsDeletedFalse(cseDept.getId()).stream()
                .filter(c -> "CS101".equals(c.getCode()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Seeded CS101 course not found"));

        facultyMember = facultyRepository.findByEmployeeIdAndIsDeletedFalse("FAC-CX-001")
                .orElseThrow(() -> new AssertionError("Seeded faculty FAC-CX-001 not found"));
        if (facultyMember.getUser() == null) {
            User facultyUser = userRepository.findByUsername("faculty_cse")
                    .orElseThrow(() -> new AssertionError("Seeded user faculty_cse not found"));
            facultyMember.setUser(facultyUser);
            facultyMember = facultyRepository.saveAndFlush(facultyMember);
        }

        studentMember = studentRepository.findByEnrolmentNoAndIsDeletedFalse("ENR-2026-C01-P01-0001")
                .orElseThrow(() -> new AssertionError("Seeded student ENR-2026-C01-P01-0001 not found"));
        if (studentMember.getUser() == null) {
            User studentUser = userRepository.findByUsername("student_cse")
                    .orElseThrow(() -> new AssertionError("Seeded user student_cse not found"));
            studentMember.setUser(studentUser);
            studentMember = studentRepository.saveAndFlush(studentMember);
        }
        studentSection = studentMember.getSection();
        assertNotNull(studentSection, "Seeded student must belong to a section");

        if (userRepository.findByUsername("admin_dept").isEmpty()) {
            Role adminRole = roleRepository.findByName("ROLE_ADMIN")
                    .orElseThrow(() -> new AssertionError("ROLE_ADMIN not found"));
            User deptAdmin = User.builder()
                    .username("admin_dept")
                    .email("admin.dept@college.erp")
                    .passwordHash(passwordEncoder.encode("Admin@123456"))
                    .firstName("Dept")
                    .lastName("Admin")
                    .status("ACTIVE")
                    .college(engCollege)
                    .roles(new HashSet<>(Set.of(adminRole)))
                    .build();
            deptAdmin.setTenantId(engCollege.getTenantId());
            userRepository.saveAndFlush(deptAdmin);
        }
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        LoginRequest request = new LoginRequest(username, password);
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("accessToken").asText();
    }

    @Test
    @Order(1)
    @DisplayName("1. Verify Authentication across all 5 Tier Hierarchy Roles")
    void testAuthenticationAcrossAll5Roles() throws Exception {
        // Tier 1: Super Admin
        String superAdminToken = loginAndGetToken("admin", "Admin@123456");
        assertNotNull(superAdminToken);
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + superAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles", hasItem("ROLE_SUPER_ADMIN")));

        // Tier 2: Tenant Admin
        String tenantAdminToken = loginAndGetToken("admin_eng", "Admin@123456");
        assertNotNull(tenantAdminToken);
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + tenantAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles", hasItem("ROLE_TENANT_ADMIN")))
                .andExpect(jsonPath("$.data.collegeCode", is("CX-ENG")));

        // Tier 3: Operational Admin (Dept)
        String deptAdminToken = loginAndGetToken("admin_dept", "Admin@123456");
        assertNotNull(deptAdminToken);
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + deptAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles", hasItem("ROLE_ADMIN")));

        // Tier 4: Faculty
        String facultyToken = loginAndGetToken("faculty_cse", "Admin@123456");
        assertNotNull(facultyToken);
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + facultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles", hasItem("ROLE_FACULTY")));

        // Tier 5: Student
        String studentToken = loginAndGetToken("student_cse", "Admin@123456");
        assertNotNull(studentToken);
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles", hasItem("ROLE_STUDENT")));
    }

    @Test
    @Order(2)
    @DisplayName("2. Verify Tenant Admin Scoped Statistics and Isolation")
    void testTenantAdminStats() throws Exception {
        String tenantAdminToken = loginAndGetToken("admin_eng", "Admin@123456");

        mockMvc.perform(get("/api/v1/tenant-admin/stats")
                        .header("Authorization", "Bearer " + tenantAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.collegeCode", is("CX-ENG")))
                .andExpect(jsonPath("$.data.totalDepartments", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.totalFaculty", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.totalStudents", greaterThanOrEqualTo(1)));
    }

    @Test
    @Order(3)
    @DisplayName("3. Verify Syllabus Management: Units, Topics & Study Materials")
    void testSyllabusManagementWorkflow() throws Exception {
        String facultyToken = loginAndGetToken("faculty_cse", "Admin@123456");

        // 3.1 Fetch existing syllabus units for CS101
        mockMvc.perform(get("/api/v1/syllabus/course/" + cs101Course.getId())
                        .header("Authorization", "Bearer " + facultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(2))))
                .andExpect(jsonPath("$.data[0].title", containsString("Linear Data Structures")));

        // 3.2 Add a new Unit 3
        SyllabusUnitRequest unitReq = SyllabusUnitRequest.builder()
                .courseId(cs101Course.getId())
                .unitNumber(3)
                .title("Unit 3: Graph Algorithms & Minimum Spanning Trees")
                .description("DFS, BFS, Dijkstra, Kruskal, Prim algorithms with amortized complexities.")
                .hoursAllocated(12)
                .build();

        MvcResult addUnitRes = mockMvc.perform(post("/api/v1/syllabus/units")
                        .header("Authorization", "Bearer " + facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(unitReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.unitNumber", is(3)))
                .andReturn();

        JsonNode unitNode = objectMapper.readTree(addUnitRes.getResponse().getContentAsString());
        String unitPublicId = unitNode.path("data").path("publicId").asText();

        // 3.3 Add study material to Unit 3
        StudyMaterialRequest matReq = StudyMaterialRequest.builder()
                .title("Unit 3 Graph Theory Slides.pdf")
                .materialType("DOCUMENT")
                .fileUrl("/documents/cs101_unit3_graphs.pdf")
                .fileSizeBytes(1542000L)
                .uploadedByFacultyId(facultyMember.getId())
                .build();

        mockMvc.perform(post("/api/v1/syllabus/units/" + unitPublicId + "/materials")
                        .header("Authorization", "Bearer " + facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(matReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.title", is("Unit 3 Graph Theory Slides.pdf")));
    }

    @Test
    @Order(4)
    @DisplayName("4. Verify Complete Assignment Lifecycle: Create -> Publish -> Submit -> Grade")
    void testAssignmentLifecycle() throws Exception {
        String facultyToken = loginAndGetToken("faculty_cse", "Admin@123456");
        String studentToken = loginAndGetToken("student_cse", "Admin@123456");

        // 4.1 Faculty drafts an assignment
        AssignmentRequest createReq = AssignmentRequest.builder()
                .courseId(cs101Course.getId())
                .sectionId(studentSection.getId())
                .facultyId(facultyMember.getId())
                .title("Assignment 2: Red-Black Tree Balancing")
                .description("Implement insertion fixup and deletion fixup with case rotations.")
                .dueDate(Instant.now().plus(7, ChronoUnit.DAYS))
                .maxMarks(BigDecimal.valueOf(100.00))
                .build();

        MvcResult createRes = mockMvc.perform(post("/api/v1/assignments")
                        .header("Authorization", "Bearer " + facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status", is("DRAFT")))
                .andReturn();

        JsonNode asgnNode = objectMapper.readTree(createRes.getResponse().getContentAsString());
        String asgnPublicId = asgnNode.path("data").path("publicId").asText();

        // 4.2 Faculty publishes the assignment
        mockMvc.perform(put("/api/v1/assignments/" + asgnPublicId + "/publish")
                        .header("Authorization", "Bearer " + facultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("PUBLISHED")));

        // 4.3 Student views available assignments
        mockMvc.perform(get("/api/v1/assignments/student/" + studentMember.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data[*].publicId", hasItem(asgnPublicId)));

        // 4.4 Student submits solution
        AssignmentSubmissionRequest subReq = AssignmentSubmissionRequest.builder()
                .studentId(studentMember.getId())
                .submissionText("Implemented RB-tree rotations with color inversion handling.")
                .attachmentUrl("/submissions/rbtree_solution.zip")
                .build();

        MvcResult subRes = mockMvc.perform(post("/api/v1/assignments/" + asgnPublicId + "/submissions")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(subReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status", is("SUBMITTED")))
                .andReturn();

        JsonNode subNode = objectMapper.readTree(subRes.getResponse().getContentAsString());
        String subPublicId = subNode.path("data").path("publicId").asText();

        // 4.5 Faculty evaluates submission
        GradeSubmissionRequest gradeReq = GradeSubmissionRequest.builder()
                .marksObtained(BigDecimal.valueOf(96.00))
                .feedback("Flawless black-height balance checking implementation.")
                .build();

        mockMvc.perform(put("/api/v1/assignments/submissions/" + subPublicId + "/grade")
                        .header("Authorization", "Bearer " + facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(gradeReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("GRADED")))
                .andExpect(jsonPath("$.data.marksObtained", is(96.00)));
    }

    @Test
    @Order(5)
    @DisplayName("5. Verify Online Exam Engine: Authoring -> Publish -> Timed Attempt -> Scoring")
    void testOnlineExamEngine() throws Exception {
        String facultyToken = loginAndGetToken("faculty_cse", "Admin@123456");
        String studentToken = loginAndGetToken("student_cse", "Admin@123456");

        // 5.1 Faculty schedules timed exam with questions and options
        CreateOnlineExamRequest.OptionItem opt1 = CreateOnlineExamRequest.OptionItem.builder()
                .optionText("O(1)").isCorrect(false).orderSeq(1).build();
        CreateOnlineExamRequest.OptionItem opt2 = CreateOnlineExamRequest.OptionItem.builder()
                .optionText("O(V + E)").isCorrect(true).orderSeq(2).build();
        CreateOnlineExamRequest.OptionItem opt3 = CreateOnlineExamRequest.OptionItem.builder()
                .optionText("O(V^2)").isCorrect(false).orderSeq(3).build();

        CreateOnlineExamRequest.QuestionItem q1 = CreateOnlineExamRequest.QuestionItem.builder()
                .questionText("What is the time complexity of Breadth First Search using an adjacency list?")
                .questionType("MCQ")
                .marks(BigDecimal.valueOf(10.00))
                .orderSeq(1)
                .options(List.of(opt1, opt2, opt3))
                .build();

        CreateOnlineExamRequest examReq = CreateOnlineExamRequest.builder()
                .courseId(cs101Course.getId())
                .sectionId(studentSection.getId())
                .facultyId(facultyMember.getId())
                .title("End-Term Graph Theory Assessment")
                .description("Automated timed exam on graph representations and traversal algorithms.")
                .durationMinutes(30)
                .totalMarks(BigDecimal.valueOf(10.00))
                .passMarks(BigDecimal.valueOf(4.00))
                .startTime(Instant.now().minus(1, ChronoUnit.HOURS))
                .endTime(Instant.now().plus(2, ChronoUnit.DAYS))
                .questions(List.of(q1))
                .build();

        MvcResult examRes = mockMvc.perform(post("/api/v1/online-exams")
                        .header("Authorization", "Bearer " + facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(examReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status", is("DRAFT")))
                .andReturn();

        JsonNode examJson = objectMapper.readTree(examRes.getResponse().getContentAsString());
        String examPublicId = examJson.path("data").path("publicId").asText();

        // 5.2 Faculty publishes exam
        mockMvc.perform(put("/api/v1/online-exams/" + examPublicId + "/publish")
                        .header("Authorization", "Bearer " + facultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("ACTIVE")));

        // 5.3 Student checks available exams
        mockMvc.perform(get("/api/v1/online-exams/student/" + studentMember.getId() + "/available")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))));

        // 5.4 Fetch full exam with question options (faculty-only endpoint protects answer keys)
        mockMvc.perform(get("/api/v1/online-exams/" + examPublicId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        MvcResult fullExamRes = mockMvc.perform(get("/api/v1/online-exams/" + examPublicId)
                        .header("Authorization", "Bearer " + facultyToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode fullExamNode = objectMapper.readTree(fullExamRes.getResponse().getContentAsString());
        Long questionId = fullExamNode.path("data").path("questions").get(0).path("id").asLong();
        Long correctOptionId = fullExamNode.path("data").path("questions").get(0).path("options").get(1).path("id").asLong();

        // 5.5 Student initiates exam attempt
        MvcResult attemptRes = mockMvc.perform(post("/api/v1/online-exams/" + examPublicId + "/start?studentId=" + studentMember.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status", is("IN_PROGRESS")))
                .andReturn();

        JsonNode attemptNode = objectMapper.readTree(attemptRes.getResponse().getContentAsString());
        String attemptPublicId = attemptNode.path("data").path("publicId").asText();

        // 5.6 Student submits answer (selecting the correct option)
        SubmitExamAnswersRequest.AnswerItem answer = SubmitExamAnswersRequest.AnswerItem.builder()
                .questionId(questionId)
                .selectedOptionId(correctOptionId)
                .build();

        SubmitExamAnswersRequest answersReq = SubmitExamAnswersRequest.builder()
                .answers(List.of(answer))
                .build();

        mockMvc.perform(post("/api/v1/online-exams/attempts/" + attemptPublicId + "/submit")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(answersReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("EVALUATED")))
                .andExpect(jsonPath("$.data.score", is(10.00)));
    }
}
