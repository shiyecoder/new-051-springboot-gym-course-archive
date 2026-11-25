package com.gym.fit.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

/** 课包产品 */
@Data
@TableName("package_product")
public class PackageProduct {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 产品编码 */
    private String code;

    /** 产品名称 */
    private String name;

    /** 总节数 */
    private Integer totalSessions;

    /** 售价 */
    private BigDecimal price;

    /** 有效天数 */
    private Integer validDays;

    /** 封面图 */
    private String cover;

    /** 标签 */
    private String tags;

    /** 产品说明 */
    private String description;

    /** 排序 */
    private Integer sort;

    /** 1 上架 0 下架 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;

}
