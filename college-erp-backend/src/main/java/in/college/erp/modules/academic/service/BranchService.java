package in.college.erp.modules.academic.service;

import in.college.erp.modules.academic.dto.BranchDto;
import in.college.erp.modules.academic.dto.BranchRequest;

import java.util.List;
import java.util.UUID;

public interface BranchService {

    List<BranchDto> getBranchesByProgram(Long programId);

    BranchDto getBranchByPublicId(UUID publicId);

    BranchDto createBranch(BranchRequest request);

    void deleteBranch(UUID publicId);
}
