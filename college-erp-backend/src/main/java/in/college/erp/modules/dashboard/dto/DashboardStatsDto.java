package in.college.erp.modules.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsDto {
    private long totalStudents;
    private long totalFaculty;
    private long totalCourses;
    private long totalDepartments;
    private double attendanceRate;
    private long shortageCount;
    private long overdueDues;
    private BigDecimal totalFeesCollected;
    private BigDecimal totalFeesPending;
    private long examsConducted;
    private long marksRecorded;
    private BigDecimal averageSgpa;
    private String currentAcademicYear;
}
