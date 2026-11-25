package com.gym.fit.entity;

import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 菜单 */
@Data
@TableName("sys_menu")
public class SysMenu {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 上级菜单，0 为根 */
    private Long parentId;

    /** 菜单名称 */
    private String name;

    /** 前端路由 */
    private String path;

    /** 图标标识 */
    private String icon;

    /** 排序 */
    private Integer sort;

    /** 1 显示 0 隐藏 */
    private Integer visible;

    /** 创建时间 */
    private LocalDateTime createTime;

}
