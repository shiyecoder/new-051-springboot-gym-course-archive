package com.gym.fit.entity;

import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

/** 约课记录 */
@Data
@TableName("booking")
public class Booking {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 预约号 */
    private String bookingNo;

    /** 课包 */
    private Long packageId;

    /** 会员 */
    private Long memberId;

    /** 教练 */
    private Long coachId;

    /** 上课时间 */
    private LocalDateTime classTime;

    /** 时长分钟 */
    private Integer durationMin;

    /** 0 待上 1 已完成 2 已取消 3 爽约 */
    private Integer status;

    /** 取消原因 */
    private String cancelReason;

    /** 教练课后记录 */
    private String coachNote;

    /** 消课时间 */
    private LocalDateTime finishTime;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;

}
