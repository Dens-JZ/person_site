package cn.djzhwq.site.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 职业规划脑图（每条记录对应一个目标脑图，整棵树结构以 JSON 存储于 rootJson）
 */
@Data
@TableName("career_map")
public class CareerMap {
    @TableId
    private String id;
    private String name;
    private String icon;
    private String accent;
    /** 终极大勋章 JSON：{ title, icon, rarity, desc } */
    private String grandBadge;
    /** 脑图根节点与递归子节点 JSON */
    private String rootJson;
    private Integer sortOrder;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
