package cn.djzhwq.site.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 技能图标（前台「技术栈」图标滚动流数据源，后台可配置）
 * icon 取值：内置图标 key（如 java → /skills/java.svg）或上传文件 URL（/upload/...）
 */
@Data
@TableName("skill_icon")
public class SkillIcon {
    @TableId
    private String id;
    /** 名称（悬停提示） */
    private String name;
    /** 内置图标 key 或上传 URL */
    private String icon;
    private Integer sortOrder;
    /** 是否启用（显示在前台滚动流） */
    private Boolean enabled;
    private LocalDateTime createdAt;
}
