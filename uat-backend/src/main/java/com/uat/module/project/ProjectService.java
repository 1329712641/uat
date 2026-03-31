package com.uat.module.project;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.uat.common.PageResult;
import com.uat.common.exception.BizException;
import com.uat.common.util.BeanCopyUtil;
import com.uat.module.project.dto.CreateProjectRequest;
import com.uat.module.project.dto.ProjectMemberRequest;
import com.uat.module.project.dto.ProjectMemberVO;
import com.uat.module.project.dto.ProjectVO;
import com.uat.module.project.entity.Project;
import com.uat.module.project.entity.ProjectMember;
import com.uat.module.user.UserService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectMapper projectMapper;
    private final ProjectMemberMapper projectMemberMapper;
    private final UserService userService;

    public ProjectVO create(CreateProjectRequest request, Long creatorId) {
        Project project = new Project();
        project.setName(request.getName());
        project.setVersion(request.getVersion());
        project.setClientName(request.getClientName());
        project.setDescription(request.getDescription());
        project.setStartDate(request.getStartDate());
        project.setEndDate(request.getEndDate());
        project.setStatus("PREPARING");
        project.setCreatedBy(creatorId);
        projectMapper.insert(project);
        return toVO(project);
    }

    public PageResult<ProjectVO> list(int page, int size) {
        Page<Project> projectPage = projectMapper.selectPage(Page.of(page, size),
                new LambdaQueryWrapper<Project>().orderByDesc(Project::getId));
        Page<ProjectVO> voPage = Page.of(projectPage.getCurrent(), projectPage.getSize(), projectPage.getTotal());
        voPage.setRecords(projectPage.getRecords().stream().map(this::toVO).toList());
        return PageResult.of(voPage);
    }

    public ProjectVO get(Long id) {
        Project project = projectMapper.selectById(id);
        if (project == null) {
            throw new BizException("project not found");
        }
        return toVO(project);
    }

    public void updateStatus(Long id, String status) {
        Project project = projectMapper.selectById(id);
        if (project == null) {
            throw new BizException("project not found");
        }
        project.setStatus(status);
        projectMapper.updateById(project);
    }

    @Transactional
    public void addMember(Long projectId, ProjectMemberRequest request) {
        if (projectMapper.selectById(projectId) == null) {
            throw new BizException("project not found");
        }
        if (userService.getById(request.getUserId()) == null) {
            throw new BizException("user not found");
        }
        ProjectMember existing = projectMemberMapper.selectOne(new LambdaQueryWrapper<ProjectMember>()
                .eq(ProjectMember::getProjectId, projectId)
                .eq(ProjectMember::getUserId, request.getUserId()));
        if (existing != null) {
            existing.setProjectRole(request.getProjectRole());
            projectMemberMapper.updateById(existing);
            return;
        }
        ProjectMember member = new ProjectMember();
        member.setProjectId(projectId);
        member.setUserId(request.getUserId());
        member.setProjectRole(request.getProjectRole());
        projectMemberMapper.insert(member);
    }

    public List<ProjectMemberVO> listMembers(Long projectId) {
        return projectMemberMapper.selectList(new LambdaQueryWrapper<ProjectMember>()
                        .eq(ProjectMember::getProjectId, projectId))
                .stream()
                .map(member -> {
                    var user = userService.getById(member.getUserId());
                    return ProjectMemberVO.builder()
                            .userId(member.getUserId())
                            .projectRole(member.getProjectRole())
                            .username(user == null ? null : user.getUsername())
                            .realName(user == null ? null : user.getRealName())
                            .email(user == null ? null : user.getEmail())
                            .build();
                })
                .toList();
    }

    public void removeMember(Long projectId, Long userId) {
        projectMemberMapper.delete(new LambdaQueryWrapper<ProjectMember>()
                .eq(ProjectMember::getProjectId, projectId)
                .eq(ProjectMember::getUserId, userId));
    }

    public ProjectVO toVO(Project project) {
        return BeanCopyUtil.copy(project, ProjectVO.class);
    }
}
