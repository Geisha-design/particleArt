package com.lotus.particlesearch.modules.system.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lotus.particlesearch.common.entity.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 权限（菜单 / 按钮 / 接口权限）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_permission")
@Schema(description = "权限")
public class SysPermission extends BaseEntity {

    @TableId
    @Schema(description = "权限ID")
    private Long id;

    @Schema(description = "父级ID 0为顶级")
    private Long parentId;

    @Schema(description = "权限名称")
    private String name;

    @Schema(description = "权限标识 如 doc:search、doc:upload")
    private String code;

    @Schema(description = "类型 1目录 2菜单 3按钮/接口")
    private Integer type;

    @Schema(description = "排序")
    private Integer sort;
}
