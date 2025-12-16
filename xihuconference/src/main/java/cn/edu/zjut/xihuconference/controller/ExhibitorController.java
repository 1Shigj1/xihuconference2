package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.common.Result;
import cn.edu.zjut.xihuconference.entity.Exhibitor;
import cn.edu.zjut.xihuconference.entity.Product;
import cn.edu.zjut.xihuconference.entity.ProductTrial;
import cn.edu.zjut.xihuconference.service.ExhibitorService;
import cn.edu.zjut.xihuconference.service.ProductService;
import cn.edu.zjut.xihuconference.service.ProductTrialService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 展商管理Controller
 */
@RestController
@RequestMapping("/api/exhibitor")
@CrossOrigin
public class ExhibitorController {
    
    @Autowired
    private ExhibitorService exhibitorService;
    
    @Autowired
    private ProductService productService;
    
    @Autowired
    private ProductTrialService trialService;
    
    /**
     * 分页查询展商列表
     */
    @GetMapping("/page")
    public Result<Page<Exhibitor>> page(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) Long conferenceId,
            @RequestParam(required = false) String name) {
        Page<Exhibitor> page = exhibitorService.pageList(current, size, conferenceId, name);
        return Result.success(page);
    }
    
    /**
     * 查询所有展商
     */
    @GetMapping("/list")
    public Result<List<Exhibitor>> list(@RequestParam(required = false) Long conferenceId) {
        List<Exhibitor> list;
        if (conferenceId != null) {
            list = exhibitorService.lambdaQuery()
                    .eq(Exhibitor::getConferenceId, conferenceId)
                    .list();
        } else {
            list = exhibitorService.list();
        }
        return Result.success(list);
    }
    
    /**
     * 根据ID查询展商
     */
    @GetMapping("/{id}")
    public Result<Exhibitor> getById(@PathVariable Long id) {
        Exhibitor exhibitor = exhibitorService.getById(id);
        if (exhibitor != null) {
            return Result.success(exhibitor);
        }
        return Result.error("展商不存在");
    }
    
    /**
     * 新增展商
     */
    @PostMapping
    public Result<String> add(@RequestBody Exhibitor exhibitor) {
        boolean success = exhibitorService.save(exhibitor);
        if (success) {
            return Result.success("新增成功");
        }
        return Result.error("新增失败");
    }
    
    /**
     * 修改展商
     */
    @PutMapping
    public Result<String> update(@RequestBody Exhibitor exhibitor) {
        boolean success = exhibitorService.updateById(exhibitor);
        if (success) {
            return Result.success("修改成功");
        }
        return Result.error("修改失败");
    }
    
    /**
     * 删除展商
     */
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        boolean success = exhibitorService.removeById(id);
        if (success) {
            return Result.success("删除成功");
        }
        return Result.error("删除失败");
    }
    
    /**
     * 获取展商产品列表
     */
    @GetMapping("/{exhibitorId}/products")
    public Result<List<Product>> getProducts(@PathVariable Long exhibitorId) {
        List<Product> products = productService.lambdaQuery()
                .eq(Product::getExhibitorId, exhibitorId)
                .list();
        return Result.success(products);
    }
    
    /**
     * 获取展商详情(含产品列表)
     */
    @GetMapping("/{id}/detail")
    public Result<Map<String, Object>> getDetailWithProducts(@PathVariable Long id) {
        Exhibitor exhibitor = exhibitorService.getById(id);
        if (exhibitor == null) {
            return Result.error("展商不存在");
        }
        
        List<Product> products = productService.lambdaQuery()
                .eq(Product::getExhibitorId, id)
                .list();
        
        Map<String, Object> result = new HashMap<>();
        result.put("exhibitor", exhibitor);
        result.put("products", products);
        
        return Result.success(result);
    }
    
    /**
     * 申请产品试用
     */
    @PostMapping("/trial/apply")
    public Result<String> applyTrial(@RequestBody ProductTrial trial) {
        if (trial.getUserId() == null || trial.getProductId() == null) {
            return Result.error("参数错误");
        }
        
        // 检查是否已申请
        boolean exists = trialService.lambdaQuery()
                .eq(ProductTrial::getUserId, trial.getUserId())
                .eq(ProductTrial::getProductId, trial.getProductId())
                .exists();
        
        if (exists) {
            return Result.error("您已经申请过该产品试用");
        }
        
        trial.setStatus(0); // 审核中
        boolean success = trialService.save(trial);
        
        return success ? Result.success("申请成功,等待审核") : Result.error("申请失败");
    }
}
