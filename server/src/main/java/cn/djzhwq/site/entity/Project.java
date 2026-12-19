package cn.djzhwq.site.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 过往项目
 */
@Data
@TableName(value = "project", autoResultMap = true)
public class Project {
    @TableId
    private String id;
    private String name;
    private String category;
    private String period;
    private String role;
    private String company;
    private String summary;
    private String description;
    /** Markdown 正文（文档化编辑，替代 description/highlights/responsibilities 表单） */
    private String content;
    /** 卡片封面图 URL */
    private String cover;
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> highlights;
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> responsibilities;
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> techStack;
    /** 是否首页精选 */
    private Boolean featured;
    private Integer sortOrder;
    @TableLogic
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
