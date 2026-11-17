package com.fuljack.community.project.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fuljack.community.common.BusinessException;
import com.fuljack.community.project.dto.ProjectQuery;
import com.fuljack.community.project.dto.ProjectSaveDTO;
import com.fuljack.community.project.entity.Project;
import com.fuljack.community.project.mapper.ProjectMapper;
import com.fuljack.community.project.service.ProjectService;
import com.fuljack.community.project.vo.ProjectDetailVO;
import com.fuljack.community.project.vo.ProjectListVO;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

/**
 * 项目 Service 实现。
 * 关键点：techStack / gallery / links 均为 JSON 字符串，需要序列化 / 反序列化。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectServiceImpl implements ProjectService {

    private final ProjectMapper projectMapper;

    @Override
    public IPage<ProjectListVO> listProjects(ProjectQuery query) {
        return pageProjects(query, true);
    }

    @Override
    public IPage<ProjectListVO> adminList(ProjectQuery query) {
        return pageProjects(query, false);
    }

    private IPage<ProjectListVO> pageProjects(ProjectQuery query, boolean onlyPublished) {
        Page<Project> page = new Page<>(
                query.getCurrent() == null ? 1 : query.getCurrent(),
                query.getSize() == null ? 12 : query.getSize()
        );

        QueryWrapper<Project> wrapper = new QueryWrapper<>();
        if (onlyPublished) {
            wrapper.eq("status", 1);
        }
        if (StrUtil.isNotBlank(query.getCategory())) {
            wrapper.eq("category", query.getCategory());
        }
        if (query.getHighlight() != null) {
            wrapper.eq("highlight", query.getHighlight());
        }
        if (StrUtil.isNotBlank(query.getKeyword())) {
            String kw = query.getKeyword().trim();
            wrapper.and(w -> w.like("title", kw)
                    .or().like("subtitle", kw)
                    .or().like("description", kw));
        }

        wrapper.orderByDesc("highlight")
                .orderByDesc("sort")
                .orderByDesc("create_time");

        IPage<Project> result = projectMapper.selectPage(page, wrapper);
        List<ProjectListVO> records = result.getRecords().stream().map(this::toListVO).toList();
        return result.convert(r -> (ProjectListVO) null).setRecords(records);
    }

    @Override
    public ProjectDetailVO getProject(Long id) {
        Project project = projectMapper.selectOne(
                new LambdaQueryWrapper<Project>()
                        .eq(Project::getId, id)
                        .eq(Project::getStatus, 1)
        );
        if (project == null) {
            throw new BusinessException(404, "项目不存在");
        }
        return toDetailVO(project);
    }

    @Override
    public ProjectDetailVO adminGet(Long id) {
        Project project = projectMapper.selectById(id);
        if (project == null) {
            throw new BusinessException(404, "项目不存在");
        }
        return toDetailVO(project);
    }

    @Override
    public Long createProject(ProjectSaveDTO dto) {
        Project entity = new Project();
        applyDto(entity, dto);
        entity.setId(null);
        projectMapper.insert(entity);
        return entity.getId();
    }

    @Override
    public void updateProject(Long id, ProjectSaveDTO dto) {
        Project exist = projectMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException(404, "项目不存在");
        }
        applyDto(exist, dto);
        exist.setId(id);
        projectMapper.updateById(exist);
    }

    @Override
    public void deleteProject(Long id) {
        Project exist = projectMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException(404, "项目不存在");
        }
        projectMapper.deleteById(id);
    }

    // ===== VO 转换 =====

    private void applyDto(Project entity, ProjectSaveDTO dto) {
        entity.setTitle(dto.getTitle());
        entity.setSubtitle(dto.getSubtitle());
        entity.setDescription(dto.getDescription());
        entity.setCover(dto.getCover());
        entity.setCategory(dto.getCategory());
        entity.setTechStack(serializeJson(dto.getTechStack()));
        entity.setGallery(serializeJson(dto.getGallery()));
        entity.setLinks(serializeJson(dto.getLinks()));
        entity.setHighlight(dto.getHighlight() == null ? 0 : dto.getHighlight());
        entity.setSort(dto.getSort() == null ? 0 : dto.getSort());
        entity.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
    }

    private static String serializeJson(Object obj) {
        if (obj == null) return null;
        return JSONUtil.toJsonStr(obj);
    }

    private ProjectListVO toListVO(Project p) {
        ProjectListVO vo = new ProjectListVO();
        BeanUtils.copyProperties(p, vo, "techStack");
        vo.setTechStack(parseTechStack(p.getTechStack()));
        return vo;
    }

    private ProjectDetailVO toDetailVO(Project p) {
        ProjectDetailVO vo = new ProjectDetailVO();
        BeanUtils.copyProperties(p, vo, "techStack", "gallery", "links");
        vo.setTechStack(parseTechStack(p.getTechStack()));
        vo.setGallery(parseList(p.getGallery()));
        vo.setLinks(parseLinks(p.getLinks()));
        return vo;
    }

    private ProjectListVO.SkillStackVO parseTechStack(String json) {
        ProjectListVO.SkillStackVO vo = new ProjectListVO.SkillStackVO();
        if (StrUtil.isBlank(json)) {
            vo.setFrontend(Collections.emptyList());
            vo.setBackend(Collections.emptyList());
            vo.setAi(Collections.emptyList());
            return vo;
        }
        try {
            ProjectListVO.SkillStackVO parsed = JSONUtil.toBean(json, ProjectListVO.SkillStackVO.class);
            if (parsed == null) return vo;
            if (parsed.getFrontend() == null) parsed.setFrontend(Collections.emptyList());
            if (parsed.getBackend() == null) parsed.setBackend(Collections.emptyList());
            if (parsed.getAi() == null) parsed.setAi(Collections.emptyList());
            return parsed;
        } catch (Exception e) {
            log.warn("parse techStack failed: {}", e.getMessage());
            return vo;
        }
    }

    private List<String> parseList(String json) {
        if (StrUtil.isBlank(json)) return Collections.emptyList();
        try {
            return JSONUtil.toList(json, String.class);
        } catch (Exception e) {
            log.warn("parse JSON list failed: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private ProjectDetailVO.LinksVO parseLinks(String json) {
        if (StrUtil.isBlank(json)) return null;
        try {
            return JSONUtil.toBean(json, ProjectDetailVO.LinksVO.class);
        } catch (Exception e) {
            log.warn("parse links failed: {}", e.getMessage());
            return null;
        }
    }
}
