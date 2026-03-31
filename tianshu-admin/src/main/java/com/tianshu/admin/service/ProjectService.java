package com.tianshu.admin.service;

import com.tianshu.dao.entity.Project;
import com.tianshu.dao.mapper.ProjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 项目管理服务层
 * 
 * @author tianshu
 */
@Service
public class ProjectService {

    @Autowired
    private ProjectMapper projectMapper;

    /**
     * 根据 ID 查询项目
     */
    public Project getById(Long id) {
        return projectMapper.selectById(id);
    }

    /**
     * 根据项目编码查询
     */
    public Project getByProjectCode(String projectCode) {
        return projectMapper.selectByProjectCode(projectCode);
    }

    /**
     * 查询所有项目
     */
    public List<Project> listAll() {
        return projectMapper.selectAll();
    }

    /**
     * 分页查询项目
     */
    public List<Project> listByPage(Integer pageNum, Integer pageSize) {
        int offset = (pageNum - 1) * pageSize;
        return projectMapper.selectByPage(offset, pageSize);
    }

    /**
     * 查询项目总数
     */
    public int count() {
        return projectMapper.count();
    }

    /**
     * 新增项目
     */
    public int save(Project project) {
        // 检查项目编码是否已存在
        Project existing = projectMapper.selectByProjectCode(project.getProjectCode());
        if (existing != null) {
            throw new RuntimeException("项目编码已存在：" + project.getProjectCode());
        }
        return projectMapper.insert(project);
    }

    /**
     * 更新项目
     */
    public int update(Project project) {
        // 检查项目是否存在
        Project existing = projectMapper.selectById(project.getId());
        if (existing == null) {
            throw new RuntimeException("项目不存在：" + project.getId());
        }
        return projectMapper.update(project);
    }

    /**
     * 删除项目（逻辑删除）
     */
    public int delete(Long id) {
        return projectMapper.deleteById(id);
    }

    /**
     * 根据项目编码删除（逻辑删除）
     */
    public int deleteByProjectCode(String projectCode) {
        return projectMapper.deleteByProjectCode(projectCode);
    }
}
