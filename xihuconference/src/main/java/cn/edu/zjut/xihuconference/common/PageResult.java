package cn.edu.zjut.xihuconference.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 分页结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    private Long total;        // 总记录数
    private List<T> records;   // 当前页数据
    private Long current;      // 当前页
    private Long size;         // 每页条数
    private Long pages;        // 总页数
    
    public PageResult(Long total, List<T> records) {
        this.total = total;
        this.records = records;
    }
}
