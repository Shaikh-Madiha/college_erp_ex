export interface User {
  id: number;
  publicId: string;
  username: string;
  email: string;
  firstName: string;
  lastName?: string;
  roles: string[];
  collegeId?: number;
  status: string;
}

export interface Student {
  id: number;
  publicId: string;
  collegeId: number;
  departmentId?: number;
  departmentCode?: string;
  departmentName?: string;
  userId?: number;
  collegeName: string;
  enrolmentNo: string;
  rollNumber?: string;
  firstName: string;
  lastName?: string;
  fullName: string;
  email: string;
  phoneNumber?: string;
  dob?: string;
  gender?: string;
  bloodGroup?: string;
  admissionDate: string;
  programId: number;
  programCode: string;
  programName: string;
  branchId?: number;
  branchName?: string;
  currentSemester: number;
  sectionId?: number;
  sectionName?: string;
  academicYearId?: number;
  academicYearName?: string;
  category?: string;
  status: string;
  guardianName?: string;
  guardianPhone?: string;
  guardianEmail?: string;
  emergencyContact?: string;
  address?: string;
  photoUrl?: string;
  createdAt: string;
}

export interface Faculty {
  id: number;
  publicId: string;
  collegeId: number;
  collegeName: string;
  userId?: number;
  employeeId: string;
  firstName: string;
  lastName?: string;
  fullName: string;
  email: string;
  phoneNumber?: string;
  departmentId: number;
  departmentCode: string;
  departmentName: string;
  designation: string;
  qualification?: string;
  specialization?: string;
  joiningDate: string;
  status: string;
  createdAt: string;
}

export interface Course {
  id: number;
  publicId: string;
  departmentId: number;
  departmentCode: string;
  departmentName: string;
  programId?: number;
  programCode?: string;
  programName?: string;
  code: string;
  name: string;
  credits: number;
  courseType: string;
  semesterNumber: number;
  syllabus?: string;
  createdAt: string;
}

export interface AttendanceRecord {
  id: number;
  publicId: string;
  sessionId: number;
  studentId: number;
  studentPublicId: string;
  studentEnrolmentNo: string;
  studentRollNumber?: string;
  studentName: string;
  status: 'PRESENT' | 'ABSENT' | 'LATE' | 'ON_DUTY';
  remarks?: string;
  version: number;
}

export interface AttendanceSession {
  id: number;
  publicId: string;
  collegeId: number;
  courseId: number;
  courseCode: string;
  courseName: string;
  sectionId: number;
  sectionName: string;
  facultyId: number;
  facultyName: string;
  roomId?: number;
  roomNumber?: string;
  sessionDate: string;
  periodNumber: number;
  status: string;
  topic?: string;
  totalStudents: number;
  presentStudents: number;
  absentStudents: number;
  attendancePercentage: number;
  records?: AttendanceRecord[];
  createdAt: string;
}

export interface AttendanceShortageAlert {
  studentId: number;
  studentPublicId: string;
  enrolmentNo: string;
  studentName: string;
  studentEmail: string;
  studentPhone?: string;
  guardianPhone?: string;
  courseId: number;
  courseCode: string;
  courseName: string;
  totalSessions: number;
  attendedSessions: number;
  attendancePercentage: number;
  alertLevel: 'CRITICAL' | 'WARNING';
}

export interface StudentAttendanceSummary {
  studentId: number;
  studentPublicId: string;
  enrolmentNo: string;
  studentName: string;
  courseId: number;
  courseCode: string;
  courseName: string;
  totalSessions: number;
  attendedSessions: number;
  percentage: number;
  isShortage: boolean;
}


// -----------------------------------------------------------------------------
// Sprint 3: Fees & Revenue Types
// -----------------------------------------------------------------------------
export interface FeeHead {
  id: number;
  publicId: string;
  collegeId: number;
  code: string;
  name: string;
  description?: string;
}

export interface FeeStructureItem {
  id: number;
  publicId: string;
  feeHeadId: number;
  feeHeadCode: string;
  feeHeadName: string;
  amount: number;
}

export interface FeeStructure {
  id: number;
  publicId: string;
  collegeId: number;
  collegeName: string;
  programId: number;
  programCode: string;
  programName: string;
  academicYearId: number;
  academicYearName: string;
  semesterNumber: number;
  name: string;
  totalAmount: number;
  dueDate?: string;
  items: FeeStructureItem[];
}

export interface StudentFeeDue {
  id: number;
  publicId: string;
  studentId: number;
  studentEnrolmentNo: string;
  studentName: string;
  studentEmail?: string;
  feeStructureId: number;
  feeStructureName: string;
  academicYearId: number;
  academicYearName: string;
  semesterNumber: number;
  totalAmount: number;
  paidAmount: number;
  dueAmount: number;
  discountAmount?: number;
  scholarshipAmount?: number;
  lateFeeAmount?: number;
  installmentPlan?: string;
  discountReason?: string;
  status: 'PENDING' | 'PARTIAL' | 'PAID' | 'OVERDUE';
  dueDate?: string;
}

export interface FeeInstallment {
  id: number;
  publicId: string;
  studentFeeDueId: number;
  installmentNumber: number;
  amount: number;
  paidAmount: number;
  dueDate: string;
  status: 'PENDING' | 'PARTIAL' | 'PAID';
}

export interface FeePayment {
  id: number;
  publicId: string;
  studentFeeDueId: number;
  studentId: number;
  studentName: string;
  studentEnrolmentNo: string;
  receiptNumber: string;
  amountPaid: number;
  paymentDate: string;
  paymentMode: 'CASH' | 'UPI' | 'CARD' | 'NET_BANKING' | 'DEMAND_DRAFT' | 'ONLINE' | 'BANK_TRANSFER';
  transactionReference?: string;
  status: 'SUCCESS' | 'FAILED' | 'REFUNDED' | 'CANCELLED';
  verifiedStatus?: 'VERIFIED' | 'PENDING_VERIFICATION' | 'REJECTED';
  refundAmount?: number;
  refundReason?: string;
  refundedAt?: string;
  installmentNumber?: number;
  remarks?: string;
}

export interface FeeReceipt {
  receiptNumber: string;
  paymentPublicId: string;
  paymentDate: string;
  collegeName: string;
  collegeAddress: string;
  collegeEmail: string;
  studentName: string;
  enrolmentNo: string;
  rollNumber?: string;
  programName: string;
  semesterNumber: number;
  feeStructureName: string;
  breakdown: FeeStructureItem[];
  totalFeeAmount: number;
  discountAmount?: number;
  scholarshipAmount?: number;
  lateFeeAmount?: number;
  amountPaidThisTransaction: number;
  totalPaidTillDate: number;
  remainingBalance: number;
  paymentMode: string;
  transactionReference?: string;
  status: string;
  verifiedStatus?: string;
}

export interface FeeStats {
  totalCollected: number;
  totalPending: number;
  totalPaidStudents: number;
  totalPendingStudents: number;
  totalOverdueStudents: number;
  totalTransactions: number;
}

// -----------------------------------------------------------------------------
// Sprint 3: Examination & SGPA Types
// -----------------------------------------------------------------------------
export interface ExamTerm {
  id: number;
  publicId: string;
  collegeId: number;
  collegeName: string;
  academicYearId: number;
  academicYearName: string;
  name: string;
  termType: 'INTERNAL' | 'MID_TERM' | 'END_TERM' | 'PRACTICAL';
  startDate?: string;
  endDate?: string;
  status: 'SCHEDULED' | 'ONGOING' | 'COMPLETED' | 'PUBLISHED';
}

export interface CourseExam {
  id: number;
  publicId: string;
  examTermId: number;
  examTermName: string;
  courseId: number;
  courseCode: string;
  courseName: string;
  credits: number;
  semesterNumber?: number;
  maxMarks: number;
  passingMarks: number;
  examDate?: string;
  weightage: number;
  resultStatus?: 'DRAFT' | 'SUBMITTED' | 'MODERATED' | 'APPROVED' | 'PUBLISHED';
  isLocked?: boolean;
  isNonGraded?: boolean;
}

export interface GradingRule {
  id?: number;
  publicId?: string;
  collegeId?: number;
  minPercentage: number;
  gradeLetter: string;
  gradePoint: number;
  isPassing: boolean;
  description?: string;
}

export interface StudentExamMark {
  id: number;
  publicId: string;
  courseExamId: number;
  studentId: number;
  studentEnrolmentNo: string;
  studentRollNumber?: string;
  studentName: string;
  marksObtained: number;
  isAbsent: boolean;
  moderatedMarks?: number;
  gradePoint: number;
  gradeLetter: string;
  remarks?: string;
}

export interface CourseGradeItem {
  courseCode: string;
  courseName: string;
  credits: number;
  maxMarks: number;
  marksObtained: number;
  gradePoint: number;
  gradeLetter: string;
  creditPoints: number;
  isNonGraded?: boolean;
  resultStatus?: string;
  result: 'PASS' | 'FAIL';
}

export interface StudentGradeSheet {
  studentId: number;
  studentName: string;
  enrolmentNo: string;
  rollNumber?: string;
  programName: string;
  semesterNumber: number;
  academicYear: string;
  courses: CourseGradeItem[];
  totalCredits: number;
  earnedCredits: number;
  sgpa: number;
  cgpa: number;
  overallResult: 'PASS' | 'FAIL' | 'PROMOTED';
}

export interface StudentSgpa {
  id: number;
  publicId: string;
  studentId: number;
  studentName: string;
  enrolmentNo: string;
  programId: number;
  programName: string;
  academicYearId: number;
  academicYearName: string;
  semesterNumber: number;
  totalCredits: number;
  earnedCredits: number;
  sgpa: number;
  cgpa: number;
  status: string;
}

export interface ExamStats {
  totalExamTerms: number;
  totalCourseExams: number;
  totalMarksRecorded: number;
  totalSgpaEvaluated: number;
  averageSgpa: number;
  overallPassPercentage: number;
}

export interface DashboardStats {
  totalStudents: number;
  totalFaculty: number;
  totalCourses: number;
  totalDepartments?: number;
  attendanceRate: number;
  shortageCount: number;
  overdueDues?: number;
  totalFeesCollected: number;
  totalFeesPending: number;
  examsConducted: number;
  marksRecorded: number;
  averageSgpa: number;
  currentAcademicYear: string;
}

export interface AcademicYear {
  id: number;
  publicId: string;
  collegeId: number;
  collegeCode?: string;
  yearName: string;
  startDate: string;
  endDate: string;
  isCurrent: boolean;
  createdAt?: string;
}

export interface CollegeSettings {
  collegeId: number;
  collegeCode: string;
  collegeName: string;
  activeAcademicSession: string;
  attendanceMinimumThreshold: number;
  gradingScale: string;
  allowLateSubmission: boolean;
  lateSubmissionPenaltyPercent: number;
  enableOnlineExamProctoring: boolean;
}

export interface NoticeItem {
  id: number;
  publicId: string;
  collegeId: number;
  collegeName?: string;
  title: string;
  content: string;
  category: string;
  targetRole: string;
  pinned: boolean;
  publishedAt: string;
  expiresAt?: string;
  createdBy?: string;
}

// -----------------------------------------------------------------------------
// V9 Enterprise Multi-Tenant & Academic Hierarchy Types
// -----------------------------------------------------------------------------
export interface AuthUser {
  id?: number;
  userId?: number;
  userPublicId?: string;
  username: string;
  email: string;
  firstName?: string;
  lastName?: string;
  phoneNumber?: string;
  collegeId?: number;
  collegeCode?: string;
  collegeName?: string;
  departmentId?: number;
  departmentCode?: string;
  departmentName?: string;
  roles: string[];
  permissions?: string[];
  facultyId?: number;
  studentId?: number;
  studentPublicId?: string;
  enrolmentNo?: string;
  rollNumber?: string;
  programName?: string;
  currentSemester?: number;
  sectionName?: string;
  employeeId?: string;
  designation?: string;
}

export interface Tenant {
  id: number | string;
  tenantId: string;
  name: string;
  subdomain?: string;
  customDomain?: string;
  status: 'ACTIVE' | 'SUSPENDED' | 'PROVISIONING' | 'INACTIVE';
  planType?: string;
  collegeId?: number;
  collegesCount?: number;
  createdAt?: string;
}

export type UniversityType = 'STATE' | 'CENTRAL' | 'PRIVATE' | 'DEEMED';

export type InstitutionType = 'GOVERNMENT' | 'PRIVATE' | 'CONSTITUENT' | 'GRANT_IN_AID';

export interface University {
  id: number;
  publicId: string;
  universityName: string;
  universityCode: string;
  state: string;
  district: string;
  universityType: UniversityType;
  website?: string;
  sourceUrl?: string;
  isActive: boolean;
  collegesCount?: number;
  createdAt?: string;
  updatedAt?: string;
}

export interface College {
  id: number;
  publicId?: string;
  tenantId: string;
  universityId?: number | null;
  universityCode?: string | null;
  universityName?: string | null;
  code: string;
  name: string;
  district?: string;
  city?: string;
  address?: string;
  institutionType?: InstitutionType | string;
  state?: string;
  email?: string;
  phone?: string;
  website?: string;
  sourceUrl?: string;
  contactEmail?: string;
  contactPhone?: string;
  status?: string;
  activeAcademicSession?: string;
  createdAt?: string;
}

export interface Department {
  id: number;
  publicId?: string;
  collegeId: number;
  collegeCode?: string;
  collegeName?: string;
  universityId?: number | null;
  universityCode?: string | null;
  universityName?: string | null;
  code: string;
  name: string;
  description?: string;
  hodUserId?: number;
  hodFacultyId?: number;
  hodName?: string;
  createdAt?: string;
}

export interface Program {
  id: number;
  publicId?: string;
  collegeId: number;
  departmentId: number;
  departmentCode?: string;
  departmentName?: string;
  code: string;
  name: string;
  degreeType?: string;
  durationYears: number;
  totalSemesters: number;
  createdAt?: string;
}

export interface Semester {
  id: number;
  publicId?: string;
  programId: number;
  semesterNumber: number;
  academicYearId?: number;
  status?: string;
}

export interface Section {
  id: number;
  publicId?: string;
  semesterId?: number;
  programId?: number;
  departmentId?: number;
  name: string;
  capacity?: number;
  currentEnrollment?: number;
  roomNumber?: string;
  status?: string;
}

export interface FacultyCourseAllocation {
  id: number;
  publicId?: string;
  facultyId: number;
  facultyName?: string;
  courseId: number;
  courseCode?: string;
  courseName?: string;
  sectionId?: number;
  sectionName?: string;
  academicYearId?: number;
  allocationDate?: string;
}

export interface SyllabusUnit {
  id: number;
  publicId: string;
  courseId: number;
  unitNumber: number;
  title: string;
  description?: string;
  hoursAllocated: number;
  studyMaterials?: StudyMaterial[];
  createdAt?: string;
  updatedAt?: string;
}

export interface StudyMaterial {
  id: number;
  publicId: string;
  unitId: number;
  title: string;
  materialType: 'DOCUMENT' | 'VIDEO' | 'PRESENTATION' | 'CODE';
  fileUrl: string;
  fileSizeBytes: number;
  uploadedByFacultyId?: number;
  uploadedByFacultyName?: string;
  createdAt?: string;
}

export interface Assignment {
  id: number;
  publicId: string;
  courseId: number;
  courseCode?: string;
  courseName?: string;
  sectionId?: number;
  sectionName?: string;
  facultyId: number;
  facultyName?: string;
  title: string;
  description?: string;
  attachmentUrl?: string;
  dueDate: string;
  maxMarks: number;
  status: 'DRAFT' | 'PUBLISHED' | 'CLOSED' | 'EVALUATED';
  submissionsCount?: number;
  createdAt?: string;
}

export interface AssignmentSubmission {
  id: number;
  publicId: string;
  assignmentId: number;
  assignmentTitle?: string;
  studentId: number;
  studentName?: string;
  studentEnrolmentNo?: string;
  submissionText?: string;
  attachmentUrl?: string;
  submittedAt: string;
  marksObtained?: number;
  feedback?: string;
  status: 'SUBMITTED' | 'GRADED' | 'LATE' | 'RESUBMIT_REQUESTED';
}

export interface OnlineExamOption {
  id?: number;
  optionText: string;
  isCorrect?: boolean;
  orderSeq: number;
}

export interface OnlineExamQuestion {
  id?: number;
  questionText: string;
  questionType: 'MCQ' | 'TRUE_FALSE' | 'DESCRIPTIVE';
  marks: number;
  orderSeq: number;
  options: OnlineExamOption[];
}

export interface OnlineExam {
  id: number;
  publicId: string;
  courseId: number;
  courseCode?: string;
  courseName?: string;
  sectionId?: number;
  sectionName?: string;
  facultyId: number;
  facultyName?: string;
  title: string;
  description?: string;
  durationMinutes: number;
  startTime: string;
  endTime: string;
  totalMarks: number;
  passMarks: number;
  status: 'DRAFT' | 'SCHEDULED' | 'ACTIVE' | 'COMPLETED' | 'PUBLISHED';
  questionsCount?: number;
  questions?: OnlineExamQuestion[];
  createdAt?: string;
}

export interface StudentExamAttempt {
  id: number;
  publicId: string;
  onlineExamId: number;
  onlineExamTitle?: string;
  studentId: number;
  studentName?: string;
  studentEnrolmentNo?: string;
  startedAt: string;
  submittedAt?: string;
  score?: number;
  status: 'IN_PROGRESS' | 'SUBMITTED' | 'AUTO_SUBMITTED' | 'EVALUATED';
}

export interface AssignedDeptDto {
  departmentId: number;
  departmentCode: string;
  departmentName: string;
}

export interface AdminUserDto {
  id: number;
  publicId: string;
  collegeId?: number;
  username: string;
  email: string;
  firstName?: string;
  lastName?: string;
  phoneNumber?: string;
  status: string;
  roles: string[];
  assignedDepartments: AssignedDeptDto[];
}

export interface TenantAdminStats {
  collegeId: number;
  collegeCode: string;
  collegeName: string;
  tenantId?: string;
  scopeLabel?: string;
  totalColleges: number;
  selectedCollegeDepartments: number;
  selectedCollegeCampuses?: number;
  selectedCollegeFaculty?: number;
  selectedCollegeStudents?: number;
  selectedCollegeAdmins?: number;
  totalAdmins: number;
  totalDepartments: number;
  totalCampuses: number;
  totalFaculty: number;
  totalStudents: number;
}


export interface RoleOption {
  code: string;
  label: string;
  description: string;
}

export interface UniversityOption {
  id: number;
  code: string;
  name: string;
  universityType?: UniversityType | string;
  district?: string;
  state?: string;
}

export interface CollegeOption {
  id: number;
  universityId?: number | null;
  code: string;
  name: string;
  district?: string;
  city?: string;
  institutionType?: string;
}

export interface DepartmentOption {
  id: number;
  collegeId: number;
  code: string;
  name: string;
}

export interface ProgramOption {
  id: number;
  departmentId: number;
  code: string;
  name: string;
  degreeType?: string;
  durationYears?: number;
  totalSemesters?: number;
}

export interface RegistrationOptions {
  roles: RoleOption[];
  universities?: UniversityOption[];
  colleges: CollegeOption[];
  departments: DepartmentOption[];
  programs: ProgramOption[];
}

export interface RegisterFormData {
  username: string;
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  phoneNumber?: string;
  roleName: string;
  collegeId?: number;
  collegeCode?: string;
  collegeName?: string;
  departmentId?: number;
  departmentName?: string;
  departmentCode?: string;
  programId?: number;
  programName?: string;
  employeeId?: string;
  designation?: string;
  enrolmentNo?: string;
  rollNumber?: string;
  currentSemester?: number;
}
