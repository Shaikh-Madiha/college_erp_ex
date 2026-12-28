package in.college.erp.modules.academic.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.modules.academic.dto.BranchDto;
import in.college.erp.modules.academic.dto.BranchRequest;
import in.college.erp.modules.academic.entity.Branch;
import in.college.erp.modules.academic.entity.Program;
import in.college.erp.modules.academic.repository.BranchRepository;
import in.college.erp.modules.academic.repository.ProgramRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class BranchServiceImpl implements BranchService {

    private final BranchRepository branchRepository;
    private final ProgramRepository programRepository;
    private final InstitutionIsolationService isolationService;

    @Override
    @Transactional(readOnly = true)
    public List<BranchDto> getBranchesByProgram(Long programId) {
        Program program = programRepository.findById(programId)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Program", "id", programId));
        isolationService.validateCurrentUserAccessToCollege(program.getDepartment().getCollege().getId());
        return branchRepository.findByProgramIdAndIsDeletedFalse(programId).stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BranchDto getBranchByPublicId(UUID publicId) {
        Branch branch = branchRepository.findByPublicId(publicId)
                .filter(b -> !b.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Branch", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(branch.getProgram().getDepartment().getCollege().getId());
        return mapToDto(branch);
    }

    @Override
    @Transactional
    public BranchDto createBranch(BranchRequest request) {
        Program program = programRepository.findById(request.getProgramId())
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Program", "id", request.getProgramId()));
        isolationService.validateCurrentUserAccessToCollege(program.getDepartment().getCollege().getId());

        if (branchRepository.findByProgramIdAndCode(request.getProgramId(), request.getCode().trim().toUpperCase()).isPresent()) {
            throw new IllegalArgumentException("Branch code '" + request.getCode() + "' already exists for this program");
        }

        Branch branch = Branch.builder()
                .program(program)
                .code(request.getCode().trim().toUpperCase())
                .name(request.getName().trim())
                .build();
        branch.setTenantId(program.getTenantId());

        Branch saved = branchRepository.save(branch);
        return mapToDto(saved);
    }

    @Override
    @Transactional
    public void deleteBranch(UUID publicId) {
        Branch branch = branchRepository.findByPublicId(publicId)
                .filter(b -> !b.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Branch", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(branch.getProgram().getDepartment().getCollege().getId());

        branch.setDeleted(true);
        branchRepository.save(branch);
    }

    private BranchDto mapToDto(Branch branch) {
        return BranchDto.builder()
                .id(branch.getId())
                .publicId(branch.getPublicId())
                .programId(branch.getProgram().getId())
                .programCode(branch.getProgram().getCode())
                .code(branch.getCode())
                .name(branch.getName())
                .createdAt(branch.getCreatedAt())
                .build();
    }
}
