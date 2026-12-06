package kr.allcll.backend.domain.graduation.department;

import java.util.Optional;
import kr.allcll.backend.domain.user.User;
import kr.allcll.backend.support.exception.AllcllErrorCode;
import kr.allcll.backend.support.exception.AllcllException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class UserDepartmentResolver {

    private final GraduationDepartmentInfoRepository graduationDepartmentInfoRepository;

    public UserDepartments resolve(User user) {
        GraduationDepartmentInfo primaryDept = resolveById(user.getPrimaryDeptId());
        if (user.getSecondaryDeptId() == null) {
            return new UserDepartments(primaryDept, null);
        }
        GraduationDepartmentInfo secondaryDept = resolveById(user.getSecondaryDeptId());
        return new UserDepartments(primaryDept, secondaryDept);
    }

    public GraduationDepartmentInfo resolvePrimary(User user) {
        return resolveById(user.getPrimaryDeptId());
    }

    public Optional<GraduationDepartmentInfo> findPrimary(User user) {
        if (user.getPrimaryDeptId() == null) {
            return Optional.empty();
        }
        return graduationDepartmentInfoRepository.findById(user.getPrimaryDeptId());
    }

    public GraduationDepartmentInfo resolveById(Long departmentId) {
        if (departmentId == null) {
            throw new AllcllException(AllcllErrorCode.DEPARTMENT_NOT_FOUND, departmentId);
        }
        return graduationDepartmentInfoRepository.findById(departmentId)
            .orElseThrow(() -> new AllcllException(AllcllErrorCode.DEPARTMENT_NOT_FOUND, departmentId));
    }
}
