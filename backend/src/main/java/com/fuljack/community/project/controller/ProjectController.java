package com.fuljack.community.project.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fuljack.community.common.Result;
import com.fuljack.community.project.dto.ProjectQuery;
import com.fuljack.community.project.service.ProjectService;
import com.fuljack.community.project.vo.ProjectDetailVO;
import com.fuljack.community.project.vo.ProjectListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 项目 Controller（前台公开）。
 * 对齐 API_DOCUMENT.md § 2：GET /api/projects、GET /api/projects/{id}
 */
@Tag(name = "Project", description = "项目展示")
@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    @GetMapping
    @Operation(summary = "项目列表")
    public Result<IPage<ProjectListVO>> list(ProjectQuery query) {
        return Result.ok(projectService.listProjects(query));
    }

    @GetMapping("/{id}")
    @Operation(summary = "项目详情")
    public Result<ProjectDetailVO> detail(@PathVariable Long id) {
        return Result.ok(projectService.getProject(id));
    }
}
