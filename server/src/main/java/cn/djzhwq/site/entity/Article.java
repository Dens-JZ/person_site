package cn.djzhwq.site.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 技术文章
 */
@Data
@TableName(value = "article", autoResultMap = true)
public class Article {
    @TableId
    private String id;
    private String title;
    private String summary;
    /** Markdown 内容 */
    private String content;
    private String category;
    /** 标签列表（JSON 存储） */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> tags;
    private String cover;
    private Integer viewCount;
    /** published / draft */
    private String status;
    /** 是否置顶（全站只允许一篇） */
    private Boolean pinned;
    private LocalDate publishDate;
    @TableLogic
    private Integer isDeleted;
    private LocalDateTime createdAt;
    /** 只在更新时自动填充，新增时保持为空 */
    @TableField(fill = FieldFill.UPDATE)
    private LocalDateTime updatedAt;
}
