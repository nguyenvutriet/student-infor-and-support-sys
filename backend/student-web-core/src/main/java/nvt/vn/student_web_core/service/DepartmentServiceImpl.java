package nvt.vn.student_web_core.service;

import lombok.RequiredArgsConstructor;
import nvt.vn.student_web_core.handler.ResourceNotFoundException;
import nvt.vn.student_web_core.model.Department;
import nvt.vn.student_web_core.model.ResourceType;
import nvt.vn.student_web_core.model.StudyResource;
import nvt.vn.student_web_core.model.ViewStatus;
import nvt.vn.student_web_core.payload.student.DepartmentDetailResponse;
import nvt.vn.student_web_core.payload.student.DepartmentSummaryResponse;
import nvt.vn.student_web_core.payload.student.StudyFileResponse;
import nvt.vn.student_web_core.payload.student.StudyResourceSummaryResponse;
import nvt.vn.student_web_core.repository.DepartmentRepo;
import nvt.vn.student_web_core.repository.StudyResourceRepo;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DepartmentServiceImpl implements DepartmentService{

    private static final int RECENT_LIMIT = 6;

    private final DepartmentRepo departmentRepo;
    private final StudyResourceRepo studyResourceRepo;

    private static final class Counts {
        long exam;
        long document;

        void add(ResourceType type, long amount) {
            if (type == ResourceType.EXAM) exam += amount;
            else if (type == ResourceType.DOCUMENT) document += amount;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<DepartmentSummaryResponse> getAllDepartment() {
        List<Department> departments = departmentRepo.findAll();

        Map<String, Counts> countsByDepartment = new HashMap<>();
        for (Object[] row : studyResourceRepo.countVisibleGroupByDepartment(ViewStatus.VISIBLE)) {
            countsByDepartment
                    .computeIfAbsent((String) row[0], k -> new Counts())
                    .add((ResourceType) row[1], ((Number) row[2]).longValue());
        }

        return departments.stream()
                .map(
                        department -> {
                            Counts counts = countsByDepartment.getOrDefault(department.getDepartmentId(), new Counts());

                            DepartmentSummaryResponse depResponse = new DepartmentSummaryResponse();
                            depResponse.setDepartmentId(department.getDepartmentId());
                            depResponse.setDescription(department.getDescription());
                            depResponse.setEmail(department.getEmail());
                            depResponse.setPhone(department.getPhone());
                            depResponse.setLocation(department.getLocation());
                            depResponse.setName(department.getName());
                            depResponse.setDocumentCount(counts.document);
                            depResponse.setExamCount(counts.exam);
                            depResponse.setLogoUrl(department.getLogoUrl());
                            return depResponse;
                        }
                ).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DepartmentDetailResponse findDepartment(String departmentId) {

        Department department = departmentRepo.findById(departmentId).orElseThrow(
                () -> new ResourceNotFoundException("Không tìm thấy phòng bang")
        );

        Counts counts = new Counts();
        for (Object[] row : studyResourceRepo.countVisibleByDepartment(ViewStatus.VISIBLE, departmentId)) {
            counts.add((ResourceType) row[0], ((Number) row[1]).longValue());
        }

        List<StudyResourceSummaryResponse> resources = studyResourceRepo
                .findRecentVisibleByDepartment(ViewStatus.VISIBLE, departmentId, PageRequest.of(0, RECENT_LIMIT))
                .stream()
                .map(this::toSummary)
                .toList();

        DepartmentDetailResponse response = new DepartmentDetailResponse();
        response.setDepartmentId(departmentId);
        response.setDescription(department.getDescription());
        response.setEmail(department.getEmail());
        response.setName(department.getName());
        response.setPhone(department.getPhone());
        response.setLocation(department.getLocation());
        response.setLogoUrl(department.getLogoUrl());
        response.setDocumentCount(counts.document);
        response.setExamCount(counts.exam);
        response.setRecentResources(resources);

        return response;
    }

    private StudyResourceSummaryResponse toSummary(StudyResource resource) {
        StudyResourceSummaryResponse resourceResponse = new StudyResourceSummaryResponse();
        resourceResponse.setResourceId(resource.getResourceId());
        resourceResponse.setTitle(resource.getTitle());
        resourceResponse.setDescription(resource.getDescription());
        resourceResponse.setCreateAt(resource.getCreateAt());
        resourceResponse.setNew(resource.getCreateAt() != null
                && resource.getCreateAt().isAfter(LocalDateTime.now().minusDays(7)));
        resourceResponse.setDepartmentId(resource.getStaff().getDepartment().getDepartmentId());
        resourceResponse.setDepartmentName(resource.getStaff().getDepartment().getName());
        resourceResponse.setFiles(resource.getFiles().stream().map(
                file -> {
                    StudyFileResponse fileResponse = new StudyFileResponse();
                    fileResponse.setFileId(file.getFileId());
                    fileResponse.setFileName(file.getFileName());
                    fileResponse.setFileType(file.getFileType());
                    fileResponse.setFileSize(file.getFileSize());
                    fileResponse.setFileUrl(file.getFileUrl());
                    return fileResponse;
                }
        ).toList());
        return resourceResponse;
    }
}
