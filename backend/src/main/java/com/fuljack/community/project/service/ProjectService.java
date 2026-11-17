package com.fuljack.community.project.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fuljack.community.project.dto.ProjectQuery;
import com.fuljack.community.project.dto.ProjectSaveDTO;
import com.fuljack.community.project.vo.ProjectDetailVO;
import com.fuljack.community.project.vo.ProjectListVO;

/**
 * 项目 Service 接口（前台公开 + 管理端 CRUD）。
 */
public interface ProjectService {

    /** 项目分页列表（前台） */
    IPage<ProjectListVO> listProjects(ProjectQuery query);

    /** 项目详情（前台） */
    ProjectDetailVO getProject(Long id);

    /** 创建项目（管理端） */
    Long createProject(ProjectSaveDTO dto);

    /** 更新项目（管理端） */
    void updateProject(Long id, ProjectSaveDTO dto);

    /** 删除项目（管理端） */
    void deleteProject(Long id);

    /** 管理端列表（包含草稿 / 隐藏） */
    IPage<ProjectListVO> adminList(ProjectQuery query);

    /** 管理端获取详情（含 status=0 等） */
    ProjectDetailVO adminGet(Long id);
}
