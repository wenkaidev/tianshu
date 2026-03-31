package com.tianshu.admin.controller;

import com.tianshu.admin.service.ProjectService;
import com.tianshu.common.result.Result;
import com.tianshu.dao.entity.Project;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 项目管理控制器
 * 
 * @author tianshu
 */
@RestController
@RequestMapping("/api/project")
public class ProjectController {

    @Autowired
    private ProjectService projectService;

    /**
     * 根据 ID 查询项目
     */
    @GetMapping("/{id}")
    public Result<Project> getById(@PathVariable Long id) {
        try {
            Project project = projectService.getById(id);
            if (project == null) {
                return Result.error("项目不存在");
            }
            return Result.success(project);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 根据项目编码查询
     */
    @GetMapping("/code/{projectCode}")
    public Result<Project> getByProjectCode(@PathVariable String projectCode) {
        try {
            Project project = projectService.getByProjectCode(projectCode);
            if (project == null) {
                return Result.error("项目不存在");
            }
            return Result.success(project);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 查询所有项目
     */
    @GetMapping("/list")
    public Result<List<Project>> listAll() {
        try {
            List<Project> projects = projectService.listAll();
            return Result.success(projects);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 分页查询项目
     */
    @GetMapping("/page")
    public Result<Map<String, Object>> listByPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        try {
            List<Project> projects = projectService.listByPage(pageNum, pageSize);
            int total = projectService.count();
            
            Map<String, Object> result = new HashMap<>();
            result.put("list", projects);
            result.put("total", total);
            result.put("pageNum", pageNum);
            result.put("pageSize", pageSize);
            result.put("totalPages", (int) Math.ceil((double) total / pageSize));
            
            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 新增项目
     */
    @PostMapping
    public Result<String> save(@RequestBody Project project) {
        try {
            // 参数校验
            if (project.getProjectCode() == null || project.getProjectCode().isEmpty()) {
                return Result.error("项目编码不能为空");
            }
            if (project.getProjectName() == null || project.getProjectName().isEmpty()) {
                return Result.error("项目名称不能为空");
            }
            
            projectService.save(project);
            return Result.success("新增成功", null);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新项目
     */
    @PutMapping
    public Result<String> update(@RequestBody Project project) {
        try {
            if (project.getId() == null) {
                return Result.error("项目 ID 不能为空");
            }
            
            projectService.update(project);
            return Result.success("更新成功", null);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除项目
     */
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        try {
            projectService.delete(id);
            return Result.success("删除成功", null);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 根据项目编码删除
     */
    @DeleteMapping("/code/{projectCode}")
    public Result<String> deleteByProjectCode(@PathVariable String projectCode) {
        try {
            projectService.deleteByProjectCode(projectCode);
            return Result.success("删除成功", null);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
