package com.gym.fit.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

/** 私教课包 */
@Data
@TableName("course_package")
public class CoursePackage {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 课包编号 */
    private String packageNo;

    /** 产品 */
    private Long productId;

    /** 会员 */
    private Long memberId;

    /** 教练 */
    private Long coachId;

    /** 总节数 */
    private Integer totalSessions;

    /** 已用节数 */
    private Integer usedSessions;

    /** 金额 */
    private BigDecimal amount;

    /** 有效期至 */
    private LocalDate expireDate;

    /** 1 有效 2 用完 3 过期 */
    private Integer status;

    /** 购买时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;

}
