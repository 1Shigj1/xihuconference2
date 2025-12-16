package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.Material;
import cn.edu.zjut.xihuconference.service.MaterialService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 资料Controller
 */
@RestController
@RequestMapping("/api/material")
@CrossOrigin
public class MaterialController {

    @Autowired
    private MaterialService materialService;

    /**
     * 分页查询资料列表
     */
    @GetMapping("/page")
    public Result<Page<Material>> page(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) Long conferenceId,
            @RequestParam(required = false) String title) {
        
        Page<Material> page = new Page<>(current, size);
        
        Page<Material> result = materialService.lambdaQuery()
                .eq(conferenceId != null, Material::getConferenceId, conferenceId)
                .like(title != null && !title.isEmpty(), Material::getTitle, title)
                .orderByDesc(Material::getCreateTime)
                .page(page);
        
        return Result.success(result);
    }

    /**
     * 查询资料列表
     */
    @GetMapping("/list")
    public Result<List<Material>> list(@RequestParam(required = false) Long conferenceId) {
        List<Material> list;
        if (conferenceId != null) {
            list = materialService.lambdaQuery()
                    .eq(Material::getConferenceId, conferenceId)
                    .orderByDesc(Material::getCreateTime)
                    .list();
        } else {
            list = materialService.list();
        }
        return Result.success(list);
    }

    /**
     * 根据ID查询资料
     */
    @GetMapping("/{id}")
    public Result<Material> getById(@PathVariable Long id) {
        Material material = materialService.getById(id);
        if (material != null) {
            // 增加下载次数
            material.setDownloadCount(material.getDownloadCount() + 1);
            materialService.updateById(material);
            return Result.success(material);
        }
        return Result.error("资料不存在");
    }

    /**
     * 新增资料
     */
    @PostMapping
    public Result<String> add(@RequestBody Material material) {
        if (material.getDownloadCount() == null) {
            material.setDownloadCount(0);
        }
        boolean success = materialService.save(material);
        return success ? Result.success("新增成功") : Result.error("新增失败");
    }

    /**
     * 修改资料
     */
    @PutMapping
    public Result<String> update(@RequestBody Material material) {
        boolean success = materialService.updateById(material);
        return success ? Result.success("修改成功") : Result.error("修改失败");
    }

    /**
     * 删除资料
     */
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        boolean success = materialService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }
    
    /**
     * 下载资料(增加下载次数)
     */
    @PostMapping("/download/{id}")
    public Result<Material> download(@PathVariable Long id) {
        Material material = materialService.getById(id);
        if (material != null) {
            material.setDownloadCount(material.getDownloadCount() + 1);
            materialService.updateById(material);
            return Result.success(material);
        }
        return Result.error("资料不存在");
    }
    
    /**
     * 文件下载代理 - 添加下载响应头
     */
    @GetMapping("/file/{id}")
    public ResponseEntity<byte[]> downloadFile(@PathVariable Long id) {
        Material material = materialService.getById(id);
        if (material == null) {
            return ResponseEntity.notFound().build();
        }
        
        try {
            // 增加下载次数
            material.setDownloadCount(material.getDownloadCount() + 1);
            materialService.updateById(material);
            
            // 从MinIO获取文件
            RestTemplate restTemplate = new RestTemplate();
            ResponseEntity<byte[]> response = restTemplate.getForEntity(material.getFileUrl(), byte[].class);
            
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                // 从URL提取文件名
                String fileUrl = material.getFileUrl();
                String fileName = fileUrl.substring(fileUrl.lastIndexOf('/') + 1);
                
                // 使用标题作为文件名(更友好)
                String downloadFileName = material.getTitle() + fileName.substring(fileName.lastIndexOf('.'));
                
                // 设置响应头,强制下载
                HttpHeaders headers = new HttpHeaders();
                // 使用 application/force-download 强制下载
                headers.set("Content-Type", "application/force-download");
                headers.set("Content-Transfer-Encoding", "binary");
                // 直接设置Content-Disposition头,确保浏览器下载而不是预览
                headers.set("Content-Disposition", "attachment; filename=\"" + 
                    java.net.URLEncoder.encode(downloadFileName, "UTF-8").replace("+", "%20") + "\"");
                headers.set("Cache-Control", "no-cache, no-store, must-revalidate");
                headers.set("Pragma", "no-cache");
                headers.set("Expires", "0");
                headers.setContentLength(response.getBody().length);
                
                return new ResponseEntity<>(response.getBody(), headers, HttpStatus.OK);
            }
            
            return ResponseEntity.notFound().build();
            
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
