package com.gym.fit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gym.fit.entity.SysRoleMenu;
import org.apache.ibatis.annotations.Mapper;

/** SysRoleMenu 数据访问（单表 CRUD 由 MyBatis-Plus 提供） */
@Mapper
public interface SysRoleMenuMapper extends BaseMapper<SysRoleMenu> {
}
