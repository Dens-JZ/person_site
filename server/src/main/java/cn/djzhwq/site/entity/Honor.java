package cn.djzhwq.site.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 荣誉
 */
@Data
@TableName("honor")
public class Honor {
    @TableId
    private String id;
    private String title;
    /** 类型：荣誉 / 证书 */
    private String level;
    private String dateLabel;
    private String description;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
