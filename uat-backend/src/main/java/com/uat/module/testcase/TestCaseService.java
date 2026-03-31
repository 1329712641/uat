package com.uat.module.testcase;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.uat.common.PageResult;
import com.uat.common.exception.BizException;
import com.uat.common.util.BeanCopyUtil;
import com.uat.module.testcase.dto.CreateTestCaseRequest;
import com.uat.module.testcase.dto.TestCaseVO;
import com.uat.module.testcase.dto.UpdateTestCaseRequest;
import com.uat.module.testcase.entity.TestCase;
import com.uat.module.testcase.entity.TestCaseVersion;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TestCaseService {

    private final TestCaseMapper testCaseMapper;
    private final TestCaseVersionMapper versionMapper;

    @Transactional
    public TestCaseVO create(Long projectId, CreateTestCaseRequest request, Long userId) {
        TestCase entity = new TestCase();
        entity.setProjectId(projectId);
        entity.setModuleName(request.getModuleName());
        entity.setTitle(request.getTitle());
        entity.setPrecondition(request.getPrecondition());
        entity.setSteps(request.getSteps());
        entity.setExpectedResult(request.getExpectedResult());
        entity.setPriority(request.getPriority());
        entity.setStatus("DRAFT");
        entity.setReqDocRef(request.getReqDocRef());
        entity.setCreatedBy(userId);
        entity.setUpdatedBy(userId);
        testCaseMapper.insert(entity);
        return toVO(entity);
    }

    @Transactional
    public List<TestCaseVO> batchCreate(Long projectId, List<CreateTestCaseRequest> requests, Long userId) {
        return requests.stream().map(request -> create(projectId, request, userId)).toList();
    }

    @Transactional
    public TestCaseVO update(Long id, UpdateTestCaseRequest request, Long userId) {
        TestCase entity = testCaseMapper.selectById(id);
        if (entity == null) {
            throw new BizException("test case not found");
        }
        saveVersion(entity, userId);
        if (request.getModuleName() != null) {
            entity.setModuleName(request.getModuleName());
        }
        if (request.getTitle() != null) {
            entity.setTitle(request.getTitle());
        }
        if (request.getPrecondition() != null) {
            entity.setPrecondition(request.getPrecondition());
        }
        if (request.getSteps() != null) {
            entity.setSteps(request.getSteps());
        }
        if (request.getExpectedResult() != null) {
            entity.setExpectedResult(request.getExpectedResult());
        }
        if (request.getPriority() != null) {
            entity.setPriority(request.getPriority());
        }
        if (request.getStatus() != null) {
            entity.setStatus(request.getStatus());
        }
        if (request.getReqDocRef() != null) {
            entity.setReqDocRef(request.getReqDocRef());
        }
        entity.setUpdatedBy(userId);
        testCaseMapper.updateById(entity);
        return toVO(entity);
    }

    public TestCaseVO get(Long id) {
        TestCase entity = testCaseMapper.selectById(id);
        if (entity == null) {
            throw new BizException("test case not found");
        }
        return toVO(entity);
    }

    public PageResult<TestCaseVO> list(Long projectId, String moduleName, String status, String keyword, int page, int size) {
        LambdaQueryWrapper<TestCase> wrapper = new LambdaQueryWrapper<TestCase>()
                .eq(TestCase::getProjectId, projectId)
                .eq(moduleName != null && !moduleName.isBlank(), TestCase::getModuleName, moduleName)
                .eq(status != null && !status.isBlank(), TestCase::getStatus, status)
                .and(keyword != null && !keyword.isBlank(), q -> q.like(TestCase::getTitle, keyword)
                        .or().like(TestCase::getSteps, keyword))
                .orderByDesc(TestCase::getId);
        Page<TestCase> entityPage = testCaseMapper.selectPage(Page.of(page, size), wrapper);
        Page<TestCaseVO> voPage = Page.of(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        voPage.setRecords(entityPage.getRecords().stream().map(this::toVO).toList());
        return PageResult.of(voPage);
    }

    public List<String> getModules(Long projectId) {
        return testCaseMapper.selectList(new LambdaQueryWrapper<TestCase>()
                        .eq(TestCase::getProjectId, projectId)
                        .select(TestCase::getModuleName))
                .stream()
                .map(TestCase::getModuleName)
                .filter(module -> module != null && !module.isBlank())
                .distinct()
                .toList();
    }

    @Transactional
    public TestCaseVO copyToProject(Long caseId, Long targetProjectId, Long userId) {
        TestCase source = testCaseMapper.selectById(caseId);
        if (source == null) {
            throw new BizException("source test case not found");
        }
        CreateTestCaseRequest request = new CreateTestCaseRequest();
        request.setModuleName(source.getModuleName());
        request.setTitle(source.getTitle());
        request.setPrecondition(source.getPrecondition());
        request.setSteps(source.getSteps());
        request.setExpectedResult(source.getExpectedResult());
        request.setPriority(source.getPriority());
        request.setReqDocRef(source.getReqDocRef());
        return create(targetProjectId, request, userId);
    }

    public List<TestCaseVersion> getVersionHistory(Long caseId) {
        return versionMapper.selectList(new LambdaQueryWrapper<TestCaseVersion>()
                .eq(TestCaseVersion::getTestCaseId, caseId)
                .orderByDesc(TestCaseVersion::getVersionNo));
    }

    private void saveVersion(TestCase entity, Long userId) {
        long count = versionMapper.selectCount(new LambdaQueryWrapper<TestCaseVersion>()
                .eq(TestCaseVersion::getTestCaseId, entity.getId()));
        TestCaseVersion version = new TestCaseVersion();
        version.setTestCaseId(entity.getId());
        version.setVersionNo((int) count + 1);
        version.setTitle(entity.getTitle());
        version.setPrecondition(entity.getPrecondition());
        version.setSteps(entity.getSteps());
        version.setExpectedResult(entity.getExpectedResult());
        version.setPriority(entity.getPriority());
        version.setStatus(entity.getStatus());
        version.setChangedBy(userId);
        versionMapper.insert(version);
    }

    private TestCaseVO toVO(TestCase entity) {
        return BeanCopyUtil.copy(entity, TestCaseVO.class);
    }
}
