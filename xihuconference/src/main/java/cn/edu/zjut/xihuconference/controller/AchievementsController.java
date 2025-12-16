package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.Material;
import cn.edu.zjut.xihuconference.service.MaterialService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 成果展示Controller
 * 说明: 使用materials表,通过file_type区分类型
 * - WHITEPAPER: 白皮书
 * - PRODUCT: 产品
 * - BOOK: 书籍
 */
@RestController
@RequestMapping("/api/achievements")
@CrossOrigin
public class AchievementsController {

    @Autowired
    private MaterialService materialService;

    /**
     * 获取白皮书列表
     */
    @GetMapping("/papers")
    public Result<List<Material>> getPapers(@RequestParam(required = false) Long conferenceId) {
        List<Material> list = materialService.lambdaQuery()
                .eq(conferenceId != null, Material::getConferenceId, conferenceId)
                .eq(Material::getFileType, "WHITEPAPER")
                .orderByDesc(Material::getCreateTime)
                .list();
        return Result.success(list);
    }

    /**
     * 获取产品列表
     */
    @GetMapping("/products")
    public Result<List<Material>> getProducts(@RequestParam(required = false) Long conferenceId) {
        List<Material> list = materialService.lambdaQuery()
                .eq(conferenceId != null, Material::getConferenceId, conferenceId)
                .eq(Material::getFileType, "PRODUCT")
                .orderByDesc(Material::getCreateTime)
                .list();
        return Result.success(list);
    }

    /**
     * 获取书籍列表
     */
    @GetMapping("/books")
    public Result<List<Material>> getBooks(@RequestParam(required = false) Long conferenceId) {
        List<Material> list = materialService.lambdaQuery()
                .eq(conferenceId != null, Material::getConferenceId, conferenceId)
                .eq(Material::getFileType, "BOOK")
                .orderByDesc(Material::getCreateTime)
                .list();
        return Result.success(list);
    }

    /**
     * 下载成果(增加下载次数)
     */
    @PostMapping("/download")
    public Result<Map<String, Object>> download(@RequestBody Map<String, Long> request) {
        Long id = request.get("id");
        if (id == null) {
            return Result.error("参数错误");
        }
        
        Material material = materialService.getById(id);
        if (material != null) {
            // 增加下载次数
            material.setDownloadCount(material.getDownloadCount() + 1);
            materialService.updateById(material);
            
            Map<String, Object> result = new HashMap<>();
            result.put("id", material.getId());
            result.put("title", material.getTitle());
            result.put("fileUrl", material.getFileUrl());
            result.put("downloadCount", material.getDownloadCount());
            
            return Result.success(result);
        }
        
        return Result.error("资料不存在");
    }

    /**
     * 获取成果详情
     */
    @GetMapping("/{id}")
    public Result<Material> getDetail(@PathVariable Long id) {
        Material material = materialService.getById(id);
        if (material != null) {
            return Result.success(material);
        }
        return Result.error("成果不存在");
    }

    /**
     * 新增成果
     */
    @PostMapping
    public Result<String> add(@RequestBody Material material) {
        // 确保fileType是有效值
        String fileType = material.getFileType();
        if (!"WHITEPAPER".equals(fileType) && !"PRODUCT".equals(fileType) && !"BOOK".equals(fileType)) {
            return Result.error("文件类型必须是 WHITEPAPER/PRODUCT/BOOK");
        }
        
        if (material.getDownloadCount() == null) {
            material.setDownloadCount(0);
        }
        
        boolean success = materialService.save(material);
        return success ? Result.success("新增成功") : Result.error("新增失败");
    }

    /**
     * 修改成果
     */
    @PutMapping
    public Result<String> update(@RequestBody Material material) {
        boolean success = materialService.updateById(material);
        return success ? Result.success("修改成功") : Result.error("修改失败");
    }

    /**
     * 删除成果
     */
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        boolean success = materialService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }
}
