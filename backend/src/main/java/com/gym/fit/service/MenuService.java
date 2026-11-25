package com.gym.fit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.gym.fit.common.BizException;
import com.gym.fit.entity.SysMenu;
import com.gym.fit.entity.SysRoleMenu;
import com.gym.fit.mapper.SysMenuMapper;
import com.gym.fit.mapper.SysRoleMenuMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 菜单与权限：侧边栏按角色动态下发（需求文档硬性要求 8）。
 * 菜单管理自身 visible=0，不出现在侧边栏，也不出现在分配树里。
 */
@Service
public class MenuService {

    @Autowired private SysMenuMapper menuMapper;
    @Autowired private SysRoleMenuMapper roleMenuMapper;

    /** 全量树（含隐藏项，供菜单管理页） */
    public List<Map<String, Object>> tree() {
        List<SysMenu> all = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .orderByAsc(SysMenu::getSort).orderByAsc(SysMenu::getId));
        return build(all, true);
    }

    /** 分配菜单用的树：排除 visible=0（菜单管理自身），避免被分配给别的角色 */
    public List<Map<String, Object>> assignTree() {
        List<SysMenu> all = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getVisible, 1)
                .orderByAsc(SysMenu::getSort).orderByAsc(SysMenu::getId));
        return build(all, true);
    }

    /** 某角色的侧边栏路由 */
    public List<Map<String, Object>> routes(String roleCode) {
        List<Long> ids = menuIdsOfRole(roleCode);
        if (ids.isEmpty()) return Collections.emptyList();
        List<SysMenu> list = menuMapper.selectBatchIds(ids);
        list.removeIf(m -> m.getVisible() != null && m.getVisible() == 0);
        list.sort(Comparator.comparing(SysMenu::getSort).thenComparing(SysMenu::getId));
        return build(list, false);
    }

    public List<Long> menuIdsOfRole(String roleCode) {
        List<SysRoleMenu> rel = roleMenuMapper.selectList(new LambdaQueryWrapper<SysRoleMenu>()
                .eq(SysRoleMenu::getRoleCode, roleCode));
        List<Long> ids = new ArrayList<>();
        for (SysRoleMenu r : rel) ids.add(r.getMenuId());
        return ids;
    }

    @Transactional
    public void assign(String roleCode, List<Long> menuIds) {
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleCode, roleCode));
        if (menuIds == null) return;
        for (Long id : menuIds) {
            SysRoleMenu r = new SysRoleMenu();
            r.setRoleCode(roleCode);
            r.setMenuId(id);
            roleMenuMapper.insert(r);
        }
    }

    @Transactional
    public SysMenu save(SysMenu m) {
        if (m.getId() == null) {
            m.setCreateTime(LocalDateTime.now());
            if (m.getVisible() == null) m.setVisible(1);
            if (m.getSort() == null) m.setSort(99);
            if (m.getParentId() == null) m.setParentId(0L);
            menuMapper.insert(m);
        } else {
            menuMapper.updateById(m);
        }
        return m;
    }

    public void remove(Long id) {
        Long children = menuMapper.selectCount(new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getParentId, id));
        if (children != null && children > 0) throw new BizException(400, "请先删除下级菜单");
        menuMapper.deleteById(id);
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getMenuId, id));
    }

    /** 平铺列表 → 树；children 为空时也保留节点，前端按有无 children 渲染分组 */
    private List<Map<String, Object>> build(List<SysMenu> all, boolean withHidden) {
        Map<Long, Map<String, Object>> nodes = new LinkedHashMap<>();
        for (SysMenu m : all) {
            Map<String, Object> n = new LinkedHashMap<>();
            n.put("id", m.getId());
            n.put("parentId", m.getParentId());
            n.put("name", m.getName());
            n.put("path", m.getPath());
            n.put("icon", m.getIcon());
            n.put("sort", m.getSort());
            n.put("visible", m.getVisible());
            n.put("children", new ArrayList<Map<String, Object>>());
            nodes.put(m.getId(), n);
        }
        List<Map<String, Object>> roots = new ArrayList<>();
        for (Map<String, Object> n : nodes.values()) {
            Long pid = (Long) n.get("parentId");
            Map<String, Object> parent = pid == null ? null : nodes.get(pid);
            if (parent != null) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> ch = (List<Map<String, Object>>) parent.get("children");
                ch.add(n);
            } else {
                roots.add(n);
            }
        }
        return roots;
    }
}
