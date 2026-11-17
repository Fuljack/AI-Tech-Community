package com.fuljack.community.project.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fuljack.community.common.Result;
import com.fuljack.community.project.dto.ProjectQuery;
import com.fuljack.community.project.dto.ProjectSaveDTO;
import com.fuljack.community.project.service.ProjectService;
import com.fuljack.community.project.vo.ProjectDetailVO;
import com.fuljack.community.project.vo.ProjectListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 项目 Admin Controller（对齐 API_DOCUMENT.md § 2.3 / 2.4 / 2.5 + 管理端列表 / 详情）。
 * 受 AuthInterceptor 保护（/api/admin/**）。
 */
@Tag(name = "Admin · Project", description = "管理端 · 项目 CRUD")
@RestController
@RequestMapping("/api/admin/projects")
@RequiredArgsConstructor
public class AdminProjectController {

    private final ProjectService projectService;

    @GetMapping
    @Operation(summary = "项目列表（管理端，含草稿 / 隐藏）")
    public Result<IPage<ProjectListVO>> list(ProjectQuery query) {
        return Result.ok(projectService.adminList(query));
    }

    @GetMapping("/{id}")
    @Operation(summary = "项目详情（管理端）")
    public Result<ProjectDetailVO> get(@PathVariable Long id) {
        return Result.ok(projectService.adminGet(id));
    }

    @PostMapping
    @Operation(summary = "新建项目")
    public Result<Map<String, Object>> create(@Valid @RequestBody ProjectSaveDTO dto) {
        Long id = projectService.createProject(dto);
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        return Result.ok("已创建", data);
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新项目")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody ProjectSaveDTO dto) {
        projectService.updateProject(id, dto);
        return Result.ok("已更新", null);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除项目")
    public Result<Void> delete(@PathVariable Long id) {
        projectService.deleteProject(id);
        return Result.ok("已删除", null);
    }
}
