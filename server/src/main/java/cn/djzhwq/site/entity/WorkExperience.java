package cn.djzhwq.site.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工作经历
 */
@Data
@TableName("work_experience")
public class WorkExperience {
    @TableId
    private String id;
    private String company;
    private String role;
    private String period;
    private String description;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
