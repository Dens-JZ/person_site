package cn.djzhwq.site.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 技能（按分组）
 */
@Data
@TableName("skill")
public class Skill {
    @TableId
    private String id;
    private String groupName;
    private String item;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
