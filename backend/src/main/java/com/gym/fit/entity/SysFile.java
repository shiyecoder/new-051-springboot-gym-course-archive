package com.gym.fit.entity;

import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 上传文件 */
@Data
@TableName("sys_file")
public class SysFile {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 业务类型 */
    private String bizType;

    /** 原始文件名 */
    private String originName;

    /** 存储路径 */
    private String storagePath;

    /** 字节数 */
    private Long fileSize;

    /** MIME 类型 */
    private String mimeType;

    /** 上传人 */
    private Long uploaderId;

    /** 上传时间 */
    private LocalDateTime createTime;

}
