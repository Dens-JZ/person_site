package cn.djzhwq.site.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 教育经历
 */
@Data
@TableName("education")
public class Education {
    @TableId
    private String id;
    private String school;
    private String degree;
    private String major;
    private String period;
    private String note;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
