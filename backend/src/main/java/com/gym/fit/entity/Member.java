package com.gym.fit.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

/** 健身会员 */
@Data
@TableName("member")
public class Member {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 会员编号 */
    private String memberNo;

    /** 关联登录账号 */
    private Long userId;

    /** 姓名 */
    private String name;

    /** 电话 */
    private String phone;

    /** 1 男 2 女 */
    private Integer gender;

    /** 身高 cm */
    private BigDecimal height;

    /** 目标：减脂/增肌/塑形/体态矫正/产后修复 */
    private String goal;

    /** 头像 */
    private String avatar;

    /** 入会日期 */
    private LocalDate joinDate;

    /** 责任教练 */
    private Long coachId;

    /** 1 在练 2 暂停 3 流失 */
    private Integer status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;

}
