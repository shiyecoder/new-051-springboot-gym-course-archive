package com.gym.fit.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

/** 体测记录 */
@Data
@TableName("body_test")
public class BodyTest {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 会员 */
    private Long memberId;

    /** 体测日期 */
    private LocalDate testDate;

    /** 体重 kg */
    private BigDecimal weight;

    /** 体脂率 % */
    private BigDecimal bodyFat;

    /** 肌肉量 kg */
    private BigDecimal muscle;

    /** 腰围 cm */
    private BigDecimal waist;

    /** 臀围 cm */
    private BigDecimal hip;

    /** 深蹲动作评估分 */
    private Integer squatScore;

    /** 记录教练 */
    private Long coachId;

    /** 教练点评 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;

}
