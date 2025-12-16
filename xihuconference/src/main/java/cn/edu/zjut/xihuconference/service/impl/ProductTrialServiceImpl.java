package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.ProductTrial;
import cn.edu.zjut.xihuconference.mapper.ProductTrialMapper;
import cn.edu.zjut.xihuconference.service.ProductTrialService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * 产品试用Service实现类
 */
@Service
public class ProductTrialServiceImpl extends ServiceImpl<ProductTrialMapper, ProductTrial> 
        implements ProductTrialService {
}
